package com.firatnexus.vitrin.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.AppMeta
import com.firatnexus.vitrin.data.CatalogRepository
import com.firatnexus.vitrin.data.InstalledApps
import com.firatnexus.vitrin.data.ReleaseInfo
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.net.GhException
import com.firatnexus.vitrin.net.GitHubClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

sealed class FailReason {
    data class Network(val error: GhError) : FailReason()
    data object DigestMismatch : FailReason()
    data object InvalidApk : FailReason()
    data class SignatureMismatch(val packageName: String) : FailReason()
    data object Downgrade : FailReason()
    data object Storage : FailReason()
    data class Installer(val message: String?) : FailReason()
}

sealed class TaskState {
    data object Idle : TaskState()
    data class Downloading(val bytes: Long, val total: Long) : TaskState() {
        val progress: Float get() = if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
    }
    data object Verifying : TaskState()
    /** [verified]: true = sha256 matched GitHub's digest, null = GitHub published no digest. */
    data class Ready(val file: File, val facts: ApkFacts, val verified: Boolean?, val assetId: Long = 0) : TaskState()
    data object Installing : TaskState()
    data object Success : TaskState()
    data class Failed(val reason: FailReason) : TaskState()
}

class InstallManager(
    private val context: Context,
    private val gh: GitHubClient,
    private val repo: CatalogRepository,
    private val installedApps: InstalledApps,
    private val scope: CoroutineScope,
) {
    private val _tasks = MutableStateFlow<Map<String, TaskState>>(emptyMap())
    val tasks: StateFlow<Map<String, TaskState>> = _tasks.asStateFlow()
    private val jobs = HashMap<String, Job>()
    private val apkDir get() = File(context.filesDir, "apks").apply { mkdirs() }

    private fun set(key: String, s: TaskState) = _tasks.update { it + (key to s) }
    fun reset(key: String) = _tasks.update { it - key }

    fun canInstallPackages(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun download(app: AppEntry, release: ReleaseInfo = app.latest) {
        val key = app.key
        jobs[key]?.cancel()
        jobs[key] = scope.launch(Dispatchers.IO) {
            val asset = release.apk
            val target = File(apkDir, "${asset.id}.apk")
            val part = File(apkDir, "${asset.id}.part")
            try {
                set(key, TaskState.Downloading(0, asset.size))
                download(app.repo.fullName, asset.id, part) { done, total -> set(key, TaskState.Downloading(done, total)) }
                    .let { sha ->
                        set(key, TaskState.Verifying)
                        val expected = asset.digest?.takeIf { it.startsWith("sha256:", true) }?.substringAfter(':')?.lowercase()
                        val verified = if (expected != null) {
                            if (expected != sha) {
                                part.delete()
                                set(key, TaskState.Failed(FailReason.DigestMismatch))
                                return@launch
                            }
                            true
                        } else null
                        target.delete()
                        if (!part.renameTo(target)) throw IOException("rename")
                        val iconKey = app.key.replace('/', '_') + "-" + asset.id
                        val facts = ApkInspector.inspect(context, target, iconKey)
                        if (facts == null) {
                            target.delete()
                            set(key, TaskState.Failed(FailReason.InvalidApk))
                            return@launch
                        }
                        repo.updateMeta(key) { m ->
                            m.copy(
                                packageName = facts.packageName,
                                packageSource = "apk",
                                versionName = facts.versionName,
                                versionCode = facts.versionCode,
                                assetId = asset.id,
                                apkLabel = facts.label.takeIf { it != facts.packageName } ?: m.apkLabel,
                            ).let { c ->
                                // Keep an icon from the installed app; otherwise use the one from this APK.
                                if (facts.iconPath != null && m.iconSource != "installed") {
                                    c.copy(iconPath = facts.iconPath, iconSource = "apk", iconStamp = "apk:${asset.id}", iconFullBleed = facts.iconFullBleed, accent = facts.accent)
                                } else c
                            }
                        }
                        repo.refreshInstalled()
                        set(key, TaskState.Ready(target, facts, verified, asset.id))
                    }
            } catch (e: CancellationException) {
                part.delete()
                reset(key)
                throw e
            } catch (e: GhException) {
                part.delete()
                set(key, TaskState.Failed(FailReason.Network(e.error)))
            } catch (e: UnknownHostException) {
                part.delete()
                set(key, TaskState.Failed(FailReason.Network(GhError.Offline)))
            } catch (e: IOException) {
                part.delete()
                val offline = e is java.net.SocketTimeoutException || e is java.net.ConnectException
                set(key, TaskState.Failed(if (offline) FailReason.Network(GhError.Offline) else FailReason.Storage))
            }
        }
    }

    /** Streams the asset through the API (works for private repos; auth stripped on CDN redirect). */
    private suspend fun download(fullName: String, assetId: Long, out: File, progress: (Long, Long) -> Unit): String {
        val req = Request.Builder()
            .url(GitHubClient.API_ASSET.format(fullName, assetId))
            .header("Accept", "application/octet-stream")
            .build()
        val call = gh.http.newCall(req)
        coroutineContext[Job]?.invokeOnCompletion { if (it != null) call.cancel() }
        call.execute().use { resp ->
            when {
                resp.code == 401 -> throw GhException(GhError.Unauthorized)
                resp.code == 403 -> throw GhException(
                    if (resp.header("X-RateLimit-Remaining") == "0") GhError.RateLimited(resp.header("X-RateLimit-Reset")?.toLongOrNull())
                    else GhError.Forbidden,
                )
                resp.code == 404 -> throw GhException(GhError.NotFound)
                !resp.isSuccessful -> throw GhException(GhError.Http(resp.code))
            }
            val body = resp.body ?: throw IOException("empty")
            val total = body.contentLength()
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var lastEmit = 0L
            body.byteStream().use { input ->
                out.outputStream().buffered(256 * 1024).use { os ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        os.write(buf, 0, n)
                        md.update(buf, 0, n)
                        done += n
                        val now = System.nanoTime()
                        if (now - lastEmit > 80_000_000L) { // ~12 updates/s is plenty for a ring
                            lastEmit = now
                            progress(done, total)
                        }
                    }
                }
            }
            progress(done, if (total > 0) total else done)
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }

    fun cancel(key: String) {
        jobs.remove(key)?.cancel()
        reset(key)
    }

    /** Hands the APK to the system installer. A confirmation dialog is ALWAYS shown by Android. */
    fun install(key: String) {
        val ready = _tasks.value[key] as? TaskState.Ready ?: return
        scope.launch(Dispatchers.IO) {
            val facts = ready.facts
            val installed = installedApps.info(facts.packageName)
            if (installed != null) {
                val have = ApkInspector.installedSigners(context, facts.packageName)
                val want = facts.signers
                if (have != null && want != null && have.intersect(want).isEmpty()) {
                    set(key, TaskState.Failed(FailReason.SignatureMismatch(facts.packageName)))
                    return@launch
                }
                val installedCode = androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(installed)
                if (facts.versionCode < installedCode) {
                    set(key, TaskState.Failed(FailReason.Downgrade))
                    return@launch
                }
            }
            readyBackup[key] = ready
            set(key, TaskState.Installing)
            try {
                commitSession(key, ready.file, facts.packageName)
            } catch (e: Exception) {
                set(key, TaskState.Failed(FailReason.Installer(e.message)))
            }
        }
    }

    private fun commitSession(key: String, file: File, pkg: String) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(pkg)
            setSize(file.length())
            if (Build.VERSION.SDK_INT >= 31) {
                // Never silent: always ask the user, even for updates of apps we installed.
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            file.inputStream().use { input ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    input.copyTo(out, 256 * 1024)
                    session.fsync(out)
                }
            }
            val intent = Intent(context, InstallResultReceiver::class.java)
                .setPackage(context.packageName)
                .putExtra(InstallResultReceiver.EXTRA_KEY, key)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(context, sessionId, intent, flags)
            session.commit(pi.intentSender)
        }
    }

    fun onInstallResult(key: String, status: Int, message: String?) {
        val prev = _tasks.value[key]
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> {
                set(key, TaskState.Success)
                val done = readyBackup[key]
                scope.launch {
                    if (done != null) repo.recordInstalled(key, done.assetId, done.facts.packageName)
                    repo.refreshInstalled()
                    withContext(Dispatchers.IO) { cleanupApks() }
                }
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                // User tapped "Cancel" in the system dialog: go back to "Install".
                if (prev is TaskState.Installing) restoreReady(key) else reset(key)
            }
            else -> {
                val msg = message.orEmpty()
                val sig = msg.contains("UPDATE_INCOMPATIBLE", true) || msg.contains("signature", true) ||
                    msg.contains("SHARED_USER_INCOMPATIBLE", true)
                val downgrade = msg.contains("VERSION_DOWNGRADE", true)
                val pkg = repo.meta.value[key]?.packageName.orEmpty()
                when {
                    sig || (status == PackageInstaller.STATUS_FAILURE_CONFLICT && installedApps.info(pkg) != null && !downgrade) ->
                        set(key, TaskState.Failed(FailReason.SignatureMismatch(pkg)))
                    downgrade -> set(key, TaskState.Failed(FailReason.Downgrade))
                    status == PackageInstaller.STATUS_FAILURE_STORAGE -> set(key, TaskState.Failed(FailReason.Storage))
                    status == PackageInstaller.STATUS_FAILURE_INVALID -> set(key, TaskState.Failed(FailReason.InvalidApk))
                    else -> set(key, TaskState.Failed(FailReason.Installer(message)))
                }
            }
        }
    }

    private val readyBackup = java.util.concurrent.ConcurrentHashMap<String, TaskState.Ready>()

    private fun restoreReady(key: String) {
        val r = readyBackup[key]
        if (r != null && r.file.exists()) set(key, r) else reset(key)
    }

    private fun cleanupApks() {
        apkDir.listFiles()?.forEach { it.delete() }
    }
}
