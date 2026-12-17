package com.kazumaproject.markdownhelperkeyboard.keyboard

import com.kazumaproject.core.domain.extensions.hiraganaToHalfWidthKatakana
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import org.junit.Assert.assertEquals
import org.junit.Test

class KatakanaSwitchPolicyTest {

    @Test
    fun cycleFullHalfCyclesThroughFullHalfAndHiragana() {
        val mode = KanaKatakanaSwitchMode.CYCLE_FULL_HALF

        assertEquals("カナ", KeyboardController.katakanaSwitchActionLabel(ComposingKatakanaOverride.NONE, mode))
        val first = KeyboardController.resolveNextKatakanaOverride(ComposingKatakanaOverride.NONE, mode)
        assertEquals(ComposingKatakanaOverride.FULL_WIDTH, first)

        assertEquals("ｶﾅ", KeyboardController.katakanaSwitchActionLabel(first, mode))
        val second = KeyboardController.resolveNextKatakanaOverride(first, mode)
        assertEquals(ComposingKatakanaOverride.HALF_WIDTH, second)

        assertEquals("ひら", KeyboardController.katakanaSwitchActionLabel(second, mode))
        val third = KeyboardController.resolveNextKatakanaOverride(second, mode)
        assertEquals(ComposingKatakanaOverride.NONE, third)
    }

    @Test
    fun fullWidthModeTogglesBetweenFullWidthKatakanaAndHiragana() {
        val mode = KanaKatakanaSwitchMode.FULL_WIDTH

        assertEquals("カナ", KeyboardController.katakanaSwitchActionLabel(ComposingKatakanaOverride.NONE, mode))
        val first = KeyboardController.resolveNextKatakanaOverride(ComposingKatakanaOverride.NONE, mode)
        assertEquals(ComposingKatakanaOverride.FULL_WIDTH, first)

        assertEquals("ひら", KeyboardController.katakanaSwitchActionLabel(first, mode))
        val second = KeyboardController.resolveNextKatakanaOverride(first, mode)
        assertEquals(ComposingKatakanaOverride.NONE, second)
    }

    @Test
    fun halfWidthModeTogglesBetweenHalfWidthKatakanaAndHiragana() {
        val mode = KanaKatakanaSwitchMode.HALF_WIDTH

        assertEquals("ｶﾅ", KeyboardController.katakanaSwitchActionLabel(ComposingKatakanaOverride.NONE, mode))
        val first = KeyboardController.resolveNextKatakanaOverride(ComposingKatakanaOverride.NONE, mode)
        assertEquals(ComposingKatakanaOverride.HALF_WIDTH, first)

        assertEquals("ひら", KeyboardController.katakanaSwitchActionLabel(first, mode))
        val second = KeyboardController.resolveNextKatakanaOverride(first, mode)
        assertEquals(ComposingKatakanaOverride.NONE, second)
    }

    @Test
    fun katakanaConversionsProduceExpectedFullAndHalfWidthStrings() {
        val reading = "すずきがく"
        assertEquals("スズキガク", reading.hiraganaToKatakana())
        assertEquals("ｽｽﾞｷｶﾞｸ", reading.hiraganaToHalfWidthKatakana())
    }
}
