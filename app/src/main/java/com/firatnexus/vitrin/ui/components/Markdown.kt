package com.firatnexus.vitrin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.MonoFamily
import com.firatnexus.vitrin.ui.theme.V

/** Small, dependency-free GitHub-flavoured markdown renderer for release notes. */
object Md {
    @Immutable
    sealed class Block {
        data class Heading(val level: Int, val text: String) : Block()
        data class Para(val text: String) : Block()
        data class Bullet(val text: String, val depth: Int, val marker: String) : Block()
        data class Quote(val text: String) : Block()
        data class Code(val text: String) : Block()
        data class Table(val rows: List<List<String>>) : Block()
        data object Rule : Block()
    }

    private val ordered = Regex("""^(\d+)[.)]\s+(.*)$""")
    private val bullet = Regex("""^[-*+]\s+(?:\[([ xX])]\s+)?(.*)$""")

    fun cleanHtml(s: String): String = s
        .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</?(details|summary|p|div|span|sub|sup|kbd|b|i|strong|em|picture|source|center)[^>]*>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<img[^>]*>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<a\\s+[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", RegexOption.IGNORE_CASE)) { "[${it.groupValues[2]}](${it.groupValues[1]})" }

    fun parse(src: String): List<Block> {
        val out = mutableListOf<Block>()
        val lines = cleanHtml(src.replace("\r\n", "\n")).lines()
        var i = 0
        val para = StringBuilder()
        fun flush() {
            if (para.isNotBlank()) out += Block.Para(para.toString().trim())
            para.clear()
        }
        while (i < lines.size) {
            val raw = lines[i]
            val line = raw.trimEnd()
            val t = line.trimStart()
            val indent = line.length - t.length
            when {
                t.startsWith("```") || t.startsWith("~~~") -> {
                    flush()
                    val fence = t.take(3)
                    val sb = StringBuilder()
                    i++
                    while (i < lines.size && !lines[i].trimStart().startsWith(fence)) {
                        sb.appendLine(lines[i]); i++
                    }
                    out += Block.Code(sb.toString().trimEnd())
                }
                t.isEmpty() -> flush()
                t.startsWith("#") && t.trimStart('#').startsWith(" ") -> {
                    flush()
                    val lvl = t.takeWhile { it == '#' }.length.coerceAtMost(6)
                    out += Block.Heading(lvl, t.drop(lvl).trim().trimEnd('#').trim())
                }
                t.matches(Regex("""^([-*_])(\s*\1){2,}$""")) -> { flush(); out += Block.Rule }
                t.startsWith(">") -> {
                    flush()
                    val sb = StringBuilder(t.removePrefix(">").trim())
                    while (i + 1 < lines.size && lines[i + 1].trimStart().startsWith(">")) {
                        i++; sb.append(' ').append(lines[i].trimStart().removePrefix(">").trim())
                    }
                    out += Block.Quote(sb.toString())
                }
                t.startsWith("|") -> {
                    flush()
                    val rows = mutableListOf<List<String>>()
                    var j = i
                    while (j < lines.size && lines[j].trimStart().startsWith("|")) {
                        val cells = lines[j].trim().trim('|').split('|').map { it.trim() }
                        if (!cells.all { it.matches(Regex(":?-{2,}:?")) }) rows += cells
                        j++
                    }
                    i = j - 1
                    out += Block.Table(rows)
                }
                bullet.matches(t) -> {
                    flush()
                    val m = bullet.find(t)!!
                    val check = m.groupValues[1]
                    val marker = when (check) { "" -> "•"; " " -> "☐"; else -> "☑" }
                    out += Block.Bullet(m.groupValues[2], indent / 2, marker)
                }
                ordered.matches(t) -> {
                    flush()
                    val m = ordered.find(t)!!
                    out += Block.Bullet(m.groupValues[2], indent / 2, m.groupValues[1] + ".")
                }
                else -> {
                    if (para.isNotEmpty()) para.append(' ')
                    para.append(t)
                }
            }
            i++
        }
        flush()
        return out
    }

    private val autolink = Regex("""https?://[^\s)<>\]]+""")

    fun inline(text: String, link: Color, codeBg: Color): AnnotatedString = buildAnnotatedString {
        var i = 0
        val s = text
        fun linkStyle() = TextLinkStyles(SpanStyle(color = link, textDecoration = TextDecoration.Underline))
        while (i < s.length) {
            val ch = s[i]
            when {
                ch == '\\' && i + 1 < s.length -> { append(s[i + 1]); i += 2 }
                ch == '`' -> {
                    val end = s.indexOf('`', i + 1)
                    if (end > i) {
                        withStyle(SpanStyle(fontFamily = MonoFamily, background = codeBg)) { append(" " + s.substring(i + 1, end) + " ") }
                        i = end + 1
                    } else { append(ch); i++ }
                }
                (s.startsWith("**", i) || s.startsWith("__", i)) -> {
                    val tok = s.substring(i, i + 2)
                    val end = s.indexOf(tok, i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight(650))) { append(inline(s.substring(i + 2, end), link, codeBg)) }
                        i = end + 2
                    } else { append(tok); i += 2 }
                }
                s.startsWith("~~", i) -> {
                    val end = s.indexOf("~~", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(s.substring(i + 2, end)) }
                        i = end + 2
                    } else { append("~~"); i += 2 }
                }
                (ch == '*' || ch == '_') && i + 1 < s.length && !s[i + 1].isWhitespace() &&
                    (ch == '*' || i == 0 || !s[i - 1].isLetterOrDigit()) -> {
                    val end = s.indexOf(ch, i + 1)
                    if (end > i + 1 && (ch == '*' || end + 1 >= s.length || !s[end + 1].isLetterOrDigit())) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(s.substring(i + 1, end)) }
                        i = end + 1
                    } else { append(ch); i++ }
                }
                ch == '[' -> {
                    val close = s.indexOf(']', i + 1)
                    if (close > i && close + 1 < s.length && s[close + 1] == '(') {
                        val pend = s.indexOf(')', close + 2)
                        if (pend > close) {
                            val label = s.substring(i + 1, close)
                            val url = s.substring(close + 2, pend).trim().substringBefore(' ')
                            if (url.startsWith("http")) {
                                withLink(LinkAnnotation.Url(url, linkStyle())) { append(label) }
                            } else append(label)
                            i = pend + 1
                            continue
                        }
                    }
                    append(ch); i++
                }
                s.startsWith("http://", i) || s.startsWith("https://", i) -> {
                    val m = autolink.find(s, i)!!
                    val url = m.value.trimEnd('.', ',', ';', ':')
                    // Show compare / PR links compactly like GitHub does.
                    val shown = url.removePrefix("https://github.com/").let {
                        when {
                            it.contains("/pull/") -> "#" + it.substringAfterLast("/pull/")
                            it.contains("/compare/") -> it.substringAfterLast("/compare/")
                            else -> url.removePrefix("https://")
                        }
                    }
                    withLink(LinkAnnotation.Url(url, linkStyle())) { append(shown) }
                    i += url.length
                }
                else -> { append(ch); i++ }
            }
        }
    }
}

