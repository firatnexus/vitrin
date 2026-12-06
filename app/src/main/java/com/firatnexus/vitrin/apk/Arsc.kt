package com.firatnexus.vitrin.apk

/** A value of one resource in one configuration. */
data class ResValue(val type: Int, val data: Int, val string: String?, val density: Int, val language: String, val sdk: Int)

/**
 * Minimal resources.arsc reader: resolves a resource id to its simple values in every configuration.
 * Supports dense, OFFSET16 and SPARSE type chunks and compact entries (AAPT2 / AGP 8+). Bags are skipped.
 */
class Arsc private constructor(private val le: Le) {
    private var global: StringPool? = null
    // (packageId, typeId) -> list of type chunk offsets
    private val types = HashMap<Int, MutableList<Int>>()

    private fun load() {
        val b = le.b
        if (b.size < 12 || le.u16(0) != 0x0002) return
        var p = le.u16(2)
        while (p + 8 <= b.size) {
            val type = le.u16(p)
            val size = le.i32(p + 4)
            if (size <= 0) break
            when (type) {
                0x0001 -> global = StringPool(le, p)
                0x0200 -> loadPackage(p, size)
            }
            p += size
        }
    }

    private fun loadPackage(start: Int, size: Int) {
        val pkgId = le.i32(start + 8)
        val headerSize = le.u16(start + 2)
        val typeIdOffset = if (headerSize >= 288) le.i32(start + 284) else 0
        var p = start + headerSize
        val end = start + size
        while (p + 8 <= end) {
            val type = le.u16(p)
            val csize = le.i32(p + 4)
            if (csize <= 0) break
            if (type == 0x0201) {
                val typeId = le.u8(p + 8) + typeIdOffset
                types.getOrPut((pkgId shl 8) or typeId) { mutableListOf() } += p
            }
            p += csize
        }
    }

    fun resolve(id: Int): List<ResValue> {
        val pkg = (id ushr 24) and 0xFF
        val typ = (id ushr 16) and 0xFF
        val entry = id and 0xFFFF
        val chunks = types[(pkg shl 8) or typ] ?: return emptyList()
        val out = ArrayList<ResValue>()
        for (c in chunks) {
            val headerSize = le.u16(c + 2)
            val flags = le.u8(c + 9)
            val entryCount = le.i32(c + 12)
            val entriesStart = le.i32(c + 16)
            val cfg = c + 20
            val cfgSize = le.i32(cfg)
            val density = if (cfgSize >= 16) le.u16(cfg + 14) else 0
            val lang = if (cfgSize >= 12 && le.u8(cfg + 8) != 0) String(byteArrayOf(le.b[cfg + 8], le.b[cfg + 9])) else ""
            val sdk = if (cfgSize >= 28) le.u16(cfg + 24) else 0
            val idx = c + headerSize
            val offset: Long = when {
                flags and 0x01 != 0 -> { // sparse: (u16 index, u16 offset/4)
                    var found = -1L
                    for (i in 0 until entryCount) {
                        if (le.u16(idx + i * 4) == entry) { found = le.u16(idx + i * 4 + 2).toLong() * 4; break }
                    }
                    found
                }
                entry >= entryCount -> -1L
                flags and 0x02 != 0 -> le.u16(idx + entry * 2).let { if (it == 0xFFFF) -1L else it.toLong() * 4 }
                else -> le.u32(idx + entry * 4).let { if (it == 0xFFFFFFFFL) -1L else it }
            }
            if (offset < 0) continue
            val e = c + entriesStart + offset.toInt()
            if (e + 8 > le.b.size) continue
            val eSize = le.u16(e)
            val eFlags = le.u16(e + 2)
            val (vType, vData) = when {
                eFlags and 0x08 != 0 -> (eFlags ushr 8) to le.i32(e + 4) // compact entry
                eFlags and 0x01 != 0 -> continue // complex (bag/style)
                else -> le.u8(e + eSize + 3) to le.i32(e + eSize + 4)
            }
            out += ResValue(vType, vData, if (vType == ResType.STRING) global?.get(vData) else null, density, lang, sdk)
        }
        return out
    }

    /** Follows reference chains; returns final values (strings are file paths for drawables). */
    fun resolveDeep(id: Int, maxDepth: Int = 6): List<ResValue> {
        val out = ArrayList<ResValue>()
        fun go(i: Int, d: Int) {
            if (d > maxDepth) return
            for (v in resolve(i)) {
                if (v.type == ResType.REFERENCE && v.data != 0 && v.data != i) go(v.data, d + 1) else out += v
            }
        }
        go(id, 0)
        return out
    }

    /** Best label for [language] (falls back to the default configuration). */
    fun label(id: Int, language: String): String? {
        val vals = resolveDeep(id).filter { it.type == ResType.STRING && !it.string.isNullOrBlank() }
        return (vals.firstOrNull { it.language == language } ?: vals.firstOrNull { it.language.isEmpty() } ?: vals.firstOrNull())?.string
    }

    companion object {
        fun parse(bytes: ByteArray): Arsc = Arsc(Le(bytes)).also { it.load() }
    }
}
