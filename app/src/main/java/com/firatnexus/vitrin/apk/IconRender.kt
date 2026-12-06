package com.firatnexus.vitrin.apk

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import androidx.core.graphics.drawable.toBitmap
import com.firatnexus.vitrin.install.ApkInspector
import java.io.File

data class RenderedIcon(val file: File, val fullBleed: Boolean, val accent: Int?)

/**
 * Turns a launcher icon drawable into a cached PNG.
 *
 * Adaptive icons (mipmap-anydpi-v26/…xml): background + foreground layers are drawn WITHOUT the
 * device mask, cropped to the visible 2/3 the way launchers do (layers are 1.5× the icon). The
 * result is a full-bleed square that Vitrin clips to its own rounded shape. The monochrome layer
 * is ignored. Legacy bitmap icons keep their own shape and transparency.
 */
object IconRender {
    const val SIZE = 192

    fun loadIcon(pm: PackageManager, ai: ApplicationInfo): Drawable? {
        if (ai.icon == 0) return null // no icon declared: never fall back to the generic robot
        return runCatching {
            pm.getResourcesForApplication(ai).getDrawableForDensity(ai.icon, DisplayMetrics.DENSITY_XXXHIGH, null)
        }.getOrNull()
    }

    fun render(d: Drawable, out: File): RenderedIcon? = runCatching {
        val bmp: Bitmap
        val fullBleed: Boolean
        if (d is AdaptiveIconDrawable) {
            bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val inset = SIZE / 4
            for (layer in listOfNotNull(d.background, d.foreground)) {
                layer.setBounds(-inset, -inset, SIZE + inset, SIZE + inset)
                layer.draw(c)
            }
            fullBleed = true
        } else {
            bmp = d.toBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            fullBleed = opaqueCorners(bmp)
        }
        if (isBlank(bmp)) return null
        save(bmp, out)
        RenderedIcon(out, fullBleed, ApkInspector.accentFrom(bmp))
    }.getOrNull()

    fun fromBitmap(src: Bitmap, out: File): RenderedIcon? {
        val bmp = if (src.width != SIZE || src.height != SIZE) Bitmap.createScaledBitmap(src, SIZE, SIZE, true) else src
        if (isBlank(bmp)) return null
        save(bmp, out)
        return RenderedIcon(out, opaqueCorners(bmp), ApkInspector.accentFrom(bmp))
    }

    private fun save(bmp: Bitmap, out: File) {
        out.parentFile?.mkdirs()
        val tmp = File(out.parentFile, out.name + ".tmp")
        tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!tmp.renameTo(out)) { out.delete(); tmp.renameTo(out) }
    }

    private fun opaqueCorners(b: Bitmap): Boolean {
        val i = (b.width * 0.03f).toInt().coerceAtLeast(1)
        val pts = listOf(i to i, b.width - 1 - i to i, i to b.height - 1 - i, b.width - 1 - i to b.height - 1 - i)
        return pts.all { (x, y) -> (b.getPixel(x, y) ushr 24) > 200 }
    }

    private fun isBlank(b: Bitmap): Boolean {
        val step = (b.width / 12).coerceAtLeast(1)
        var x = 0
        while (x < b.width) {
            var y = 0
            while (y < b.height) {
                if ((b.getPixel(x, y) ushr 24) > 16) return false
                y += step
            }
            x += step
        }
        return true
    }
}