@Composable
fun MarkdownText(source: String, modifier: Modifier = Modifier, link: Color = V.colors.brand, maxBlocks: Int = Int.MAX_VALUE) {
    val c = V.colors
    val t = V.type
    val blocks = remember(source) { Md.parse(source) }
    val codeBg = c.surfaceAlt
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.take(maxBlocks).forEach { b ->
            when (b) {
                is Md.Block.Heading -> Text(
                    Md.inline(b.text, link, codeBg),
                    style = when (b.level) { 1 -> t.title; 2 -> t.titleSmall; else -> t.subtitle },
                    color = c.ink,
                    modifier = Modifier.padding(top = if (b.level <= 2) 8.dp else 4.dp),
                )
                is Md.Block.Para -> Text(Md.inline(b.text, link, codeBg), style = t.body, color = c.ink2)
                is Md.Block.Bullet -> Row(Modifier.padding(start = (b.depth * 16).dp)) {
                    Text(b.marker, style = t.body, color = c.ink3, modifier = Modifier.width(22.dp))
                    Text(Md.inline(b.text, link, codeBg), style = t.body, color = c.ink2)
                }
                is Md.Block.Quote -> Row {
                    Box(Modifier.width(3.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(c.hairline))
                    Spacer(Modifier.width(12.dp))
                    Text(Md.inline(b.text, link, codeBg), style = t.body.copy(fontStyle = FontStyle.Italic), color = c.ink2)
                }
                is Md.Block.Code -> Text(
                    b.text, style = t.mono, color = c.ink,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceAlt)
                        .horizontalScroll(rememberScrollState()).padding(14.dp),
                )
                is Md.Block.Table -> Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface)
                        .horizontalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    b.rows.forEachIndexed { idx, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { cell ->
                                Text(
                                    Md.inline(cell, link, codeBg),
                                    style = if (idx == 0) t.bodySmall.copy(fontWeight = FontWeight(600)) else t.bodySmall,
                                    color = c.ink2, modifier = Modifier.width(120.dp),
                                )
                            }
                        }
                    }
                }
                Md.Block.Rule -> Hairline()
            }
        }
    }
}
