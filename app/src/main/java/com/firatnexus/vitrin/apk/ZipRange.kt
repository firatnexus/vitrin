package com.firatnexus.vitrin.apk

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Inflater

/** Random access to a remote file (HTTP Range) or anything else. */
fun interface RangeSource {
    /** Returns exactly [length] bytes starting at [offset]. */
    fun read(offset: Long, length: Int): ByteArray
}

data class ZipEntryRef(val name: String, val method: Int, val compSize: Long, val size: Long, val localOffset: Long)

/**
 * Reads single entries out of a zip (APK) through a [RangeSource]: the end-of-central-directory
 * record and central directory first, then only the entries we need. No zip64 (APKs < 4 GB).
 */
class RemoteZip(private val src: RangeSource, private val totalSize: Long) {
    var bytesRead = 0L
        private set

    private fun get(off: Long, len: Int): ByteArray = src.read(off, len).also { bytesRead += it.size }

    val entries: Map<String, ZipEntryRef> by lazy { readCentralDirectory() }

    private fun readCentralDirectory(): Map<String, ZipEntryRef> {
        val tailLen = minOf(totalSize, 65_557L + 22).toInt()
        val tailOff = totalSize - tailLen
        val tail = get(tailOff, tailLen)
        val le = Le(tail)
        var eocd = -1
        for (i in tail.size - 22 downTo 0) {
            if (le.i32(i) == 0x06054b50) { eocd = i; break }
        }
        require(eocd >= 0) { "EOCD not found" }
        val cdSize = le.u32(eocd + 12)
        val cdOff = le.u32(eocd + 16)
        val cd = if (cdOff >= tailOff) {
            val s = (cdOff - tailOff).toInt()
            tail.copyOfRange(s, s + cdSize.toInt())
        } else {
            get(cdOff, cdSize.toInt())
        }
        val c = Le(cd)
        val out = LinkedHashMap<String, ZipEntryRef>()
        var p = 0
        while (p + 46 <= cd.size && c.i32(p) == 0x02014b50) {
            val method = c.u16(p + 10)
            val comp = c.u32(p + 20)
            val size = c.u32(p + 24)
            val nameLen = c.u16(p + 28)
            val extraLen = c.u16(p + 30)
            val commentLen = c.u16(p + 32)
            val local = c.u32(p + 42)
            val name = String(cd, p + 46, nameLen, Charsets.UTF_8)
            out[name] = ZipEntryRef(name, method, comp, size, local)
            p += 46 + nameLen + extraLen + commentLen
        }
        return out
    }

    /**
     * Reads and decompresses [names]. Neighbouring entries are fetched together in one request when
     * the gap between them is small, so a handful of icon files usually costs one or two requests.
     */
    fun readAll(names: Collection<String>, gap: Long = 48 * 1024): Map<String, ByteArray> {
        val refs = names.mapNotNull { entries[it] }.sortedBy { it.localOffset }
        val out = HashMap<String, ByteArray>()
        var i = 0
        while (i < refs.size) {
            var j = i
            var end = refs[i].localOffset + 30 + 512 + refs[i].compSize
            while (j + 1 < refs.size && refs[j + 1].localOffset - end <= gap) {
                j++
                end = maxOf(end, refs[j].localOffset + 30 + 512 + refs[j].compSize)
            }
            val start = refs[i].localOffset
            val len = (minOf(end, totalSize) - start).toInt()
            val block = get(start, len)
            for (k in i..j) {
                val r = refs[k]
                val rel = (r.localOffset - start).toInt()
                val bl = Le(block)
                var dataStart = rel + 30 + bl.u16(rel + 26) + bl.u16(rel + 28)
                val raw = if (dataStart + r.compSize <= block.size) {
                    block.copyOfRange(dataStart, dataStart + r.compSize.toInt())
                } else {
                    // Unusually large local extra field: fetch this entry on its own.
                    val head = get(r.localOffset, 30)
                    val hl = Le(head)
                    dataStart = 30 + hl.u16(26) + hl.u16(28)
                    get(r.localOffset + dataStart, r.compSize.toInt())
                }
                out[r.name] = when (r.method) {
                    0 -> raw
                    8 -> inflate(raw, r.size.toInt())
                    else -> continue
                }
            }
            i = j + 1
        }
        return out
    }

    private fun inflate(raw: ByteArray, size: Int): ByteArray {
        val inf = Inflater(true)
        try {
            inf.setInput(raw)
            val buf = ByteArray(size)
            var n = 0
            while (n < size && !inf.finished()) {
                val r = inf.inflate(buf, n, size - n)
                if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break
                n += r
            }
            return buf
        } finally {
            inf.end()
        }
    }
}

