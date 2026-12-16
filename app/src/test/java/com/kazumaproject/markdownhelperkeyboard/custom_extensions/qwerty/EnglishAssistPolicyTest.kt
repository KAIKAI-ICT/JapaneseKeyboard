package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishAssistPolicyTest {

    @Test
    fun autoCapitalizesAtStartNewlineAndSentenceEnd() {
        assertTrue(EnglishAssistPolicy.shouldAutoCapitalize("", "", true, true))
        assertTrue(EnglishAssistPolicy.shouldAutoCapitalize("Hello.\n", "", true, true))
        assertTrue(EnglishAssistPolicy.shouldAutoCapitalize("Hello. ", "", true, true))
        assertTrue(EnglishAssistPolicy.shouldAutoCapitalize("Wow! ", "", true, true))
        assertFalse(EnglishAssistPolicy.shouldAutoCapitalize("Hello ", "", true, true))
        assertFalse(EnglishAssistPolicy.shouldAutoCapitalize("Hello. ", "a", true, true))
        assertFalse(EnglishAssistPolicy.shouldAutoCapitalize("", "", false, true))
    }

    @Test
    fun convertsDoubleSpaceToPeriodWithinTimeWindow() {
        assertTrue(
            EnglishAssistPolicy.shouldConvertDoubleSpaceToPeriod(
                textBeforeCursor = "hello ",
                isEnglishMode = true,
                isComposingEmpty = true,
                doubleSpaceEnabled = true,
                nowMs = 1300L,
                lastSpaceTapMs = 1000L
            )
        )
        assertFalse(
            EnglishAssistPolicy.shouldConvertDoubleSpaceToPeriod(
                textBeforeCursor = "hello ",
                isEnglishMode = true,
                isComposingEmpty = true,
                doubleSpaceEnabled = true,
                nowMs = 2000L,
                lastSpaceTapMs = 1000L
            )
        )
        assertFalse(
            EnglishAssistPolicy.shouldConvertDoubleSpaceToPeriod(
                textBeforeCursor = "hello  ",
                isEnglishMode = true,
                isComposingEmpty = true,
                doubleSpaceEnabled = true,
                nowMs = 1200L,
                lastSpaceTapMs = 1000L
            )
        )
    }
}
