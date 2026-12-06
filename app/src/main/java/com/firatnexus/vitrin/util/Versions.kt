package com.firatnexus.vitrin.util

/**
 * Lenient semantic-version handling for tags and versionNames such as "v0.2.0", "0.2.0-beta.1",
 * "1.4", "2.0.0-rc.1", "v0.5.0-redesign", "Mira-0.5".
 */
object Versions {
    private data class Parsed(val core: List<Int>, val pre: List<String>)

    private val firstNumber = Regex("""\d+(?:\.\d+)*""")
    private val preWords = Regex("""(?i)(?:^|[-._+\s])(alpha|beta|rc|pre|preview|dev|snapshot|canary|nightly|eap|a|b)(?:[-._]?\d+)*(?:$|[-._+\s])""")

    private fun parse(raw: String?): Parsed? {
        raw ?: return null
        val s = raw.trim()
        val m = firstNumber.find(s) ?: return null
        val core = m.value.split('.').map { it.toIntOrNull() ?: 0 }
        val rest = s.substring(m.range.last + 1).substringBefore('+')
        val pre = rest.trimStart('-', '.', '_', ' ').split('.', '-', '_').filter { it.isNotBlank() }
        return Parsed(core, pre)
    }

    /** True for tags like v1.2.0-rc.1, 1.0.0-beta, v3-alpha2, 2.0.0.dev1 (not for "v0.5.0-redesign"). */
    fun isPreTag(tag: String): Boolean {
        val m = firstNumber.find(tag) ?: return false
        val rest = tag.substring(m.range.last + 1)
        return rest.isNotEmpty() && preWords.containsMatchIn(rest)
    }

    private fun comparePre(a: List<String>, b: List<String>): Int {
        if (a.isEmpty() && b.isEmpty()) return 0
        if (a.isEmpty()) return 1 // release > pre-release
        if (b.isEmpty()) return -1
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrNull(i) ?: return -1
            val y = b.getOrNull(i) ?: return 1
            val xi = x.toIntOrNull()
            val yi = y.toIntOrNull()
            val c = when {
                xi != null && yi != null -> xi.compareTo(yi)
                xi != null -> -1
                yi != null -> 1
                else -> x.lowercase().compareTo(y.lowercase())
            }
            if (c != 0) return c
        }
        return 0
    }

    /** >0 if a is newer than b, <0 if older, 0 if equal; null if either is not version-like. */
    fun compare(a: String?, b: String?): Int? {
        val pa = parse(a) ?: return null
        val pb = parse(b) ?: return null
        val n = maxOf(pa.core.size, pb.core.size)
        for (i in 0 until n) {
            val x = pa.core.getOrElse(i) { 0 }
            val y = pb.core.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return comparePre(pa.pre, pb.pre)
    }

    /** "v2.0.1" for tags and versionNames alike. */
    fun display(tag: String): String {
        val t = tag.trim()
        return if (t.firstOrNull()?.isDigit() == true) "v$t" else t
    }

    /** True when the tag and the APK's own versionName describe different versions. */
    fun differs(tag: String, versionName: String?): Boolean {
        versionName ?: return false
        val c = compare(tag, versionName) ?: return tag.trim().removePrefix("v") != versionName.trim().removePrefix("v")
        return c != 0
    }
}
