package com.firatnexus.vitrin.util

import java.util.Locale

/**
 * Upper-casing for labels. Turkish casing (i → İ, ı → I) is applied only when the text is Turkish
 * (the UI language is Turkish and the text comes from Turkish resources). Brand names keep their
 * Latin capitals in every language: Xiaomi → XIAOMI (never XİAOMİ), MIUI, HyperOS → HYPEROS.
 */
object Upper {
    private val TR = Locale.forLanguageTag("tr")
    val brands = listOf(
        "Xiaomi", "Redmi", "POCO", "MIUI", "HyperOS", "GitHub", "Vitrin", "Android", "README", "APK", "OLED", "Kotlin",
    )
    private val brandRx = Regex(brands.joinToString("|") { Regex.escape(it) }, RegexOption.IGNORE_CASE)

    fun apply(text: String, turkish: Boolean): String {
        if (!turkish) return text.uppercase(Locale.ROOT)
        val out = StringBuilder(text.length + 4)
        var last = 0
        for (m in brandRx.findAll(text)) {
            out.append(text.substring(last, m.range.first).uppercase(TR))
            out.append(m.value.uppercase(Locale.ROOT))
            last = m.range.last + 1
        }
        out.append(text.substring(last).uppercase(TR))
        return out.toString()
    }
}
