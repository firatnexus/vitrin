package com.firatnexus.vitrin.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownParseTest {
    @Test fun listContinuationStaysInItem() {
        val b = Md.parse("- First item that\n  wraps onto a second line\n- Second\ncontinues lazily\n\nAfter.")
        assertEquals(3, b.size)
        assertEquals("First item that wraps onto a second line", (b[0] as Md.Block.Bullet).text)
        assertEquals("Second continues lazily", (b[1] as Md.Block.Bullet).text)
        assertEquals("After.", (b[2] as Md.Block.Para).text)
    }

    @Test fun softBreaksJoinParagraph() {
        val b = Md.parse("This sentence is\nbroken in the middle.\n\nNext")
        assertEquals("This sentence is broken in the middle.", (b[0] as Md.Block.Para).text)
        assertEquals(2, b.size)
    }

    @Test fun orderedContinuation() {
        val b = Md.parse("1. Step one\n   more text\n2. Step two")
        assertEquals("Step one more text", (b[0] as Md.Block.Bullet).text)
        assertEquals(2, b.size)
    }

    @Test fun headingAfterItemEndsIt() {
        val b = Md.parse("- item\n## Title\ntext")
        assertEquals(3, b.size)
    }

    @Test fun readmeTextOnlyDropsEveryImage() {
        val src = """
            <h1 align="center">Hi, I'm Fırat</h1>
            <p align="center"><img src="https://example.com/banner.gif" width="600"></p>

            [![Stats](https://github-readme-stats.vercel.app/api?username=x)](https://github.com/x)
            ![snake](https://raw.githubusercontent.com/x/x/output/snake.svg)
            ![logo][ref]

            I build **Android** apps. See [my site](https://example.org).

            <a href="https://t.me/x"><img src="https://img.shields.io/badge/x"/></a>

            [ref]: https://example.com/logo.png
        """.trimIndent()
        val out = Md.textOnly(src)
        listOf("img", "vercel", "snake", "shields", "banner", "logo.png", "![").forEach {
            org.junit.Assert.assertFalse("left '$it' in: $out", out.contains(it))
        }
        org.junit.Assert.assertTrue(out.contains("# Hi, I'm Fırat"))
        org.junit.Assert.assertTrue(out.contains("[my site](https://example.org)"))
        val blocks = Md.parse(out)
        org.junit.Assert.assertTrue(blocks.first() is Md.Block.Heading)
    }
}
