package com.firatnexus.vitrin.apk

/** Little-endian readers over a byte array. Pure Kotlin, no Android dependencies (unit-testable). */
internal class Le(val b: ByteArray) {
    fun u8(o: Int): Int = b[o].toInt() and 0xFF
    fun u16(o: Int): Int = u8(o) or (u8(o + 1) shl 8)
    fun u32(o: Int): Long = (u16(o).toLong()) or (u16(o + 2).toLong() shl 16)
    fun i32(o: Int): Int = u32(o).toInt()
}

/** Android ResStringPool (UTF-8 or UTF-16). */
internal class StringPool(private val le: Le, private val start: Int) {
    private val count = le.i32(start + 8)
    private val flags = le.i32(start + 16)
    private val stringsStart = le.i32(start + 20)
    private val utf8 = flags and 0x100 != 0
    private val cache = arrayOfNulls<String>(count.coerceAtLeast(0))
    val size get() = count

    fun get(i: Int): String? {
        if (i < 0 || i >= count) return null
        cache[i]?.let { return it }
        val off = le.i32(start + le.u16(start + 2) + i * 4)
        var p = start + stringsStart + off
        val s = if (utf8) {
            // char length (1-2 bytes), then byte length (1-2 bytes)
            if (le.u8(p) and 0x80 != 0) p += 2 else p += 1
            var n = le.u8(p)
            if (n and 0x80 != 0) { n = ((n and 0x7F) shl 8) or le.u8(p + 1); p += 2 } else p += 1
            String(le.b, p, n, Charsets.UTF_8)
        } else {
            var n = le.u16(p)
            if (n and 0x8000 != 0) { n = ((n and 0x7FFF) shl 16) or le.u16(p + 2); p += 4 } else p += 2
            String(le.b, p, n * 2, Charsets.UTF_16LE)
        }
        cache[i] = s
        return s
    }
}

/** Res_value data types we care about. */
object ResType {
    const val REFERENCE = 0x01
    const val STRING = 0x03
    const val INT_DEC = 0x10
    const val INT_HEX = 0x11
}
