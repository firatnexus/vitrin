package com.firatnexus.vitrin.apk

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * Developer-only check against real APKs in $VITRIN_APK_DIR (skipped when not set, e.g. in CI).
 * Writes the reduced "icon APK" next to each input so it can be inspected with aapt2.
 */
class LocalApkProbeTest {
    @Test
    fun probeLocalApks() {
        val dir = System.getenv("VITRIN_APK_DIR")?.let(::File)
        assumeTrue(dir != null && dir.isDirectory)
        val outDir = File(dir, "mini").apply { mkdirs() }
        for (f in dir!!.listFiles { x -> x.name.endsWith(".apk") }!!.sortedBy { it.name }) {
            val raf = RandomAccessFile(f, "r")
            var requests = 0
            val zip = RemoteZip({ off, len ->
                requests++
                ByteArray(len).also { raf.seek(off); raf.readFully(it) }
            }, f.length())
            val files = zip.readAll(listOf("AndroidManifest.xml", "resources.arsc"))
            val m = Axml.manifest(files.getValue("AndroidManifest.xml"))!!
            val arsc = Arsc.parse(files.getValue("resources.arsc"))
            val label = if (m.labelRef != 0) arsc.label(m.labelRef, "tr") else m.labelText
            val icon = IconResources.files(m.iconRef, arsc, { zip.readAll(it) })
            File(outDir, f.name).outputStream().use { MiniZip.write(files + icon, it) }
            println("${f.name}: pkg=${m.packageName} vc=${m.versionCode} vn=${m.versionName} label=$label icon=0x${m.iconRef.toString(16)} files=${icon.keys} requests=$requests bytes=${zip.bytesRead}/${f.length()}")
            raf.close()
        }
    }
}
