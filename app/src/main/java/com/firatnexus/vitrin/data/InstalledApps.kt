package com.firatnexus.vitrin.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

/** Reads installed packages. All calls must run off the main thread. */
class InstalledApps(private val context: Context) {
    private val pm get() = context.packageManager

    fun info(pkg: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun userPackages(): List<PackageInfo> {
        val all = if (Build.VERSION.SDK_INT >= 33) pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getInstalledPackages(0)
        return all.filter { (it.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM == 0 }
    }

    fun toInstalled(p: PackageInfo, guessed: Boolean) =
        InstalledInfo(p.packageName, p.versionName, PackageInfoCompat.getLongVersionCode(p), guessed)

    fun launchIntent(pkg: String) = pm.getLaunchIntentForPackage(pkg)

    companion object {
        fun normalize(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

        /**
         * Best-effort match for apps that were installed before Vitrin knew their package name:
         * repo "mira-atlas" matches "com.example.miraatlas" (last segment). Replaced by the real
         * package name as soon as the APK is downloaded once.
         */
        fun guessMatches(repoName: String, packageName: String): Boolean {
            val r = normalize(repoName)
            if (r.length < 4) return false
            val last = normalize(packageName.substringAfterLast('.'))
            return last == r
        }
    }
}
