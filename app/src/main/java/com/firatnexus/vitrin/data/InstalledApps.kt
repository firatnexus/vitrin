package com.firatnexus.vitrin.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.security.MessageDigest

/** Reads installed packages. All calls must run off the main thread. */
class InstalledApps(private val context: Context) {
    private val pm get() = context.packageManager

    fun info(pkg: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun toInstalled(p: PackageInfo) = InstalledInfo(
        packageName = p.packageName,
        versionName = p.versionName,
        versionCode = PackageInfoCompat.getLongVersionCode(p),
        label = p.applicationInfo?.let { runCatching { it.loadLabel(pm).toString() }.getOrNull() },
        lastUpdateTime = p.lastUpdateTime,
    )

    /** SHA-256 of the installed base APK (readable by any app on Android). */
    fun sha256(p: PackageInfo): String? = runCatching {
        val f = File(p.applicationInfo?.sourceDir ?: return null)
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered(256 * 1024).use { input ->
            val buf = ByteArray(128 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    fun launchIntent(pkg: String) = pm.getLaunchIntentForPackage(pkg)
}
