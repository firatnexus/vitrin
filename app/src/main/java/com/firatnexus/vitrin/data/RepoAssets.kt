package com.firatnexus.vitrin.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.firatnexus.vitrin.apk.ApkProbe
import com.firatnexus.vitrin.apk.IconRender
import com.firatnexus.vitrin.net.GhException
import com.firatnexus.vitrin.net.GhTreeItem
import com.firatnexus.vitrin.net.GitHubClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Background enrichment from repositories and release APKs: package name, APK version, launcher
 * label, README title, real icon and phone screenshots. Everything is cached on disk and only
 * redone when its source changes (new asset id, new blob sha, new install).
 */
class RepoAssets(
    private val context: Context,
    private val gh: GitHubClient,
    private val catalog: CatalogRepository,
    private val installedApps: InstalledApps,
) {
    private val probe = ApkProbe(context, gh)
    private val iconDir get() = File(context.filesDir, "icons").apply { mkdirs() }
    private val shotRoot get() = File(context.filesDir, "shots").apply { mkdirs() }
    private val enrichLock = Mutex()

    /** Last enrichment run, for the "icon sources" line in Settings. */
    data class Report(val running: Boolean = false, val apkBytes: Long = 0)
    private val _report = MutableStateFlow(Report())
    val report: StateFlow<Report> = _report.asStateFlow()

    private suspend fun tree(app: AppEntry): List<GhTreeItem> = try {
        gh.tree(app.repo.fullName, app.repo.defaultBranch).tree.filter { it.type == "blob" }
    } catch (e: GhException) {
        emptyList()
    }

    private fun contentsUrl(app: AppEntry, path: String): String {
        val clean = path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        return "https://api.github.com/repos/${app.repo.fullName}/contents/$clean?ref=${URLEncoder.encode(app.repo.defaultBranch, "UTF-8")}"
    }

    suspend fun enrich(apps: List<AppEntry>) = enrichLock.withLock {
        _report.value = Report(running = true)
        val bytes = java.util.concurrent.atomic.AtomicLong()
        try {
            coroutineScope {
                val gate = Semaphore(3)
                apps.map { app ->
                    async(Dispatchers.IO) { gate.withPermit { bytes.addAndGet(runCatching { enrichOne(app) }.getOrElse { if (it is CancellationException) throw it; 0L }) } }
                }.awaitAll()
            }
            catalog.refreshInstalled()
            // Second pass for icons of apps that just became "installed" thanks to a package name.
            coroutineScope {
                apps.map { app -> async(Dispatchers.IO) { runCatching { installedIcon(app) } } }.awaitAll()
            }
        } finally {
            _report.value = Report(running = false, apkBytes = bytes.get())
        }
    }

    /** Returns APK bytes read remotely. */
    private suspend fun enrichOne(app: AppEntry): Long {
        val key = app.key
        val isSelf = app.repo.fullName.equals(CatalogRepository.SELF_REPO, true)
        var m = catalog.meta.value[key] ?: AppMeta()
        var session: ApkProbe.Session? = null
        val tree by lazyAsync { tree(app) }

        // 1) Package name + version + launcher label straight from the release APK's manifest.
        if (m.assetId != app.latest.apk.id || m.versionCode == 0L) {
            session = probe.open(app)
            session?.let { s ->
                catalog.updateMeta(key) {
                    it.copy(
                        packageName = s.manifest.packageName, packageSource = "apk",
                        assetId = app.latest.apk.id, versionName = s.manifest.versionName,
                        versionCode = s.manifest.versionCode, apkLabel = s.label ?: it.apkLabel,
                    )
                }
            }
        }
        m = catalog.meta.value[key] ?: m

        // 2) Fallback: applicationId in the repo's Gradle file.
        if (m.packageName == null && !isSelf) {
            gradlePackage(app, tree.await())?.let { pkg ->
                catalog.updateMeta(key) { it.copy(packageName = pkg, packageSource = "gradle") }
            }
        }

        // 3) README title.
        runCatching { readmeTitle(gh.readme(app.repo.fullName), app.repo.name) }.getOrNull().let { t ->
            if (t != m.readmeTitle) catalog.updateMeta(key) { it.copy(readmeTitle = t) }
        }

        // 4) Icon: (a) installed app → (b) icon file in the repo → (c) icon inside the release APK.
        m = catalog.meta.value[key] ?: m
        val pkg = if (isSelf) context.packageName else m.packageName
        val installed = pkg?.let { installedApps.info(it) }
        if (installed != null) {
            installedIcon(app)
        } else {
            val cand = repoIconCandidate(tree.await())
            if (cand != null) {
                val stamp = "repo:${cand.sha}"
                if (m.iconStamp != stamp || m.iconPath?.let { File(it).exists() } != true) {
                    val done = runCatching {
                        val b = gh.bytes(contentsUrl(app, cand.path), 4L * 1024 * 1024)
                        val bmp = BitmapFactory.decodeByteArray(b, 0, b.size) ?: return@runCatching null
                        if (bmp.width < 48 || bmp.height < 48 || bmp.width.toFloat() / bmp.height !in 0.8f..1.25f) return@runCatching null
                        IconRender.fromBitmap(bmp, File(iconDir, "${safe(key)}-repo.png"))
                    }.getOrNull()
                    if (done != null) {
                        catalog.updateMeta(key) { it.copy(iconPath = done.file.path, iconSource = "repo", iconStamp = stamp, iconFullBleed = done.fullBleed, accent = done.accent) }
                        return session?.bytesRead ?: 0L
                    }
                } else return session?.bytesRead ?: 0L
            }
            val stamp = "apk:${app.latest.apk.id}"
            if (m.iconStamp != stamp || m.iconPath?.let { File(it).exists() } != true) {
                val s = session ?: probe.open(app).also { session = it }
                val r = s?.let { probe.icon(it, File(iconDir, "${safe(key)}-apk-${app.latest.apk.id}.png")) }
                if (r != null) {
                    catalog.updateMeta(key) { it.copy(iconPath = r.file.path, iconSource = "apk", iconStamp = stamp, iconFullBleed = r.fullBleed, accent = r.accent) }
                }
            }
        }
        return session?.bytesRead ?: 0L
    }

    /** (a) Icon of the installed package, re-rendered whenever the app is updated. */
    private suspend fun installedIcon(app: AppEntry) {
        val key = app.key
        val m = catalog.meta.value[key] ?: return
        val pkg = if (app.repo.fullName.equals(CatalogRepository.SELF_REPO, true)) context.packageName else m.packageName ?: return
        val pi = installedApps.info(pkg) ?: return
        val stamp = "installed:$pkg@${pi.lastUpdateTime}"
        if (m.iconStamp == stamp && m.iconPath?.let { File(it).exists() } == true) return
        val pm = context.packageManager
        val ai = pi.applicationInfo ?: return
        val d = IconRender.loadIcon(pm, ai) ?: return
        val r = IconRender.render(d, File(iconDir, "${safe(key)}-installed.png")) ?: return
        catalog.updateMeta(key) { it.copy(iconPath = r.file.path, iconSource = "installed", iconStamp = stamp, iconFullBleed = r.fullBleed, accent = r.accent) }
    }

    // ---- repository files -----------------------------------------------------------------

    private val iconPatterns = listOf(
        Regex("""(^|/)fastlane/metadata/android/[^/]+/images/icon\.(png|webp|jpe?g)$""", RegexOption.IGNORE_CASE),
        Regex("""(^|/)src/main/ic_launcher-playstore\.png$""", RegexOption.IGNORE_CASE),
        Regex("""(^|/)res/mipmap-xxxhdpi[^/]*/ic_launcher\.(png|webp)$"""),
        Regex("""(^|/)res/mipmap-xxhdpi[^/]*/ic_launcher\.(png|webp)$"""),
        Regex("""(^|/)res/mipmap-xhdpi[^/]*/ic_launcher\.(png|webp)$"""),
        Regex("""^(docs/|\.github/|assets/|art/|media/|images/)?(app[-_]?)?icon(-512)?\.(png|webp)$""", RegexOption.IGNORE_CASE),
        Regex("""^(docs/|\.github/|assets/|art/|media/|images/)?logo\.(png|webp)$""", RegexOption.IGNORE_CASE),
        Regex("""^(docs/|\.github/)assets/(icon|logo)\.(png|webp)$""", RegexOption.IGNORE_CASE),
    )
    private val ignoredDirs = Regex("""(^|/)(node_modules|build|\.gradle|vendor|dist)/""")

    private fun repoIconCandidate(tree: List<GhTreeItem>): GhTreeItem? {
        val files = tree.filter { !ignoredDirs.containsMatchIn(it.path) && (it.size ?: 0) in 1..4_000_000 }
        for (p in iconPatterns) {
            files.filter { p.containsMatchIn(it.path) }.minByOrNull { it.path.count { c -> c == '/' } }?.let { return it }
        }
        return null
    }

    private suspend fun gradlePackage(app: AppEntry, tree: List<GhTreeItem>): String? {
        val gradle = tree.map { it.path }.filter { Regex("""^(android/)?app/build\.gradle(\.kts)?$""").matches(it) }.minByOrNull { it.length } ?: return null
        val text = runCatching { gh.getText(contentsUrl(app, gradle), accept = "application/vnd.github.raw") }.getOrNull() ?: return null
        val id = Regex("""applicationId\s*=?\s*["']([A-Za-z0-9_.]+)["']""").find(text)?.groupValues?.get(1) ?: return null
        // Debug APKs often carry applicationIdSuffix = ".debug".
        val suffix = Regex("""debug\s*\{[^}]*?applicationIdSuffix\s*=?\s*["']([A-Za-z0-9_.]+)["']""", RegexOption.DOT_MATCHES_ALL)
            .find(text)?.groupValues?.get(1)
        return if (suffix != null && app.latest.apk.name.contains("debug", true)) id + suffix else id
    }

    // ---- screenshots ----------------------------------------------------------------------

    @Serializable
    data class Shot(val url: String, val file: String? = null, val w: Int = 0, val h: Int = 0, val ok: Boolean = false)

    private val skipWords = Regex("""banner|logo|header|badge|shield|hero|icon|avatar|sponsor|button|social|preview-card""", RegexOption.IGNORE_CASE)
    private val raster = setOf("png", "jpg", "jpeg", "webp")

    /**
     * Portrait phone screenshots only (width/height 0.35–0.75): docs/screenshots/ first, then README
     * images. Banners, logos, badges, SVGs and landscape images are dropped. Files are downscaled
     * and cached; returns local files (empty list = hide the section).
     */
    suspend fun screenshots(app: AppEntry): List<File> = withContext(Dispatchers.IO) {
        val dir = File(shotRoot, safe(app.key)).apply { mkdirs() }
        val store = com.firatnexus.vitrin.data.JsonFileStore(File(dir, "index.json"), MapSerializer(String.serializer(), Shot.serializer()))
        val index = (store.read() ?: emptyMap()).toMutableMap()
        val fromDocs = tree(app)
            .filter { it.path.startsWith("docs/screenshots/", ignoreCase = true) }
            .filter { it.path.substringAfterLast('.').lowercase() in raster && !skipWords.containsMatchIn(it.path.substringAfterLast('/')) }
            .sortedWith(compareBy(naturalOrder<String>()) { it.path.lowercase() })
            .map { contentsUrl(app, it.path) }
        val candidates = fromDocs.ifEmpty {
            runCatching { ReadmeImages.extract(gh.readme(app.repo.fullName), app.repo) }.getOrDefault(emptyList())
                .filter { !skipWords.containsMatchIn(it.substringBefore('?').substringAfterLast('/')) }
        }
        val out = ArrayList<File>()
        for (url in candidates.take(18)) {
            if (out.size >= 10) break
            val known = index[url]
            if (known != null) {
                if (known.ok && known.file != null && File(known.file).exists()) out += File(known.file)
                if (known.file == null || !known.ok || File(known.file).exists()) continue
            }
            val shot = runCatching { fetchShot(url, dir) }.getOrNull() ?: continue
            index[url] = shot
            if (shot.ok && shot.file != null) out += File(shot.file)
        }
        store.write(index)
        out
    }

    private suspend fun fetchShot(url: String, dir: File): Shot {
        val bytes = gh.bytes(url, 10L * 1024 * 1024)
        // SVG or anything Android can't decode is rejected here.
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        val w = o.outWidth
        val h = o.outHeight
        if (w <= 0 || h <= 0) return Shot(url)
        val ratio = w.toFloat() / h
        if (ratio !in 0.35f..0.75f || h < 400) return Shot(url, w = w, h = h)
        // Downscale to ≤ 1600 px tall; the gallery shows them ~480 dp tall at most.
        var sample = 1
        while (h / (sample * 2) >= 1600) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return Shot(url)
        val f = File(dir, sha1(url) + ".webp")
        f.outputStream().use {
            @Suppress("DEPRECATION")
            val fmt = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            bmp.compress(fmt, 86, it)
        }
        bmp.recycle()
        return Shot(url, f.path, w, h, ok = true)
    }

    fun clear() {
        iconDir.deleteRecursively()
        shotRoot.deleteRecursively()
    }

    companion object {
        fun safe(key: String) = key.replace('/', '_')
        fun sha1(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

        private val htmlH1 = Regex("""<h1\b[^>]*>(.*?)</h1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val mdH1 = Regex("""^#\s+(.+?)\s*#*\s*$""", RegexOption.MULTILINE)

        /** First H1 of the README, cleaned of images/links/markup. Null if empty or just the raw repo slug. */
        fun readmeTitle(md: String, repoName: String): String? {
            val a = htmlH1.find(md)
            val b = mdH1.find(md)
            val raw = listOfNotNull(a, b).minByOrNull { it.range.first }?.groupValues?.get(1) ?: return null
            val t = raw
                .replace(Regex("""!\[[^\]]*]\([^)]*\)"""), "")
                .replace(Regex("""\[([^\]]*)]\([^)]*\)"""), "$1")
                .replace(Regex("""<[^>]+>"""), "")
                .replace(Regex("""[*_`]"""), "")
                .replace("&amp;", "&").replace("&nbsp;", " ")
                .trim()
            if (t.isBlank() || t.length > 48) return null
            val norm = { s: String -> s.lowercase().filter { it.isLetterOrDigit() } }
            if ((t.contains('-') || t.contains('_')) && norm(t) == norm(repoName)) return null
            return t
        }
    }
}

/** Tiny lazy async helper: computes once, on first await. */
private class LazyAsync<T>(private val block: suspend () -> T) {
    private var value: Any? = UNSET
    private val lock = Mutex()
    suspend fun await(): T = lock.withLock {
        if (value === UNSET) value = block()
        @Suppress("UNCHECKED_CAST")
        value as T
    }
    private object UNSET
}

private fun <T> lazyAsync(block: suspend () -> T) = lazy { LazyAsync(block) }
