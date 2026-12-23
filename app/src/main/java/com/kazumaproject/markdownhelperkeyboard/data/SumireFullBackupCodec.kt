package com.kazumaproject.markdownhelperkeyboard.data

import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.CandidateOrderScope
import com.kazumaproject.markdownhelperkeyboard.converter.engine.CategoryDictionaryCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardPositionSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickUpMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolHistoryManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LearnedWordBackupItem(
    val reading: String,
    val surface: String,
    val usageCount: Int = 1,
    val lastUsedAt: Long = 0L
)

@Serializable
data class LearnedBigramBackupItem(
    val previousWord: String,
    val nextWord: String,
    val usageCount: Int = 1,
    val lastUsedAt: Long = 0L
)

@Serializable
data class CandidateOrderOverrideBackupItem(
    val input: String,
    val scope: String,
    val candidates: List<String>
)

@Serializable
data class RecentSymbolBackupItem(
    val text: String,
    val category: String = SymbolCategory.SYMBOL.name,
    val lastUsedAt: Long = 0L,
    val useCount: Int = 1
)

@Serializable
data class SumireSettingsBackupSnapshot(
    val themePreset: String = SumireThemePreset.SUMIRE_VIOLET.name,
    val customThemeBgArgb: Int = CustomThemeProfile.DEFAULT_BACKGROUND_ARGB,
    val customThemeKeyArgb: Int = CustomThemeProfile.DEFAULT_KEY_ARGB,
    val customThemeAccentArgb: Int = CustomThemeProfile.DEFAULT_ACCENT_ARGB,
    val defaultMode: String = KeyboardInputMode.TENKEY_FLICK.name,
    val enabledModes: List<String> = InputModeManager.DEFAULT_ENABLED_MODES.map { it.name },
    val tenKeyInputStyle: String = TenKeyInputStyle.STANDARD_FIVE_WAY.name,
    val tenKeyLeftKeyAction: String = TenKeyLeftKeyAction.NUMBER_PAD.name,
    val kanaKatakanaSwitchMode: String = KanaKatakanaSwitchMode.CYCLE_FULL_HALF.name,
    val showToolbarModeChip: Boolean = true,
    val numberPadFullWidthDigits: Boolean = false,
    val kanaFullWidthSpace: Boolean = true,
    val showQwertyNumberRow: Boolean = true,
    val qwertyAbcOffRomajiBehavior: String = QwertyAbcOffRomajiBehavior.HIDE.name,
    val qwertyFlickUpMode: String = QwertyFlickUpMode.DIGIT_AND_SYMBOL.name,
    val englishAutoCapitalize: Boolean = true,
    val englishDoubleSpacePeriod: Boolean = true,
    val keyHeightDp: Float = 52f,
    val tenKeySideColumnWeight: Float = 0.90f,
    val keyboardBottomOffsetDp: Float = KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP,
    val keyboardSideMarginDp: Float = KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP,
    val keyboardHorizontalAlignment: String = KeyboardHorizontalAlignment.CENTER.name,
    val oneHandedMode: String = OneHandedMode.OFF.name,
    val flickSensitivityDp: Float = 30f,
    val touchOffsetXDp: Float = 0f,
    val touchOffsetYDp: Float = 0f,
    val deleteKeyLongFlickExtraDp: Float = 48f,
    val deleteKeyFlickLeft: Boolean = true,
    val deleteKeyFlickUp: Boolean = true,
    val deleteKeyFlickDown: Boolean = true,
    val showKeyPopup: Boolean = true,
    val showFlickCrossGuide: Boolean = true,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = false,
    val liveConversionEnabled: Boolean = false,
    val nextWordPredictionEnabled: Boolean = true,
    val kanaTypoCorrectionEnabled: Boolean = true,
    val ngramScoringEnabled: Boolean = true,
    val englishSpellCorrectionEnabled: Boolean = true,
    val spaceSwipeCursorEnabled: Boolean = true,
    val spaceSwipeStepDp: Float = 14f,
    val showVoiceInputButton: Boolean = true,
    val autoClipboardCaptureEnabled: Boolean = false,
    val showFormulaCandidates: Boolean = true,
    val showCalculationCandidates: Boolean = true,
    val showDateEraCandidates: Boolean = true,
    val showKanaDateTimeCandidates: Boolean = true,
    val showMarkdownToolbar: Boolean = true,
    val candidateBarTwoRows: Boolean = false,
    val enableLearning: Boolean = true,
    val enableEmojiAndKaomoji: Boolean = true,
    val enabledCategoryDictionaries: List<String> = CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS.sorted(),
    val showTemplatePasswordsByDefault: Boolean = false,
    val recentSymbols: List<RecentSymbolBackupItem> = emptyList()
)

