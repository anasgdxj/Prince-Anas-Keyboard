package com.anasgdxj.princekeyboard

import com.anasgdxj.princekeyboard.data.ArabicDecorationStyle
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicTextDecorationsTest {
    @Test
    fun `decoration styles preserve the original text exactly`() {
        val value = "السلام عليكم"
        assertEquals("꧁ السلام عليكم ꧂", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.ROYAL))
        assertEquals("『السلام عليكم』", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.ARABIC_FRAME))
        assertEquals("༺ السلام عليكم ༻", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.FLOURISH))
        assertEquals("✦ السلام عليكم ✦", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.STARS))
        assertEquals("❖ السلام عليكم ❖", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.DIAMOND))
        assertEquals("۞ السلام عليكم ۞", ArabicTextDecorations.decorate(value, ArabicDecorationStyle.ORNAMENT))
    }

    @Test
    fun `empty input remains empty and diacritics append without replacing text`() {
        assertEquals("", ArabicTextDecorations.decorate("", ArabicDecorationStyle.ROYAL))
        assertEquals("مرحباَ", ArabicTextDecorations.appendDiacritic("مرحبا", ArabicTextDecorations.diacritics.first()))
        assertEquals(10, ArabicTextDecorations.diacritics.size)
        assertTrue(ArabicTextDecorations.diacritics.all { it.mark.isNotEmpty() })
    }
}