/**
 * Writes a tiny STORED zip with every entry 4-byte aligned (Android requires resources.arsc to be
 * uncompressed and aligned before PackageManager will parse an APK targeting API 30+).
 */
object MiniZip {
    fun write(entries: Map<String, ByteArray>, out: OutputStream) {
        val bos = ByteArrayOutputStream()
        val central = ByteArrayOutputStream()
        var count = 0
        fun w16(s: OutputStream, v: Int) { s.write(v and 0xFF); s.write((v ushr 8) and 0xFF) }
        fun w32(s: OutputStream, v: Long) { w16(s, (v and 0xFFFF).toInt()); w16(s, ((v ushr 16) and 0xFFFF).toInt()) }
        // Manifest first, like real APKs.
        val ordered = entries.entries.sortedBy { if (it.key == "AndroidManifest.xml") 0 else if (it.key == "resources.arsc") 1 else 2 }
        for ((name, data) in ordered) {
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            val crc = CRC32().apply { update(data) }.value
            val offset = bos.size().toLong()
            val pad = ((4 - ((offset + 30 + nameBytes.size) % 4)) % 4).toInt()
            w32(bos, 0x04034b50); w16(bos, 10); w16(bos, 0); w16(bos, 0); w16(bos, 0); w16(bos, 0x21)
            w32(bos, crc); w32(bos, data.size.toLong()); w32(bos, data.size.toLong())
            w16(bos, nameBytes.size); w16(bos, pad); bos.write(nameBytes); repeat(pad) { bos.write(0) }
            bos.write(data)
            w32(central, 0x02014b50); w16(central, 10); w16(central, 10); w16(central, 0); w16(central, 0)
            w16(central, 0); w16(central, 0x21); w32(central, crc); w32(central, data.size.toLong()); w32(central, data.size.toLong())
            w16(central, nameBytes.size); w16(central, 0); w16(central, 0); w16(central, 0); w16(central, 0)
            w32(central, 0); w32(central, offset); central.write(nameBytes)
            count++
        }
        val cdOffset = bos.size().toLong()
        val cd = central.toByteArray()
        bos.write(cd)
        w32(bos, 0x06054b50); w16(bos, 0); w16(bos, 0); w16(bos, count); w16(bos, count)
        w32(bos, cd.size.toLong()); w32(bos, cdOffset); w16(bos, 0)
        out.write(bos.toByteArray())
    }
}

/** Decides which entries are needed to render the launcher icon. */
object IconResources {
    private const val ANY_DPI = 0xFFFE

    /**
     * Keeps what a modern phone would load: the anydpi (adaptive) variant when present, and the
     * highest-density bitmap variant (needed for non-adaptive icons and bitmap foregrounds).
     */
    fun pickConfigs(values: List<ResValue>): List<ResValue> {
        val files = values.filter { it.type == ResType.STRING }
        if (files.size <= 1) return values
        val any = files.filter { it.density == ANY_DPI }
        val best = files.filter { it.density != ANY_DPI && it.density != 0xFFFF }.maxByOrNull { it.density }
            ?: files.firstOrNull { it.density == 0 }
        return (any + listOfNotNull(best)).ifEmpty { files }
    }

    /** Every file (and nested XML dependency) behind [iconId], walking references in compiled XML. */
    fun files(iconId: Int, arsc: Arsc, readXml: (Collection<String>) -> Map<String, ByteArray>, maxFiles: Int = 40): Map<String, ByteArray> {
        val collected = LinkedHashMap<String, ByteArray>()
        val seenIds = HashSet<Int>()
        var frontier = setOf(iconId)
        var rounds = 0
        while (frontier.isNotEmpty() && rounds++ < 6 && collected.size < maxFiles) {
            val paths = frontier.filter { seenIds.add(it) }
                .flatMap { pickConfigs(arsc.resolveDeep(it)) }
                .mapNotNull { v -> v.string?.takeIf { v.type == ResType.STRING && it.startsWith("res/") } }
                .filter { it !in collected }
                .distinct()
                .take(maxFiles - collected.size)
            if (paths.isEmpty()) break
            val got = readXml(paths)
            collected.putAll(got)
            frontier = got.filterKeys { it.endsWith(".xml") }.values
                .flatMap { Axml.references(it) }
                .filter { (it ushr 24) == 0x7f } // app's own resources; framework ones come from the device
                .toSet()
        }
        return collected
    }
}
