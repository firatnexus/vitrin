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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.firatnexus.vitrin.R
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

    /**
     * Text-and-links-only version of a README (Profile page). Every image is dropped — markdown
     * images, linked badges, reference images and HTML <img>/<svg>/<video> — so nothing is ever
     * fetched; leftover empty links and lines are removed too.
     */
    fun textOnly(src: String): String {
        var s = src.replace("\r\n", "\n")
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("<(svg|video|picture|style|script)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<img[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<h([1-6])[^>]*>(.*?)</h\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))) {
                "\n" + "#".repeat(it.groupValues[1].toInt()) + " " + it.groupValues[2].trim() + "\n"
            }
        // [![alt](img)](href) badges, then ![alt](img) and ![alt][ref] images.
        s = s.replace(Regex("""\[\s*!\[[^\]]*]\([^)]*\)\s*]\([^)]*\)"""), "")
            .replace(Regex("""!\[[^\]]*]\([^)]*\)"""), "")
            .replace(Regex("""!\[[^\]]*]\[[^\]]*]"""), "")
        s = cleanHtml(s)
            .replace(Regex("</?[a-zA-Z][^>]*>"), "")
            .replace(Regex("""\[\s*]\([^)]*\)"""), "")
            .replace(Regex("""(?m)^\s*\[[^\]]+]:\s*\S+.*$"""), "")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        return s.lines().map { it.trimEnd() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n").trim()
    }

    fun parse(src: String): List<Block> {
        val out = mutableListOf<Block>()
        val lines = cleanHtml(src.replace("\r\n", "\n")).lines()
        var i = 0
        val para = StringBuilder()
        // True while the previous line was a list item: plain follow-up lines (lazy continuation
        // or soft line breaks) belong to that item instead of starting a new paragraph.
        var inItem = false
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
                t.isEmpty() -> {
                    flush()
                    // A blank line ends the item unless the next line is indented (multi-paragraph item).
                    val next = lines.getOrNull(i + 1)
                    if (next == null || next.isBlank() || next.length - next.trimStart().length < 2) inItem = false
                }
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
                    inItem = true
                    i++
                    continue
                }
                ordered.matches(t) -> {
                    flush()
                    val m = ordered.find(t)!!
                    out += Block.Bullet(m.groupValues[2], indent / 2, m.groupValues[1] + ".")
                    inItem = true
                    i++
                    continue
                }
                inItem && out.lastOrNull() is Block.Bullet && para.isEmpty() -> {
                    val last = out.removeAt(out.lastIndex) as Block.Bullet
                    out += last.copy(text = (last.text.trimEnd() + " " + t).trim())
                    i++
                    continue
                }
                else -> {
                    if (para.isNotEmpty()) para.append(' ')
                    para.append(t)
                }
            }
            if (t.isNotEmpty()) inItem = false
            i++
        }
        flush()
        return out
    }

    /** 1.2, v2.0.1, 1.1.1-beta.6 … rendered in mono so the dots keep their width. */
    private val versionTok = Regex("""v?\d+(?:\.\d+)+(?:-[0-9A-Za-z]+(?:\.[0-9A-Za-z]+)*)?""")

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
                (ch.isDigit() || ch == 'v') && (i == 0 || !(s[i - 1].isLetterOrDigit() || s[i - 1] == '.')) -> {
                    val m = versionTok.find(s, i)?.takeIf { it.range.first == i }
                    val after = m?.let { s.getOrNull(it.range.last + 1) }
                    if (m != null && (after == null || !after.isLetterOrDigit())) {
                        withStyle(SpanStyle(fontFamily = MonoFamily, fontSize = 0.92.em, letterSpacing = 0.sp)) { append(m.value) }
                        i = m.range.last + 1
                    } else { append(ch); i++ }
                }
                else -> { append(ch); i++ }
            }
        }
    }
}

/**
 * Release notes. With [collapsedLines] > 0 long notes are cut after about that many body lines
 * (measured, not guessed) and get a "Read more" / "Show less" toggle.
 */
@Composable
fun MarkdownText(
    source: String,
    modifier: Modifier = Modifier,
    link: Color = V.colors.brand,
    maxBlocks: Int = Int.MAX_VALUE,
    collapsedLines: Int = 0,
    fade: Color = V.colors.canvas,
) {
    if (collapsedLines <= 0) {
        MarkdownBlocks(source, modifier, link, maxBlocks)
        return
    }
    val density = LocalDensity.current
    val limitPx = with(density) { (V.type.body.lineHeight.toPx() * collapsedLines).toInt() }
    var expanded by rememberSaveable(source) { mutableStateOf(false) }
    var overflows by remember(source) { mutableStateOf(false) }
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clipToBounds()
                .layout { m, cons ->
                    val p = m.measure(cons.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                    val over = p.height > limitPx + limitPx / 8
                    if (over != overflows) overflows = over
                    val h = if (expanded || !over) p.height else limitPx
                    layout(p.width, h) { p.place(0, 0) }
                }
                .drawWithContent {
                    drawContent()
                    if (overflows && !expanded) {
                        val fh = size.height.coerceAtMost(48.dp.toPx())
                        drawRect(
                            Brush.verticalGradient(listOf(fade.copy(alpha = 0f), fade), startY = size.height - fh, endY = size.height),
                            topLeft = Offset(0f, size.height - fh),
                        )
                    }
                },
        ) {
            MarkdownBlocks(source, Modifier.fillMaxWidth(), link, maxBlocks)
        }
        if (overflows) {
            TextAction(
                stringResource(if (expanded) R.string.notes_less else R.string.notes_more),
                onClick = { expanded = !expanded },
                color = link,
                modifier = Modifier.padding(top = 4.dp).offset(x = (-12).dp),
            )
        }
    }
}

@Composable
private fun MarkdownBlocks(source: String, modifier: Modifier, link: Color, maxBlocks: Int) {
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
