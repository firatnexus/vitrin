package com.firatnexus.vitrin.apk

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.net.GitHubClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Reads a release APK *remotely* with HTTP Range requests: the zip central directory, then only
 * AndroidManifest.xml + resources.arsc (and, if asked, the icon's own files). Typically 2–13 % of
 * the APK. Nothing is installed or executed.
 */
class ApkProbe(private val context: Context, private val gh: GitHubClient) {

    class Session internal constructor(
        val app: AppEntry,
        internal val zip: RemoteZip,
        internal val base: Map<String, ByteArray>,
        val manifest: Axml.Manifest,
        internal val arsc: Arsc?,
    ) {
        val label: String? by lazy {
            manifest.labelText ?: if (manifest.labelRef != 0) arsc?.label(manifest.labelRef, Locale.getDefault().language) else null
        }
        val bytesRead get() = zip.bytesRead
    }

    suspend fun open(app: AppEntry): Session? = withContext(Dispatchers.IO) {
        runCatching {
            val url = gh.assetCdnUrl(app.repo.fullName, app.latest.apk.id)
            val zip = RemoteZip({ off, len -> gh.range(url, off, len) }, app.latest.apk.size)
            val base = zip.readAll(listOf("AndroidManifest.xml", "resources.arsc"))
            val manifest = base["AndroidManifest.xml"]?.let { Axml.manifest(it) } ?: return@runCatching null
            Session(app, zip, base, manifest, base["resources.arsc"]?.let { Arsc.parse(it) })
        }.getOrNull()
    }

    /**
     * Builds a tiny APK (manifest + resources.arsc + the icon's files), lets PackageManager resolve
     * the icon exactly like a launcher would, and renders it.
     */
    suspend fun icon(s: Session, out: File): RenderedIcon? = withContext(Dispatchers.IO) {
        val arsc = s.arsc ?: return@withContext null
        if (s.manifest.iconRef == 0) return@withContext null
        val tmp = File(context.cacheDir, "probe/${s.app.latest.apk.id}.apk")
        try {
            val files = IconResources.files(s.manifest.iconRef, arsc, { s.zip.readAll(it) })
            if (files.isEmpty()) return@withContext null
            tmp.parentFile?.mkdirs()
            tmp.outputStream().use { MiniZip.write(s.base + files, it) }
            val pm = context.packageManager
            val pi = if (Build.VERSION.SDK_INT >= 33) pm.getPackageArchiveInfo(tmp.path, PackageManager.PackageInfoFlags.of(0))
            else @Suppress("DEPRECATION") pm.getPackageArchiveInfo(tmp.path, 0)
            val ai = pi?.applicationInfo ?: return@withContext null
            ai.sourceDir = tmp.path
            ai.publicSourceDir = tmp.path
            val d = IconRender.loadIcon(pm, ai) ?: return@withContext null
            IconRender.render(d, out)
        } catch (e: Exception) {
            null
        } finally {
            tmp.delete()
        }
    }
}
