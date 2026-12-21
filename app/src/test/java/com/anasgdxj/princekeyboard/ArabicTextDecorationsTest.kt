package com.anasgdxj.princekeyboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import com.anasgdxj.princekeyboard.data.DecorationGroup
import com.anasgdxj.princekeyboard.data.DecorationPreferences
import com.anasgdxj.princekeyboard.data.DecorationTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArabicTextDecorationsTest {
    @Test
    fun fourLegacyInspiredDecorationSectionsEachExposeTwentyFourOptions() {
        assertEquals(4, DecorationGroup.entries.size)
        DecorationGroup.entries.forEach { group ->
            assertEquals(24, ArabicTextDecorations.optionsFor(group).size)
        }
        assertEquals(96, ArabicTextDecorations.options.map { it.id }.distinct().size)
        assertEquals(25, ArabicTextDecorations.quickEmoticons.size)
    }

    @Test
    fun arabicV3TransformationUsesCompatibleArabicCharacterVariants() {
        val option = ArabicTextDecorations.optionsFor(DecorationGroup.CLASSIC_V3).first()
        val decorated = option.apply("كيبورد البرنس فهودي")
        assertTrue(decorated.contains("ڪ"))
        assertTrue(decorated.contains("ۅ"))
        assertTrue(decorated.startsWith(option.prefix))
        assertTrue(decorated.endsWith(option.suffix))
    }

    @Test
    fun latinAlphabetTransformsRetainPunctuationAndMapLetters() {
        val bold = ArabicTextDecorations.options.first {
            it.transform == DecorationTransform.LATIN_BOLD
        }.apply("Hello 123!")
        val selected = ArabicTextDecorations.options.first { it.transform == DecorationTransform.LATIN_BOLD }
        assertTrue(bold.startsWith(selected.prefix))
        assertTrue(bold.contains("𝐇𝐞𝐥𝐥𝐨"))
        assertTrue(bold.contains("123!"))
        assertTrue(bold.endsWith(selected.suffix))
    }

    @Test
    fun decorationPreferencesPersistPerStyleAndCanBeReset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = DecorationPreferences(context)
        preferences.resetAll()
        val target = ArabicTextDecorations.options.first()
        assertTrue(target.id in preferences.enabledOptionIds())
        preferences.setEnabled(target.id, false)
        assertFalse(target.id in preferences.enabledOptionIds())
        preferences.setEnabled(target.id, true)
        assertTrue(target.id in preferences.enabledOptionIds())
        ArabicTextDecorations.options.forEach { preferences.setEnabled(it.id, false) }
        preferences.resetAll()
        assertEquals(ArabicTextDecorations.options.map { it.id }.toSet(), preferences.enabledOptionIds())
    }

    @Test
    fun arabicDiacriticsAppendWithoutReplacingExistingText() {
        val fatha = ArabicTextDecorations.diacritics.first()
        assertEquals("مرحباَ", ArabicTextDecorations.appendDiacritic("مرحبا", fatha))
        assertEquals("مرحباَ، ", ArabicTextDecorations.appendDiacritic("مرحبا، ", fatha))
        assertEquals("مرحباًَ!", ArabicTextDecorations.appendDiacritic("مرحباً!", fatha))
        assertEquals("hello", ArabicTextDecorations.appendDiacritic("hello", fatha))
        assertEquals("hello مرحباَ world", ArabicTextDecorations.appendDiacritic("hello مرحبا world", fatha))
        assertEquals(10, ArabicTextDecorations.diacritics.size)
    }
}
