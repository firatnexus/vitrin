package com.firatnexus.vitrin.install

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import java.io.File
import java.security.MessageDigest

data class ApkFacts(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val label: String,
    val iconPath: String?,
    val accent: Int?,
    val signers: Set<String>?,
)

object ApkInspector {
    @Suppress("DEPRECATION")
    private fun signFlag() =
        if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    fun signerDigests(pi: PackageInfo?): Set<String>? {
        pi ?: return null
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val si = pi.signingInfo ?: return null
            if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        } else {
            pi.signatures
        } ?: return null
        val md = MessageDigest.getInstance("SHA-256")
        return sigs.map { s -> md.digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }
            .toSet().takeIf { it.isNotEmpty() }
    }

    fun installedSigners(context: Context, pkg: String): Set<String>? = try {
        val pm = context.packageManager
        val pi = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(signFlag().toLong()))
        } else {
            @Suppress("DEPRECATION") pm.getPackageInfo(pkg, signFlag())
        }
        signerDigests(pi)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** Runs on a background thread. Reads manifest data and the real launcher icon from the APK. */
    fun inspect(context: Context, apk: File, iconKey: String): ApkFacts? {
        val pm = context.packageManager
        val pi = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(apk.path, PackageManager.PackageInfoFlags.of(signFlag().toLong()))
        } else {
            @Suppress("DEPRECATION") pm.getPackageArchiveInfo(apk.path, signFlag())
        } ?: return null
        val ai = pi.applicationInfo ?: return null
        ai.sourceDir = apk.path
        ai.publicSourceDir = apk.path

        val label = runCatching { ai.loadLabel(pm).toString() }.getOrDefault(pi.packageName)
        var iconPath: String? = null
        var accent: Int? = null
        runCatching {
            val bmp = ai.loadIcon(pm).toBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val dir = File(context.filesDir, "icons").apply { mkdirs() }
            val out = File(dir, "$iconKey.png")
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            iconPath = out.path
            accent = accentFrom(bmp)
        }
        return ApkFacts(
            packageName = pi.packageName,
            versionName = pi.versionName,
            versionCode = PackageInfoCompat.getLongVersionCode(pi),
            label = label,
            iconPath = iconPath,
            accent = accent,
            signers = signerDigests(pi),
        )
    }

    /** Palette-derived accent, nudged into a range that works as a card colour in both themes. */
    fun accentFrom(bmp: Bitmap): Int? {
        val p = Palette.from(bmp).maximumColorCount(16).generate()
        val sw = p.vibrantSwatch ?: p.darkVibrantSwatch ?: p.dominantSwatch ?: p.mutedSwatch ?: return null
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(sw.rgb, hsl)
        hsl[1] = hsl[1].coerceIn(0.32f, 0.85f)
        hsl[2] = hsl[2].coerceIn(0.36f, 0.56f)
        return ColorUtils.HSLToColor(hsl)
    }
}
