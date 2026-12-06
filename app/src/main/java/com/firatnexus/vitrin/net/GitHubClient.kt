package com.firatnexus.vitrin.net

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

sealed class GhError {
    data object Unauthorized : GhError()
    data object Forbidden : GhError()
    data class RateLimited(val resetEpochSec: Long?) : GhError()
    data object NotFound : GhError()
    data object Offline : GhError()
    data class Http(val code: Int) : GhError()
    data class Other(val message: String?) : GhError()
}

class GhException(val error: GhError) : IOException(error.toString())

val VitrinJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    coerceInputValues = true
}

/**
 * Thin GitHub REST client.
 *  - Token only sent to api.github.com (never to CDNs; OkHttp also strips auth on cross-host redirects).
 *  - Conditional requests: every GET stores its ETag and replays it with If-None-Match.
 *    304 answers do not count against the GitHub rate limit.
 */
class GitHubClient(
    context: Context,
    private val tokenProvider: () -> String?,
) {
    private val etagDir = File(context.cacheDir, "gh-etag").apply { mkdirs() }

    private val authInterceptor = Interceptor { chain ->
        val req = chain.request()
        val b = req.newBuilder()
        if (req.url.host.equals("api.github.com", ignoreCase = true)) {
            tokenProvider()?.let { b.header("Authorization", "Bearer $it") }
            b.header("X-GitHub-Api-Version", "2022-11-28")
            if (req.header("Accept") == null) {
                b.header(
                    "Accept",
                    if (req.url.encodedPath.contains("/contents/")) "application/vnd.github.raw"
                    else "application/vnd.github+json",
                )
            }
        }
        b.header("User-Agent", "Vitrin-Android")
        chain.proceed(b.build())
    }

    /** Shared base client: host guard on both layers, auth only for the API host. */
    val http: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(HostGuard)
        .addInterceptor(authInterceptor)
        .addNetworkInterceptor(HostGuard)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun clearConditionalCache() {
        etagDir.listFiles()?.forEach { it.delete() }
    }

    private fun key(url: String): String =
        MessageDigest.getInstance("SHA-1").digest(url.toByteArray())
            .joinToString("") { "%02x".format(it) }

    suspend fun getText(url: String, accept: String? = null): String = withContext(Dispatchers.IO) {
        val k = key(url + "|" + (accept ?: ""))
        val bodyFile = File(etagDir, "$k.body")
        val tagFile = File(etagDir, "$k.etag")
        val builder = Request.Builder().url(url).get()
        accept?.let { builder.header("Accept", it) }
        if (bodyFile.exists() && tagFile.exists()) {
            builder.header("If-None-Match", tagFile.readText())
        }
        try {
            http.newCall(builder.build()).execute().use { resp ->
                when {
                    resp.code == 304 && bodyFile.exists() -> bodyFile.readText()
                    resp.isSuccessful -> {
                        val text = resp.body?.string().orEmpty()
                        val etag = resp.header("ETag")
                        if (etag != null) {
                            bodyFile.writeText(text)
                            tagFile.writeText(etag)
                        }
                        text
                    }
                    resp.code == 401 -> throw GhException(GhError.Unauthorized)
                    resp.code == 403 || resp.code == 429 -> {
                        val remaining = resp.header("X-RateLimit-Remaining")
                        if (remaining == "0" || resp.code == 429) {
                            throw GhException(GhError.RateLimited(resp.header("X-RateLimit-Reset")?.toLongOrNull()))
                        }
                        throw GhException(GhError.Forbidden)
                    }
                    resp.code == 404 -> throw GhException(GhError.NotFound)
                    else -> throw GhException(GhError.Http(resp.code))
                }
            }
        } catch (e: GhException) {
            throw e
        } catch (e: UnknownHostException) {
            throw GhException(GhError.Offline)
        } catch (e: java.net.ConnectException) {
            throw GhException(GhError.Offline)
        } catch (e: InterruptedIOException) {
            throw GhException(GhError.Offline)
        } catch (e: SSLException) {
            throw GhException(GhError.Other("TLS"))
        } catch (e: IOException) {
            throw GhException(GhError.Other(e.javaClass.simpleName))
        }
    }

    suspend inline fun <reified T> getJson(url: String): T =
        VitrinJson.decodeFromString<T>(getText(url))

    suspend fun user(): GhUser = getJson("https://api.github.com/user")

    /** All repositories owned by the authenticated user (public + private), every page. */
    suspend fun ownedRepos(): List<GhRepo> {
        val out = mutableListOf<GhRepo>()
        var page = 1
        while (page <= 50) {
            val batch: List<GhRepo> = getJson(
                "https://api.github.com/user/repos?affiliation=owner&visibility=all&sort=pushed&per_page=100&page=$page",
            )
            out += batch
            if (batch.size < 100) break
            page++
        }
        return out
    }

    suspend fun releases(fullName: String): List<GhRelease> =
        getJson("https://api.github.com/repos/$fullName/releases?per_page=20")

    suspend fun readme(fullName: String): String =
        getText("https://api.github.com/repos/$fullName/readme", accept = "application/vnd.github.raw")

    companion object {
        const val API_ASSET = "https://api.github.com/repos/%s/releases/assets/%d"
    }
}
