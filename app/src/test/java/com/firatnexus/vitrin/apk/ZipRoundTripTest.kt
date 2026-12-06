package com.firatnexus.vitrin.apk

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ZipRoundTripTest {
    @Test
    fun readsDeflatedAndStoredEntriesThroughRanges() {
        val bos = ByteArrayOutputStream()
        val big = ByteArray(200_000) { (it % 251).toByte() }
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry("AndroidManifest.xml")); z.write("manifest".toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("res/a.png")); z.write(big); z.closeEntry()
            z.putNextEntry(ZipEntry("res/b.xml")); z.write("b".repeat(5000).toByteArray()); z.closeEntry()
        }
        val bytes = bos.toByteArray()
        var calls = 0
        val zip = RemoteZip({ off, len -> calls++; bytes.copyOfRange(off.toInt(), off.toInt() + len) }, bytes.size.toLong())
        val got = zip.readAll(listOf("res/a.png", "res/b.xml", "AndroidManifest.xml"))
        assertArrayEquals(big, got["res/a.png"])
        assertEquals("b".repeat(5000), String(got.getValue("res/b.xml")))
        assertEquals("manifest", String(got.getValue("AndroidManifest.xml")))

        val mini = ByteArrayOutputStream().also { MiniZip.write(got, it) }.toByteArray()
        val names = ArrayList<String>()
        ZipInputStream(mini.inputStream()).use { zi ->
            while (true) {
                val e = zi.nextEntry ?: break
                names += e.name
                val data = zi.readBytes()
                assertArrayEquals(got[e.name], data)
            }
        }
        assertEquals("AndroidManifest.xml", names.first())
    }
}
