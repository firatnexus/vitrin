package com.firatnexus.vitrin.net

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Vitrin only ever talks to GitHub: the REST API and GitHub's own release/asset/image CDNs.
 * Installed both as an application and a network interceptor so redirects are checked too.
 */
object HostGuard : Interceptor {
    private val allowedSuffixes = listOf("github.com", "githubusercontent.com")

    fun isAllowed(host: String): Boolean {
        val h = host.lowercase()
        return allowedSuffixes.any { h == it || h.endsWith(".$it") }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        if (!url.isHttps || !isAllowed(url.host)) {
            throw BlockedHostException(url.host)
        }
        return chain.proceed(chain.request())
    }
}

class BlockedHostException(host: String) : IOException("Blocked non-GitHub host: $host")
