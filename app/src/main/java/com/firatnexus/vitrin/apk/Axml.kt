package com.firatnexus.vitrin.apk

/** One attribute of a compiled XML element. */
data class AxAttr(val name: String, val resId: Int, val type: Int, val data: Int, val string: String?)

data class AxElement(val name: String, val depth: Int, val attrs: List<AxAttr>) {
    fun attr(resId: Int, name: String): AxAttr? =
        attrs.firstOrNull { it.resId == resId } ?: attrs.firstOrNull { it.name == name }
}

/** Minimal parser for Android binary XML (AndroidManifest.xml and compiled res/ XML files). */
object Axml {
    const val ATTR_LABEL = 0x01010001
    const val ATTR_ICON = 0x01010002
    const val ATTR_VERSION_CODE = 0x0101021b
    const val ATTR_VERSION_NAME = 0x0101021c

    fun parse(bytes: ByteArray): List<AxElement> {
        val le = Le(bytes)
        if (bytes.size < 8 || le.u16(0) != 0x0003) return emptyList()
        var p = le.u16(2)
        val end = minOf(le.i32(4), bytes.size)
        var pool: StringPool? = null
        var resMap = IntArray(0)
        var depth = 0
        val out = ArrayList<AxElement>()
        while (p + 8 <= end) {
            val type = le.u16(p)
            val headerSize = le.u16(p + 2)
            val size = le.i32(p + 4)
            if (size <= 0) break
            when (type) {
                0x0001 -> pool = StringPool(le, p)
                0x0180 -> resMap = IntArray((size - headerSize) / 4) { le.i32(p + headerSize + it * 4) }
                0x0102 -> {
                    val ext = p + headerSize
                    val name = pool?.get(le.i32(ext + 4)) ?: ""
                    val attrStart = le.u16(ext + 8)
                    val attrSize = le.u16(ext + 10)
                    val count = le.u16(ext + 12)
                    val attrs = ArrayList<AxAttr>(count)
                    for (i in 0 until count) {
                        val a = ext + attrStart + i * attrSize
                        val nameIdx = le.i32(a + 4)
                        val raw = le.i32(a + 8)
                        val dType = le.u8(a + 15)
                        val data = le.i32(a + 16)
                        attrs += AxAttr(
                            name = pool?.get(nameIdx) ?: "",
                            resId = if (nameIdx in resMap.indices) resMap[nameIdx] else 0,
                            type = dType,
                            data = data,
                            string = if (raw >= 0) pool?.get(raw) else if (dType == ResType.STRING) pool?.get(data) else null,
                        )
                    }
                    out += AxElement(name, depth, attrs)
                    depth++
                }
                0x0103 -> depth--
            }
            p += size
        }
        return out
    }

    data class Manifest(
        val packageName: String,
        val versionCode: Long,
        val versionName: String?,
        val labelRef: Int,
        val labelText: String?,
        val iconRef: Int,
    )

    fun manifest(bytes: ByteArray): Manifest? {
        val els = parse(bytes)
        val m = els.firstOrNull { it.name == "manifest" } ?: return null
        val pkg = m.attrs.firstOrNull { it.name == "package" }?.string ?: return null
        val vc = m.attr(ATTR_VERSION_CODE, "versionCode")
        val vn = m.attr(ATTR_VERSION_NAME, "versionName")
        val app = els.firstOrNull { it.name == "application" }
        val label = app?.attr(ATTR_LABEL, "label")
        val icon = app?.attr(ATTR_ICON, "icon")
        return Manifest(
            packageName = pkg,
            versionCode = vc?.data?.toLong()?.and(0xFFFFFFFFL) ?: 0L,
            versionName = vn?.string,
            labelRef = if (label?.type == ResType.REFERENCE) label.data else 0,
            labelText = if (label?.type == ResType.STRING) label.string else null,
            iconRef = if (icon?.type == ResType.REFERENCE) icon.data else 0,
        )
    }

    /** Resource references (@drawable/…, @color/…) used anywhere in a compiled XML file. */
    fun references(bytes: ByteArray): Set<Int> =
        parse(bytes).flatMap { e -> e.attrs.filter { it.type == ResType.REFERENCE && it.data != 0 }.map { it.data } }.toSet()
}
