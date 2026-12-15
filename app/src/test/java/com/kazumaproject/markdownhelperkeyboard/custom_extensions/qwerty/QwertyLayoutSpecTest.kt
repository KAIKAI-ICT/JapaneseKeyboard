package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QwertyLayoutSpecTest {

    @Test
    fun numberRowContainsDigitsOneThroughZero() {
        assertEquals(listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0'), QwertyLayoutSpec.NUMBER_ROW)
    }

    @Test
    fun symbolPagesContainAllPrintableAsciiSymbolsIncludingCommaAndPeriod() {
        val allOnGrid = (
            QwertyLayoutSpec.symbolRowsFor(QwertySubMode.SYMBOLS_PAGE_1) +
                QwertyLayoutSpec.symbolRowsFor(QwertySubMode.SYMBOLS_PAGE_2)
            ).flatten().toSet()

        val printableAsciiSymbols = (33..47) + (58..64) + (91..96) + (123..126)
        for (code in printableAsciiSymbols) {
            val ch = code.toChar().toString()
            assertTrue("Missing printable ASCII symbol: $ch", ch in allOnGrid)
        }
        assertEquals(9, QwertyLayoutSpec.SYMBOL_PAGE_1_ROW_3.size)
        assertEquals(9, QwertyLayoutSpec.SYMBOL_PAGE_2_ROW_3.size)
    }

    @Test
    fun symbolSubModeAndPageTransitionsWorkCleanly() {
        assertEquals(QwertySubMode.SYMBOLS_PAGE_1, QwertyLayoutSpec.toggleSymbolSubMode(QwertySubMode.LETTERS))
        assertEquals(QwertySubMode.LETTERS, QwertyLayoutSpec.toggleSymbolSubMode(QwertySubMode.SYMBOLS_PAGE_1))
        assertEquals(QwertySubMode.LETTERS, QwertyLayoutSpec.toggleSymbolSubMode(QwertySubMode.SYMBOLS_PAGE_2))

        assertEquals(QwertySubMode.SYMBOLS_PAGE_2, QwertyLayoutSpec.toggleSymbolPage(QwertySubMode.SYMBOLS_PAGE_1))
        assertEquals(QwertySubMode.SYMBOLS_PAGE_1, QwertyLayoutSpec.toggleSymbolPage(QwertySubMode.SYMBOLS_PAGE_2))
        assertEquals("1/2", QwertyLayoutSpec.symbolPageBadge(QwertySubMode.SYMBOLS_PAGE_1))
        assertEquals("2/2", QwertyLayoutSpec.symbolPageBadge(QwertySubMode.SYMBOLS_PAGE_2))
    }

    @Test
    fun punctuationResolvesToAsciiInSymbolModeEvenDuringRomajiMode() {
        assertEquals(
            "、",
            QwertyLayoutSpec.resolvePunctuationOutput(KeyboardInputMode.QWERTY_ROMAJI, QwertySubMode.LETTERS, ",")
        )
        assertEquals(
            "。",
            QwertyLayoutSpec.resolvePunctuationOutput(KeyboardInputMode.QWERTY_ROMAJI, QwertySubMode.LETTERS, ".")
        )
        assertEquals(
            ",",
            QwertyLayoutSpec.resolvePunctuationOutput(KeyboardInputMode.QWERTY_ROMAJI, QwertySubMode.SYMBOLS_PAGE_1, ",")
        )
        assertEquals(
            ".",
            QwertyLayoutSpec.resolvePunctuationOutput(KeyboardInputMode.QWERTY_ROMAJI, QwertySubMode.SYMBOLS_PAGE_1, ".")
        )
        assertEquals("ABC", QwertyLayoutSpec.returnToLettersLabel(KeyboardInputMode.QWERTY_ENGLISH))
        assertEquals("あいう", QwertyLayoutSpec.returnToLettersLabel(KeyboardInputMode.QWERTY_ROMAJI))
    }

    @Test
    fun romajiEnglishToggleTargetsPartnerModeOnlyWhenEnabled() {
        val allEnabled = KeyboardInputMode.entries.toSet()
        assertEquals(
            KeyboardInputMode.QWERTY_ENGLISH,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(KeyboardInputMode.QWERTY_ROMAJI, allEnabled)
        )
        assertEquals(
            KeyboardInputMode.QWERTY_ROMAJI,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(KeyboardInputMode.QWERTY_ENGLISH, allEnabled)
        )
        assertEquals("ABC", QwertyLayoutSpec.romajiEnglishToggleLabel(KeyboardInputMode.QWERTY_ROMAJI))
        assertEquals("ローマ", QwertyLayoutSpec.romajiEnglishToggleLabel(KeyboardInputMode.QWERTY_ENGLISH))

        assertNull(
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ROMAJI,
                setOf(KeyboardInputMode.QWERTY_ROMAJI, KeyboardInputMode.TENKEY_FLICK)
            )
        )
        assertNull(
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                setOf(KeyboardInputMode.QWERTY_ENGLISH, KeyboardInputMode.TENKEY_FLICK)
            )
        )
        assertNull(
            QwertyLayoutSpec.toggleRomajiEnglishTarget(KeyboardInputMode.TENKEY_FLICK, allEnabled)
        )
    }

    @Test
    fun bottomUtilityRowMatchesExpectedLeftToRightOrderAndRespectsEnabledModes() {
        val allEnabled = KeyboardInputMode.entries.toSet()
        assertEquals(
            listOf(
                QwertyBottomKeyKind.LAYOUT_SWITCH,
                QwertyBottomKeyKind.ROMAJI_ABC_TOGGLE,
                QwertyBottomKeyKind.SPACE,
                QwertyBottomKeyKind.CONVERT,
                QwertyBottomKeyKind.SYMBOL_TOGGLE,
                QwertyBottomKeyKind.CURSOR_LEFT,
                QwertyBottomKeyKind.CURSOR_RIGHT,
                QwertyBottomKeyKind.ENTER
            ),
            QwertyLayoutSpec.bottomUtilityRowKeys(KeyboardInputMode.QWERTY_ROMAJI, allEnabled)
        )

        assertEquals(
            listOf(
                QwertyBottomKeyKind.LAYOUT_SWITCH,
                QwertyBottomKeyKind.SPACE,
                QwertyBottomKeyKind.CONVERT,
                QwertyBottomKeyKind.SYMBOL_TOGGLE,
                QwertyBottomKeyKind.CURSOR_LEFT,
                QwertyBottomKeyKind.CURSOR_RIGHT,
                QwertyBottomKeyKind.ENTER
            ),
            QwertyLayoutSpec.bottomUtilityRowKeys(
                KeyboardInputMode.QWERTY_ROMAJI,
                setOf(KeyboardInputMode.QWERTY_ROMAJI, KeyboardInputMode.TENKEY_FLICK)
            )
        )
    }

    @Test
    fun abcCanSwitchEvenWhenRomajiDisabledAccordingToConfiguredBehavior() {
        val kanaAndEnglish = setOf(KeyboardInputMode.TENKEY_FLICK, KeyboardInputMode.QWERTY_ENGLISH)
        val gojuonAndEnglish = setOf(KeyboardInputMode.GOJUON, KeyboardInputMode.QWERTY_ENGLISH)
        val onlyEnglish = setOf(KeyboardInputMode.QWERTY_ENGLISH)

        // HIDE: button omitted
        assertNull(
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.HIDE
            )
        )
        assertEquals(
            7,
            QwertyLayoutSpec.bottomUtilityRowKeys(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.HIDE
            ).size
        )

        // ALLOW_ROMAJI: ABC shows ローマ -> enters QWERTY_ROMAJI, and from QWERTY_ROMAJI shows ABC -> returns to QWERTY_ENGLISH
        assertEquals(
            KeyboardInputMode.QWERTY_ROMAJI,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
            )
        )
        assertEquals(
            "ローマ",
            QwertyLayoutSpec.romajiEnglishToggleLabel(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
            )
        )
        assertEquals(
            8,
            QwertyLayoutSpec.bottomUtilityRowKeys(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
            ).size
        )
        assertEquals(
            KeyboardInputMode.QWERTY_ENGLISH,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ROMAJI,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
            )
        )
        assertEquals(
            "ABC",
            QwertyLayoutSpec.romajiEnglishToggleLabel(
                KeyboardInputMode.QWERTY_ROMAJI,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
            )
        )

        // SWITCH_TO_KANA: jumps to TENKEY_FLICK if enabled, else next enabled non-English mode, else null if only ABC enabled
        assertEquals(
            KeyboardInputMode.TENKEY_FLICK,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA
            )
        )
        assertEquals(
            "かな",
            QwertyLayoutSpec.romajiEnglishToggleLabel(
                KeyboardInputMode.QWERTY_ENGLISH,
                kanaAndEnglish,
                QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA
            )
        )
        assertEquals(
            KeyboardInputMode.GOJUON,
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                gojuonAndEnglish,
                QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA
            )
        )
        assertEquals(
            "50音",
            QwertyLayoutSpec.romajiEnglishToggleLabel(
                KeyboardInputMode.QWERTY_ENGLISH,
                gojuonAndEnglish,
                QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA
            )
        )
        assertNull(
            QwertyLayoutSpec.toggleRomajiEnglishTarget(
                KeyboardInputMode.QWERTY_ENGLISH,
                onlyEnglish,
                QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA
            )
        )
    }
}
