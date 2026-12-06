package com.firatnexus.vitrin.util

/** Lenient semantic-version comparison for tags such as "v0.2.0", "0.2.0-beta.1", "1.4". */
object Versions {
    private data class Parsed(val core: List<Int>, val pre: String?)

    private fun parse(raw: String): Parsed? {
        var s = raw.trim().removePrefix("v").removePrefix("V")
        s = s.substringBefore('+')
        val core = s.substringBefore('-')
        val pre = if (s.contains('-')) s.substringAfter('-') else null
        val nums = core.split('.').map { part -> part.takeWhile { it.isDigit() } }
        if (nums.isEmpty() || nums.first().isEmpty()) return null
        return Parsed(nums.map { it.toIntOrNull() ?: 0 }, pre)
    }

    /** >0 if a is newer than b, <0 if older, 0 if equal; null if either is not version-like. */
    fun compare(a: String, b: String): Int? {
        val pa = parse(a) ?: return null
        val pb = parse(b) ?: return null
        val n = maxOf(pa.core.size, pb.core.size)
        for (i in 0 until n) {
            val x = pa.core.getOrElse(i) { 0 }
            val y = pb.core.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return when {
            pa.pre == null && pb.pre == null -> 0
            pa.pre == null -> 1
            pb.pre == null -> -1
            else -> pa.pre.compareTo(pb.pre)
        }
    }

    fun display(tag: String): String {
        val t = tag.trim()
        return if (t.firstOrNull()?.isDigit() == true) "v$t" else t
    }
}
