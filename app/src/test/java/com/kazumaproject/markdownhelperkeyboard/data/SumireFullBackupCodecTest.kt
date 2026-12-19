package com.kazumaproject.markdownhelperkeyboard.data

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SumireFullBackupCodecTest {

    @Test
    fun roundTripsFullBackupBundleAndSettingsSnapshot() {
        val originalSettings = SumireSettings(
            themePreset = SumireThemePreset.CUSTOM,
            customThemeProfile = CustomThemeProfile(
                backgroundArgb = 0xFF1A1B26.toInt(),
                keyArgb = 0xFF24283B.toInt(),
                accentArgb = 0xFF7AA2F7.toInt()
            ),
            defaultMode = KeyboardInputMode.QWERTY_ROMAJI,
            enabledModes = setOf(KeyboardInputMode.TENKEY_FLICK, KeyboardInputMode.QWERTY_ROMAJI),
            kanaKatakanaSwitchMode = KanaKatakanaSwitchMode.HALF_WIDTH,
            kanaFullWidthSpace = true,
            ngramScoringEnabled = false,
            englishSpellCorrectionEnabled = true,
            spaceSwipeCursorEnabled = true,
            spaceSwipeStepDp = 18f,
            showVoiceInputButton = false,
            autoClipboardCaptureEnabled = true,
            tenKeySideColumnWeight = 1.05f,
            keyboardBottomOffsetDp = 12f,
            keyboardHorizontalAlignment = KeyboardHorizontalAlignment.RIGHT,
            oneHandedMode = OneHandedMode.RIGHT,
            showTemplatePasswordsByDefault = true,
            recentSymbols = listOf(RecentSymbolEntry(text = "☆", category = SymbolCategory.SYMBOL, useCount = 2))
        )

        val bundle = SumireFullBackupBundle(
            version = SumireFullBackupBundle.CURRENT_VERSION,
            exportedAtEpochMs = 1_700_000_000_000L,
            userDictionary = listOf(UserDictionaryBackupItem("すみれ", "Sumire", "名詞")),
            userTemplates = listOf(UserTemplateBackupItem("めーる", "test@example.com", "連絡先", 1_700_000_000_123L)),
            learnedWords = listOf(LearnedWordBackupItem("きょう", "今日", 5, 1_700_000_000_000L)),
            learnedBigrams = listOf(LearnedBigramBackupItem("今日", "は", 3, 1_700_000_000_000L)),
            candidateOrderOverrides = listOf(
                CandidateOrderOverrideBackupItem("こうせい", "EXACT_INPUT", listOf("構成", "校正"))
            ),
            customKeyboards = listOf(
                CustomKeyboardBackupItem(
                    name = "Test Board",
                    columns = 3,
                    rows = 2,
                    keys = listOf(CustomKeySpec(0, "あ", "あ", "い", "う", "え", "お"))
                )
            ),
            settingsSnapshot = SumireFullBackupCodec.settingsToSnapshot(originalSettings)
        )

        val encoded = SumireFullBackupCodec.encode(bundle)
        val decoded = SumireFullBackupCodec.decode(encoded)

        assertEquals(bundle.version, decoded.version)
        assertEquals(bundle.userDictionary, decoded.userDictionary)
        assertEquals(bundle.userTemplates, decoded.userTemplates)
        assertEquals(bundle.learnedWords, decoded.learnedWords)
        assertEquals(bundle.learnedBigrams, decoded.learnedBigrams)
        assertEquals(bundle.candidateOrderOverrides, decoded.candidateOrderOverrides)
        assertEquals(bundle.customKeyboards, decoded.customKeyboards)

        val restoredSnapshot = decoded.settingsSnapshot
        assertNotNull(restoredSnapshot)
        val restoredSettings = SumireFullBackupCodec.snapshotToSettings(restoredSnapshot!!)
        assertEquals(originalSettings.themePreset, restoredSettings.themePreset)
        assertEquals(originalSettings.customThemeProfile, restoredSettings.customThemeProfile)
        assertEquals(originalSettings.defaultMode, restoredSettings.defaultMode)
        assertEquals(originalSettings.enabledModes, restoredSettings.enabledModes)
        assertEquals(originalSettings.kanaKatakanaSwitchMode, restoredSettings.kanaKatakanaSwitchMode)
        assertEquals(originalSettings.ngramScoringEnabled, restoredSettings.ngramScoringEnabled)
        assertEquals(originalSettings.spaceSwipeStepDp, restoredSettings.spaceSwipeStepDp, 0.01f)
        assertEquals(originalSettings.showVoiceInputButton, restoredSettings.showVoiceInputButton)
        assertEquals(originalSettings.oneHandedMode, restoredSettings.oneHandedMode)
        assertEquals(originalSettings.showTemplatePasswordsByDefault, restoredSettings.showTemplatePasswordsByDefault)
        assertEquals(originalSettings.tenKeySideColumnWeight, restoredSettings.tenKeySideColumnWeight, 0.001f)
        assertEquals(originalSettings.recentSymbols, restoredSettings.recentSymbols)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedFutureBackupVersion() {
        val futureJson = """{"version": 999}"""
        SumireFullBackupCodec.decode(futureJson)
    }
}
