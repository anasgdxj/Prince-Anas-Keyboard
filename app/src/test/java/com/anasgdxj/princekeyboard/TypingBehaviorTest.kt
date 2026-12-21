package com.anasgdxj.princekeyboard

import com.anasgdxj.princekeyboard.engine.TypingBehavior
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingBehaviorTest {
    @Test
    fun `auto capitalization starts a sentence and resumes after terminal punctuation`() {
        assertTrue(TypingBehavior.shouldAutoCapitalize(""))
        assertTrue(TypingBehavior.shouldAutoCapitalize("   "))
        assertTrue(TypingBehavior.shouldAutoCapitalize("hello. "))
        assertTrue(TypingBehavior.shouldAutoCapitalize("hello!   "))
        assertTrue(TypingBehavior.shouldAutoCapitalize("مرحبا؟ "))
        assertTrue(TypingBehavior.shouldAutoCapitalize("first line\n"))
        assertTrue(TypingBehavior.shouldAutoCapitalize("first line\n  "))
        assertTrue(TypingBehavior.shouldAutoCapitalize("hello."))
        assertFalse(TypingBehavior.shouldAutoCapitalize("hello "))
        assertFalse(TypingBehavior.shouldAutoCapitalize("hello, "))
    }

    @Test
    fun `double space converts only within the configured interval in ordinary prose`() {
        assertTrue(
            TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                beforeCursor = "hello ",
                lastSpaceAtMillis = 1_000L,
                nowMillis = 1_450L,
                enabled = true,
                hasSelection = false,
            ),
        )
        assertFalse(
            TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                beforeCursor = "hello ",
                lastSpaceAtMillis = 1_000L,
                nowMillis = 1_451L,
                enabled = true,
                hasSelection = false,
            ),
        )
        assertFalse(
            TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                beforeCursor = "hello ",
                lastSpaceAtMillis = 1_000L,
                nowMillis = 1_100L,
                enabled = false,
                hasSelection = false,
            ),
        )
    }

    @Test
    fun `double space never rewrites selections repeated whitespace or punctuation`() {
        val rejectedInputs = listOf("hello. ", "hello! ", "hello؟ ", "hello  ", " ")
        rejectedInputs.forEach { input ->
            assertFalse(
                TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                    beforeCursor = input,
                    lastSpaceAtMillis = 1_000L,
                    nowMillis = 1_100L,
                    enabled = true,
                    hasSelection = false,
                ),
            )
        }
        assertFalse(
            TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                beforeCursor = "hello ",
                lastSpaceAtMillis = 1_000L,
                nowMillis = 1_100L,
                enabled = true,
                hasSelection = true,
            ),
        )
        assertFalse(
            TypingBehavior.shouldConvertDoubleSpaceToPeriod(
                beforeCursor = null,
                lastSpaceAtMillis = 1_000L,
                nowMillis = 1_100L,
                enabled = true,
                hasSelection = false,
            ),
        )
    }
}