@Serializable
data class SumireFullBackupBundle(
    val version: Int = CURRENT_VERSION,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val userDictionary: List<UserDictionaryBackupItem> = emptyList(),
    val userTemplates: List<UserTemplateBackupItem> = emptyList(),
    val learnedWords: List<LearnedWordBackupItem> = emptyList(),
    val learnedBigrams: List<LearnedBigramBackupItem> = emptyList(),
    val candidateOrderOverrides: List<CandidateOrderOverrideBackupItem> = emptyList(),
    val customKeyboards: List<CustomKeyboardBackupItem> = emptyList(),
    val settingsSnapshot: SumireSettingsBackupSnapshot? = null
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

data class FullBackupRestoreReport(
    val userWordsCount: Int,
    val templatesCount: Int,
    val learnedWordsCount: Int,
    val learnedBigramsCount: Int,
    val candidateOrderCount: Int,
    val customKeyboardsCount: Int,
    val settingsRestored: Boolean
)

/**
 * Pure Kotlin serializer/deserializer for full Sumire app backup snapshots.
 */
object SumireFullBackupCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(bundle: SumireFullBackupBundle): String = json.encodeToString(bundle)

    fun decode(raw: String): SumireFullBackupBundle {
        val cleaned = if (raw.startsWith("\uFEFF")) raw.substring(1) else raw
        val parsed = json.decodeFromString<SumireFullBackupBundle>(cleaned)
        require(parsed.version in 1..SumireFullBackupBundle.CURRENT_VERSION) {
            "Unsupported backup version: ${parsed.version}"
        }
        return parsed
    }

    fun settingsToSnapshot(settings: SumireSettings): SumireSettingsBackupSnapshot {
        val profile = settings.customThemeProfile.normalized()
        return SumireSettingsBackupSnapshot(
            themePreset = settings.themePreset.name,
            customThemeBgArgb = profile.backgroundArgb,
            customThemeKeyArgb = profile.keyArgb,
            customThemeAccentArgb = profile.accentArgb,
            defaultMode = settings.defaultMode.name,
            enabledModes = settings.enabledModes.map { it.name },
            tenKeyInputStyle = settings.tenKeyInputStyle.name,
            tenKeyLeftKeyAction = settings.tenKeyLeftKeyAction.name,
            kanaKatakanaSwitchMode = settings.kanaKatakanaSwitchMode.name,
            showToolbarModeChip = settings.showToolbarModeChip,
            numberPadFullWidthDigits = settings.numberPadFullWidthDigits,
            kanaFullWidthSpace = settings.kanaFullWidthSpace,
            showQwertyNumberRow = settings.showQwertyNumberRow,
            qwertyAbcOffRomajiBehavior = settings.qwertyAbcOffRomajiBehavior.name,
            qwertyFlickUpMode = settings.qwertyFlickUpMode.name,
            englishAutoCapitalize = settings.englishAutoCapitalize,
            englishDoubleSpacePeriod = settings.englishDoubleSpacePeriod,
            keyHeightDp = settings.keyHeightDp,
            tenKeySideColumnWeight = settings.tenKeySideColumnWeight,
            keyboardBottomOffsetDp = settings.keyboardBottomOffsetDp,
            keyboardSideMarginDp = settings.keyboardSideMarginDp,
            keyboardHorizontalAlignment = settings.keyboardHorizontalAlignment.name,
            oneHandedMode = settings.oneHandedMode.name,
            flickSensitivityDp = settings.flickSensitivityDp,
            touchOffsetXDp = settings.touchOffsetXDp,
            touchOffsetYDp = settings.touchOffsetYDp,
            deleteKeyLongFlickExtraDp = settings.deleteKeyLongFlickExtraDp,
            deleteKeyFlickLeft = settings.deleteKeyFlickLeft,
            deleteKeyFlickUp = settings.deleteKeyFlickUp,
            deleteKeyFlickDown = settings.deleteKeyFlickDown,
            showKeyPopup = settings.showKeyPopup,
            showFlickCrossGuide = settings.showFlickCrossGuide,
            hapticFeedback = settings.hapticFeedback,
            soundFeedback = settings.soundFeedback,
            liveConversionEnabled = settings.liveConversionEnabled,
            nextWordPredictionEnabled = settings.nextWordPredictionEnabled,
            kanaTypoCorrectionEnabled = settings.kanaTypoCorrectionEnabled,
            ngramScoringEnabled = settings.ngramScoringEnabled,
            englishSpellCorrectionEnabled = settings.englishSpellCorrectionEnabled,
            spaceSwipeCursorEnabled = settings.spaceSwipeCursorEnabled,
            spaceSwipeStepDp = settings.spaceSwipeStepDp,
            showVoiceInputButton = settings.showVoiceInputButton,
            autoClipboardCaptureEnabled = settings.autoClipboardCaptureEnabled,
            showFormulaCandidates = settings.showFormulaCandidates,
            showCalculationCandidates = settings.showCalculationCandidates,
            showDateEraCandidates = settings.showDateEraCandidates,
            showKanaDateTimeCandidates = settings.showKanaDateTimeCandidates,
            showMarkdownToolbar = settings.showMarkdownToolbar,
            candidateBarTwoRows = settings.candidateBarTwoRows,
            enableLearning = settings.enableLearning,
            enableEmojiAndKaomoji = settings.enableEmojiAndKaomoji,
            enabledCategoryDictionaries = CategoryDictionaryCatalog
                .normalizeIds(settings.enabledCategoryDictionaries)
                .sorted(),
            showTemplatePasswordsByDefault = settings.showTemplatePasswordsByDefault,
            recentSymbols = settings.recentSymbols.map {
                RecentSymbolBackupItem(
                    text = it.text,
                    category = it.category.name,
                    lastUsedAt = it.lastUsedAt,
                    useCount = it.useCount
                )
            }
        )
    }

    fun snapshotToSettings(snapshot: SumireSettingsBackupSnapshot): SumireSettings {
        val enabledModes = InputModeManager.decodeEnabledModes(snapshot.enabledModes.toSet())
        val rawDefault = KeyboardInputMode.entries.firstOrNull { it.name == snapshot.defaultMode }
            ?: KeyboardInputMode.TENKEY_FLICK
        val safeDefault = InputModeManager.resolveValidMode(rawDefault, enabledModes)
        val profile = CustomThemeProfile(
            backgroundArgb = snapshot.customThemeBgArgb,
            keyArgb = snapshot.customThemeKeyArgb,
            accentArgb = snapshot.customThemeAccentArgb
        ).normalized()

        return SumireSettings(
            themePreset = SumireThemePreset.entries.firstOrNull { it.name == snapshot.themePreset }
                ?: SumireThemePreset.SUMIRE_VIOLET,
            customThemeProfile = profile,
            defaultMode = safeDefault,
            enabledModes = enabledModes,
            tenKeyInputStyle = TenKeyInputStyle.entries.firstOrNull { it.name == snapshot.tenKeyInputStyle }
                ?: TenKeyInputStyle.STANDARD_FIVE_WAY,
            tenKeyLeftKeyAction = TenKeyLeftKeyAction.entries.firstOrNull { it.name == snapshot.tenKeyLeftKeyAction }
                ?: TenKeyLeftKeyAction.NUMBER_PAD,
            kanaKatakanaSwitchMode = KanaKatakanaSwitchMode.entries.firstOrNull { it.name == snapshot.kanaKatakanaSwitchMode }
                ?: KanaKatakanaSwitchMode.CYCLE_FULL_HALF,
            showToolbarModeChip = snapshot.showToolbarModeChip,
            numberPadFullWidthDigits = snapshot.numberPadFullWidthDigits,
            kanaFullWidthSpace = snapshot.kanaFullWidthSpace,
            showQwertyNumberRow = snapshot.showQwertyNumberRow,
            qwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.entries.firstOrNull {
                it.name == snapshot.qwertyAbcOffRomajiBehavior
            } ?: QwertyAbcOffRomajiBehavior.HIDE,
            qwertyFlickUpMode = QwertyFlickUpMode.entries.firstOrNull {
                it.name == snapshot.qwertyFlickUpMode
            } ?: QwertyFlickUpMode.DIGIT_AND_SYMBOL,
            englishAutoCapitalize = snapshot.englishAutoCapitalize,
            englishDoubleSpacePeriod = snapshot.englishDoubleSpacePeriod,
            keyHeightDp = snapshot.keyHeightDp.coerceIn(40f, 68f),
            tenKeySideColumnWeight = snapshot.tenKeySideColumnWeight.coerceIn(0.65f, 1.30f),
            keyboardBottomOffsetDp = KeyboardPositionSpec.clampBottomOffsetDp(snapshot.keyboardBottomOffsetDp),
            keyboardSideMarginDp = KeyboardPositionSpec.clampSideMarginDp(snapshot.keyboardSideMarginDp),
            keyboardHorizontalAlignment = KeyboardHorizontalAlignment.entries.firstOrNull {
                it.name == snapshot.keyboardHorizontalAlignment
            } ?: KeyboardHorizontalAlignment.CENTER,
            oneHandedMode = OneHandedMode.entries.firstOrNull {
                it.name == snapshot.oneHandedMode
            } ?: OneHandedMode.OFF,
            flickSensitivityDp = snapshot.flickSensitivityDp.coerceIn(18f, 52f),
            touchOffsetXDp = TouchOffsetResolver.clampOffsetDp(snapshot.touchOffsetXDp),
            touchOffsetYDp = TouchOffsetResolver.clampOffsetDp(snapshot.touchOffsetYDp),
            deleteKeyLongFlickExtraDp = snapshot.deleteKeyLongFlickExtraDp.coerceIn(24f, 96f),
            deleteKeyFlickLeft = snapshot.deleteKeyFlickLeft,
            deleteKeyFlickUp = snapshot.deleteKeyFlickUp,
            deleteKeyFlickDown = snapshot.deleteKeyFlickDown,
            showKeyPopup = snapshot.showKeyPopup,
            showFlickCrossGuide = snapshot.showFlickCrossGuide,
            hapticFeedback = snapshot.hapticFeedback,
            soundFeedback = snapshot.soundFeedback,
            liveConversionEnabled = snapshot.liveConversionEnabled,
            nextWordPredictionEnabled = snapshot.nextWordPredictionEnabled,
            kanaTypoCorrectionEnabled = snapshot.kanaTypoCorrectionEnabled,
            ngramScoringEnabled = snapshot.ngramScoringEnabled,
            englishSpellCorrectionEnabled = snapshot.englishSpellCorrectionEnabled,
            spaceSwipeCursorEnabled = snapshot.spaceSwipeCursorEnabled,
            spaceSwipeStepDp = snapshot.spaceSwipeStepDp.coerceIn(8f, 32f),
            showVoiceInputButton = snapshot.showVoiceInputButton,
            autoClipboardCaptureEnabled = snapshot.autoClipboardCaptureEnabled,
            showFormulaCandidates = snapshot.showFormulaCandidates,
            showCalculationCandidates = snapshot.showCalculationCandidates,
            showDateEraCandidates = snapshot.showDateEraCandidates,
            showKanaDateTimeCandidates = snapshot.showKanaDateTimeCandidates,
            showMarkdownToolbar = snapshot.showMarkdownToolbar,
            candidateBarTwoRows = snapshot.candidateBarTwoRows,
            enableLearning = snapshot.enableLearning,
            enableEmojiAndKaomoji = snapshot.enableEmojiAndKaomoji,
            enabledCategoryDictionaries = CategoryDictionaryCatalog.normalizeIds(
                snapshot.enabledCategoryDictionaries.toSet()
            ),
            showTemplatePasswordsByDefault = snapshot.showTemplatePasswordsByDefault,
            recentSymbols = snapshot.recentSymbols
                .filter { it.text.isNotEmpty() }
                .take(RecentSymbolHistoryManager.DEFAULT_MAX_ITEMS)
                .map { item ->
                    val cat = SymbolCategory.entries.firstOrNull { it.name == item.category }
                        ?: SymbolCategory.SYMBOL
                    RecentSymbolEntry(
                        text = item.text,
                        category = cat,
                        lastUsedAt = item.lastUsedAt,
                        useCount = item.useCount.coerceAtLeast(1)
                    )
                }
        )
    }

    fun normalizeScope(scopeName: String): CandidateOrderScope =
        CandidateOrderScope.fromDatabase(scopeName)
}
