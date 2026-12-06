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
}
