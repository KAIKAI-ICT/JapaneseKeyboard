package com.kazumaproject.markdownhelperkeyboard.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kazumaproject.markdownhelperkeyboard.converter.engine.CategoryDictionaryCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardPositionSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickUpMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolHistoryManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeColorSlot
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemePaletteBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sumireDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sumire_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

enum class SumireThemePreset(val displayName: String, val japaneseName: String) {
    SUMIRE_VIOLET("Sumire Violet", "すみれ"),
    MIDNIGHT_OBSIDIAN("Midnight Obsidian", "黒曜"),
    CLASSIC_LIGHT("Classic Paper", "白紙"),
    SAKURA_BLOSSOM("Sakura Pastel", "桜"),
    HIGH_CONTRAST("High Contrast", "高コントラスト"),
    CUSTOM("User Profile (3 Colors)", "カスタム")
}

enum class KeyboardInputMode(val label: String, val shortLabel: String) {
    TENKEY_FLICK("TenKey Flick", "かな"),
    QWERTY_ROMAJI("QWERTY Romaji", "ローマ"),
    QWERTY_ENGLISH("QWERTY English", "ABC"),
    GOJUON("50音 Grid", "50音"),
    CUSTOM("Custom Layout", "カスタム")
}

enum class TenKeyInputStyle(val label: String) {
    STANDARD_FIVE_WAY("フリックのみ"),
    TOGGLE_AND_FLICK("フリック＋トグル"),
    PETAL_RADIAL("花びら入力")
}

enum class TenKeyLeftKeyAction(val label: String) {
    NUMBER_PAD("数字キーボード (123)"),
    CYCLE_MODE("モード循環 (かな)")
}

enum class KanaKatakanaSwitchMode(val label: String, val initialBadge: String) {
    CYCLE_FULL_HALF("全角 → 半角 → ひら", "カナ"),
    FULL_WIDTH("全角カタカナ", "カナ"),
    HALF_WIDTH("半角カタカナ", "ｶﾅ")
}

data class SumireSettings(
    val themePreset: SumireThemePreset = SumireThemePreset.SUMIRE_VIOLET,
    val customThemeProfile: CustomThemeProfile = CustomThemeProfile.DEFAULT,
    val defaultMode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    val enabledModes: Set<KeyboardInputMode> = InputModeManager.DEFAULT_ENABLED_MODES,
    val tenKeyInputStyle: TenKeyInputStyle = TenKeyInputStyle.STANDARD_FIVE_WAY,
    val tenKeyLeftKeyAction: TenKeyLeftKeyAction = TenKeyLeftKeyAction.NUMBER_PAD,
    val kanaKatakanaSwitchMode: KanaKatakanaSwitchMode = KanaKatakanaSwitchMode.CYCLE_FULL_HALF,
    val showToolbarModeChip: Boolean = true,
    val numberPadFullWidthDigits: Boolean = false,
    val kanaFullWidthSpace: Boolean = true,
    val showQwertyNumberRow: Boolean = true,
    val qwertyAbcOffRomajiBehavior: QwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.HIDE,
    val qwertyFlickUpMode: QwertyFlickUpMode = QwertyFlickUpMode.DIGIT_AND_SYMBOL,
    val englishAutoCapitalize: Boolean = true,
    val englishDoubleSpacePeriod: Boolean = true,
    val keyHeightDp: Float = 52f,
    val tenKeySideColumnWeight: Float = 0.90f,
    val keyboardBottomOffsetDp: Float = KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP,
    val keyboardSideMarginDp: Float = KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP,
    val keyboardHorizontalAlignment: KeyboardHorizontalAlignment = KeyboardHorizontalAlignment.CENTER,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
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
    val enabledCategoryDictionaries: Set<String> = CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS,
    val showTemplatePasswordsByDefault: Boolean = false,
    val recentSymbols: List<RecentSymbolEntry> = emptyList()
)

class SumirePreferences(private val context: Context) {
    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_THEME_BG_COLOR = intPreferencesKey("custom_theme_bg_color_preference")
        val CUSTOM_THEME_KEY_COLOR = intPreferencesKey("custom_theme_key_color_preference")
        val CUSTOM_THEME_ACCENT_COLOR = intPreferencesKey("custom_theme_accent_color_preference")
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val ENABLED_MODES = stringSetPreferencesKey("enabled_modes_preference")
        val TENKEY_INPUT_STYLE = stringPreferencesKey("tenkey_input_style_preference")
        val TENKEY_LEFT_KEY_ACTION = stringPreferencesKey("tenkey_left_key_action_preference")
        val KANA_KATAKANA_SWITCH_MODE = stringPreferencesKey("kana_katakana_switch_mode_preference")
        val SHOW_TOOLBAR_MODE_CHIP = booleanPreferencesKey("show_toolbar_mode_chip_preference")
        val NUMBER_PAD_FULL_WIDTH_DIGITS = booleanPreferencesKey("number_pad_full_width_digits_preference")
        val KANA_FULL_WIDTH_SPACE = booleanPreferencesKey("kana_full_width_space_preference")
        val SHOW_QWERTY_NUMBER_ROW = booleanPreferencesKey("show_qwerty_number_row_preference")
        val QWERTY_ABC_OFF_ROMAJI_BEHAVIOR = stringPreferencesKey("qwerty_abc_off_romaji_behavior_preference")
        val QWERTY_FLICK_UP_MODE = stringPreferencesKey("qwerty_flick_up_mode_preference")
        val ENGLISH_AUTO_CAPITALIZE = booleanPreferencesKey("english_auto_capitalize_preference")
        val ENGLISH_DOUBLE_SPACE_PERIOD = booleanPreferencesKey("english_double_space_period_preference")
        val KEY_HEIGHT_DP = floatPreferencesKey("key_height_dp")
        val TENKEY_SIDE_COLUMN_WEIGHT = floatPreferencesKey("tenkey_side_column_weight_preference")
        val KEYBOARD_BOTTOM_OFFSET_DP = floatPreferencesKey("keyboard_bottom_offset_dp_preference")
        val KEYBOARD_SIDE_MARGIN_DP = floatPreferencesKey("keyboard_side_margin_dp_preference")
        val KEYBOARD_HORIZONTAL_ALIGNMENT = stringPreferencesKey("keyboard_horizontal_alignment_preference")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode_preference")
        val FLICK_SENSITIVITY_DP = floatPreferencesKey("flick_sensitivity_dp")
        val TOUCH_OFFSET_X_DP = floatPreferencesKey("touch_offset_x_dp_preference")
        val TOUCH_OFFSET_Y_DP = floatPreferencesKey("touch_offset_y_dp_preference")
        val DELETE_KEY_LONG_FLICK_EXTRA_DP = floatPreferencesKey("delete_key_long_flick_extra_dp_preference")
        val DELETE_KEY_FLICK_LEFT = booleanPreferencesKey("delete_key_flick_left_preference")
        val DELETE_KEY_FLICK_UP = booleanPreferencesKey("delete_key_flick_up_preference")
        val DELETE_KEY_FLICK_DOWN = booleanPreferencesKey("delete_key_flick_down_preference")
        val SHOW_KEY_POPUP = booleanPreferencesKey("show_key_popup")
        val SHOW_FLICK_CROSS_GUIDE = booleanPreferencesKey("show_flick_cross_guide_preference")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback_preference")
        val LIVE_CONVERSION_ENABLED = booleanPreferencesKey("live_conversion_enabled_preference")
        val NEXT_WORD_PREDICTION_ENABLED = booleanPreferencesKey("next_word_prediction_enabled_preference")
        val KANA_TYPO_CORRECTION_ENABLED = booleanPreferencesKey("kana_typo_correction_enabled_preference")
        val NGRAM_SCORING_ENABLED = booleanPreferencesKey("ngram_scoring_enabled_preference")
        val ENGLISH_SPELL_CORRECTION_ENABLED = booleanPreferencesKey("english_spell_correction_enabled_preference")
        val SPACE_SWIPE_CURSOR_ENABLED = booleanPreferencesKey("space_swipe_cursor_enabled_preference")
        val SPACE_SWIPE_STEP_DP = floatPreferencesKey("space_swipe_step_dp_preference")
        val SHOW_VOICE_INPUT_BUTTON = booleanPreferencesKey("show_voice_input_button_preference")
        val AUTO_CLIPBOARD_CAPTURE_ENABLED = booleanPreferencesKey("auto_clipboard_capture_enabled_preference")
        val SHOW_FORMULA_CANDIDATES = booleanPreferencesKey("show_formula_candidates")
        val SHOW_CALCULATION_CANDIDATES = booleanPreferencesKey("show_calculation_candidates")
        val SHOW_DATE_ERA_CANDIDATES = booleanPreferencesKey("show_date_era_candidates")
        val SHOW_KANA_DATETIME_CANDIDATES = booleanPreferencesKey("kana_datetime_candidate_enable_preference")
        val SHOW_MARKDOWN_TOOLBAR = booleanPreferencesKey("show_markdown_toolbar")
        val CANDIDATE_BAR_TWO_ROWS = booleanPreferencesKey("candidate_bar_two_rows_preference")
        val ENABLE_LEARNING = booleanPreferencesKey("enable_learning")
        val ENABLE_EMOJI_KAOMOJI = booleanPreferencesKey("enable_emoji_kaomoji")
        val ENABLED_CATEGORY_DICTIONARIES = stringSetPreferencesKey("enabled_category_dictionaries_preference")
        val SHOW_TEMPLATE_PASSWORDS_BY_DEFAULT = booleanPreferencesKey("show_template_passwords_by_default_preference")
        val RECENT_SYMBOLS_JSON = stringPreferencesKey("recent_symbols_json_preference")
    }

    val settingsFlow: Flow<SumireSettings> = context.sumireDataStore.data.map { prefs ->
        val enabled = InputModeManager.decodeEnabledModes(prefs[Keys.ENABLED_MODES])
        val rawDefault = prefs[Keys.DEFAULT_MODE]?.let { name ->
            KeyboardInputMode.entries.firstOrNull { it.name == name }
        } ?: KeyboardInputMode.TENKEY_FLICK
        val safeDefault = InputModeManager.resolveValidMode(rawDefault, enabled)
        val customThemeProfile = CustomThemeProfile(
            backgroundArgb = prefs[Keys.CUSTOM_THEME_BG_COLOR] ?: CustomThemeProfile.DEFAULT_BACKGROUND_ARGB,
            keyArgb = prefs[Keys.CUSTOM_THEME_KEY_COLOR] ?: CustomThemeProfile.DEFAULT_KEY_ARGB,
            accentArgb = prefs[Keys.CUSTOM_THEME_ACCENT_COLOR] ?: CustomThemeProfile.DEFAULT_ACCENT_ARGB
        ).normalized()
        SumireSettings(
            themePreset = prefs[Keys.THEME_PRESET]?.let { name ->
                SumireThemePreset.entries.firstOrNull { it.name == name }
            } ?: SumireThemePreset.SUMIRE_VIOLET,
            customThemeProfile = customThemeProfile,
            defaultMode = safeDefault,
            enabledModes = enabled,
            tenKeyInputStyle = prefs[Keys.TENKEY_INPUT_STYLE]?.let { name ->
                TenKeyInputStyle.entries.firstOrNull { it.name == name }
            } ?: TenKeyInputStyle.STANDARD_FIVE_WAY,
            tenKeyLeftKeyAction = prefs[Keys.TENKEY_LEFT_KEY_ACTION]?.let { name ->
                TenKeyLeftKeyAction.entries.firstOrNull { it.name == name }
            } ?: TenKeyLeftKeyAction.NUMBER_PAD,
            kanaKatakanaSwitchMode = prefs[Keys.KANA_KATAKANA_SWITCH_MODE]?.let { name ->
                KanaKatakanaSwitchMode.entries.firstOrNull { it.name == name }
            } ?: KanaKatakanaSwitchMode.CYCLE_FULL_HALF,
            showToolbarModeChip = prefs[Keys.SHOW_TOOLBAR_MODE_CHIP] ?: true,
            numberPadFullWidthDigits = prefs[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] ?: false,
            kanaFullWidthSpace = prefs[Keys.KANA_FULL_WIDTH_SPACE] ?: true,
            showQwertyNumberRow = prefs[Keys.SHOW_QWERTY_NUMBER_ROW] ?: true,
            qwertyAbcOffRomajiBehavior = prefs[Keys.QWERTY_ABC_OFF_ROMAJI_BEHAVIOR]?.let { name ->
                QwertyAbcOffRomajiBehavior.entries.firstOrNull { it.name == name }
            } ?: QwertyAbcOffRomajiBehavior.HIDE,
            qwertyFlickUpMode = prefs[Keys.QWERTY_FLICK_UP_MODE]?.let { name ->
                QwertyFlickUpMode.entries.firstOrNull { it.name == name }
            } ?: QwertyFlickUpMode.DIGIT_AND_SYMBOL,
            englishAutoCapitalize = prefs[Keys.ENGLISH_AUTO_CAPITALIZE] ?: true,
            englishDoubleSpacePeriod = prefs[Keys.ENGLISH_DOUBLE_SPACE_PERIOD] ?: true,
            keyHeightDp = prefs[Keys.KEY_HEIGHT_DP] ?: 52f,
            tenKeySideColumnWeight = (prefs[Keys.TENKEY_SIDE_COLUMN_WEIGHT] ?: 0.90f).coerceIn(0.65f, 1.30f),
            keyboardBottomOffsetDp = KeyboardPositionSpec.clampBottomOffsetDp(
                prefs[Keys.KEYBOARD_BOTTOM_OFFSET_DP] ?: KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP
            ),
            keyboardSideMarginDp = KeyboardPositionSpec.clampSideMarginDp(
                prefs[Keys.KEYBOARD_SIDE_MARGIN_DP] ?: KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP
            ),
            keyboardHorizontalAlignment = prefs[Keys.KEYBOARD_HORIZONTAL_ALIGNMENT]?.let { name ->
                KeyboardHorizontalAlignment.entries.firstOrNull { it.name == name }
            } ?: KeyboardHorizontalAlignment.CENTER,
            oneHandedMode = prefs[Keys.ONE_HANDED_MODE]?.let { name ->
                OneHandedMode.entries.firstOrNull { it.name == name }
            } ?: OneHandedMode.OFF,
            flickSensitivityDp = prefs[Keys.FLICK_SENSITIVITY_DP] ?: 30f,
            touchOffsetXDp = TouchOffsetResolver.clampOffsetDp(prefs[Keys.TOUCH_OFFSET_X_DP] ?: 0f),
            touchOffsetYDp = TouchOffsetResolver.clampOffsetDp(prefs[Keys.TOUCH_OFFSET_Y_DP] ?: 0f),
            deleteKeyLongFlickExtraDp = (prefs[Keys.DELETE_KEY_LONG_FLICK_EXTRA_DP] ?: 48f).coerceIn(24f, 96f),
            deleteKeyFlickLeft = prefs[Keys.DELETE_KEY_FLICK_LEFT] ?: true,
            deleteKeyFlickUp = prefs[Keys.DELETE_KEY_FLICK_UP] ?: true,
            deleteKeyFlickDown = prefs[Keys.DELETE_KEY_FLICK_DOWN] ?: true,
            showKeyPopup = prefs[Keys.SHOW_KEY_POPUP] ?: true,
            showFlickCrossGuide = prefs[Keys.SHOW_FLICK_CROSS_GUIDE] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            soundFeedback = prefs[Keys.SOUND_FEEDBACK] ?: false,
            liveConversionEnabled = prefs[Keys.LIVE_CONVERSION_ENABLED] ?: false,
            nextWordPredictionEnabled = prefs[Keys.NEXT_WORD_PREDICTION_ENABLED] ?: true,
            kanaTypoCorrectionEnabled = prefs[Keys.KANA_TYPO_CORRECTION_ENABLED] ?: true,
            ngramScoringEnabled = prefs[Keys.NGRAM_SCORING_ENABLED] ?: true,
            englishSpellCorrectionEnabled = prefs[Keys.ENGLISH_SPELL_CORRECTION_ENABLED] ?: true,
            spaceSwipeCursorEnabled = prefs[Keys.SPACE_SWIPE_CURSOR_ENABLED] ?: true,
            spaceSwipeStepDp = (prefs[Keys.SPACE_SWIPE_STEP_DP] ?: 14f).coerceIn(8f, 32f),
            showVoiceInputButton = prefs[Keys.SHOW_VOICE_INPUT_BUTTON] ?: true,
            autoClipboardCaptureEnabled = prefs[Keys.AUTO_CLIPBOARD_CAPTURE_ENABLED] ?: false,
            showFormulaCandidates = prefs[Keys.SHOW_FORMULA_CANDIDATES] ?: true,
            showCalculationCandidates = prefs[Keys.SHOW_CALCULATION_CANDIDATES] ?: true,
            showDateEraCandidates = prefs[Keys.SHOW_DATE_ERA_CANDIDATES] ?: true,
            showKanaDateTimeCandidates = prefs[Keys.SHOW_KANA_DATETIME_CANDIDATES] ?: true,
            showMarkdownToolbar = prefs[Keys.SHOW_MARKDOWN_TOOLBAR] ?: true,
            candidateBarTwoRows = prefs[Keys.CANDIDATE_BAR_TWO_ROWS] ?: false,
            enableLearning = prefs[Keys.ENABLE_LEARNING] ?: true,
            enableEmojiAndKaomoji = prefs[Keys.ENABLE_EMOJI_KAOMOJI] ?: true,
            enabledCategoryDictionaries = CategoryDictionaryCatalog.decodeEnabledIds(
                prefs[Keys.ENABLED_CATEGORY_DICTIONARIES]
            ),
            showTemplatePasswordsByDefault = prefs[Keys.SHOW_TEMPLATE_PASSWORDS_BY_DEFAULT] ?: false,
            recentSymbols = RecentSymbolHistoryManager.decodeJson(prefs[Keys.RECENT_SYMBOLS_JSON]),
        )
    }

    suspend fun updateTheme(preset: SumireThemePreset) {
        context.sumireDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun updateCustomThemeColor(slot: CustomThemeColorSlot, argb: Int) {
        val normalized = CustomThemePaletteBuilder.opaqueArgb(argb)
        context.sumireDataStore.edit { prefs ->
            when (slot) {
                CustomThemeColorSlot.BACKGROUND -> prefs[Keys.CUSTOM_THEME_BG_COLOR] = normalized
                CustomThemeColorSlot.KEY -> prefs[Keys.CUSTOM_THEME_KEY_COLOR] = normalized
                CustomThemeColorSlot.ACCENT -> prefs[Keys.CUSTOM_THEME_ACCENT_COLOR] = normalized
            }
            prefs[Keys.THEME_PRESET] = SumireThemePreset.CUSTOM.name
        }
    }

    suspend fun resetCustomThemeProfile() {
        context.sumireDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_THEME_BG_COLOR] = CustomThemeProfile.DEFAULT_BACKGROUND_ARGB
            prefs[Keys.CUSTOM_THEME_KEY_COLOR] = CustomThemeProfile.DEFAULT_KEY_ARGB
            prefs[Keys.CUSTOM_THEME_ACCENT_COLOR] = CustomThemeProfile.DEFAULT_ACCENT_ARGB
        }
    }

    suspend fun updateDefaultMode(mode: KeyboardInputMode) {
        context.sumireDataStore.edit { prefs ->
            val enabled = InputModeManager.decodeEnabledModes(prefs[Keys.ENABLED_MODES])
            if (mode in enabled) {
                prefs[Keys.DEFAULT_MODE] = mode.name
            }
        }
    }

    suspend fun updateModeEnabled(mode: KeyboardInputMode, enabled: Boolean) {
        context.sumireDataStore.edit { prefs ->
            val current = InputModeManager.decodeEnabledModes(prefs[Keys.ENABLED_MODES])
            val updated = InputModeManager.setModeEnabled(current, mode, enabled)
            prefs[Keys.ENABLED_MODES] = InputModeManager.encodeEnabledModes(updated)
            val rawDefault = prefs[Keys.DEFAULT_MODE]?.let { name ->
                KeyboardInputMode.entries.firstOrNull { it.name == name }
            } ?: KeyboardInputMode.TENKEY_FLICK
            prefs[Keys.DEFAULT_MODE] = InputModeManager.resolveValidMode(rawDefault, updated).name
        }
    }

    suspend fun updateTenKeyInputStyle(style: TenKeyInputStyle) {
        context.sumireDataStore.edit { it[Keys.TENKEY_INPUT_STYLE] = style.name }
    }

    suspend fun updateTenKeyLeftKeyAction(action: TenKeyLeftKeyAction) {
        context.sumireDataStore.edit { it[Keys.TENKEY_LEFT_KEY_ACTION] = action.name }
    }

    suspend fun updateKanaKatakanaSwitchMode(mode: KanaKatakanaSwitchMode) {
        context.sumireDataStore.edit { it[Keys.KANA_KATAKANA_SWITCH_MODE] = mode.name }
    }

    suspend fun updateNumberPadFullWidthDigits(fullWidth: Boolean) {
        context.sumireDataStore.edit { it[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] = fullWidth }
    }

    suspend fun updateQwertyAbcOffRomajiBehavior(behavior: QwertyAbcOffRomajiBehavior) {
        context.sumireDataStore.edit { it[Keys.QWERTY_ABC_OFF_ROMAJI_BEHAVIOR] = behavior.name }
    }

    suspend fun updateQwertyFlickUpMode(mode: QwertyFlickUpMode) {
        context.sumireDataStore.edit { it[Keys.QWERTY_FLICK_UP_MODE] = mode.name }
    }

    suspend fun updateKeyHeight(heightDp: Float) {
        context.sumireDataStore.edit { it[Keys.KEY_HEIGHT_DP] = heightDp.coerceIn(40f, 68f) }
    }

    suspend fun updateTenKeySideColumnWeight(weight: Float) {
        context.sumireDataStore.edit { it[Keys.TENKEY_SIDE_COLUMN_WEIGHT] = weight.coerceIn(0.65f, 1.30f) }
    }

    suspend fun updateKeyboardBottomOffsetDp(offsetDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.KEYBOARD_BOTTOM_OFFSET_DP] = KeyboardPositionSpec.clampBottomOffsetDp(offsetDp)
        }
    }

    suspend fun updateKeyboardSideMarginDp(marginDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.KEYBOARD_SIDE_MARGIN_DP] = KeyboardPositionSpec.clampSideMarginDp(marginDp)
        }
    }

    suspend fun updateKeyboardHorizontalAlignment(alignment: KeyboardHorizontalAlignment) {
        context.sumireDataStore.edit { it[Keys.KEYBOARD_HORIZONTAL_ALIGNMENT] = alignment.name }
    }

    suspend fun updateOneHandedMode(mode: OneHandedMode) {
        context.sumireDataStore.edit { it[Keys.ONE_HANDED_MODE] = mode.name }
    }

    suspend fun resetKeyboardPosition() {
        context.sumireDataStore.edit {
            it[Keys.KEYBOARD_BOTTOM_OFFSET_DP] = KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP
            it[Keys.KEYBOARD_SIDE_MARGIN_DP] = KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP
            it[Keys.KEYBOARD_HORIZONTAL_ALIGNMENT] = KeyboardHorizontalAlignment.CENTER.name
            it[Keys.ONE_HANDED_MODE] = OneHandedMode.OFF.name
        }
    }

    suspend fun updateFlickSensitivity(sensitivityDp: Float) {
        context.sumireDataStore.edit { it[Keys.FLICK_SENSITIVITY_DP] = sensitivityDp.coerceIn(18f, 52f) }
    }

    suspend fun updateTouchOffsetXDp(offsetDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.TOUCH_OFFSET_X_DP] = TouchOffsetResolver.clampOffsetDp(offsetDp)
        }
    }

    suspend fun updateTouchOffsetYDp(offsetDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.TOUCH_OFFSET_Y_DP] = TouchOffsetResolver.clampOffsetDp(offsetDp)
        }
    }

    suspend fun resetTouchOffsetDp() {
        context.sumireDataStore.edit {
            it[Keys.TOUCH_OFFSET_X_DP] = TouchOffsetResolver.DEFAULT_OFFSET_DP
            it[Keys.TOUCH_OFFSET_Y_DP] = TouchOffsetResolver.DEFAULT_OFFSET_DP
        }
    }

    suspend fun updateDeleteLongFlickExtraDp(extraDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.DELETE_KEY_LONG_FLICK_EXTRA_DP] = extraDp.coerceIn(24f, 96f)
        }
    }

    suspend fun updateRecentSymbols(items: List<RecentSymbolEntry>) {
        val encoded = RecentSymbolHistoryManager.encodeJson(items)
        context.sumireDataStore.edit {
            it[Keys.RECENT_SYMBOLS_JSON] = encoded
        }
    }

    suspend fun updateSpaceSwipeStepDp(stepDp: Float) {
        context.sumireDataStore.edit {
            it[Keys.SPACE_SWIPE_STEP_DP] = stepDp.coerceIn(8f, 32f)
        }
    }

    suspend fun updateBooleanSetting(keyName: String, value: Boolean) {
        context.sumireDataStore.edit { prefs ->
            when (keyName) {
                "popup" -> prefs[Keys.SHOW_KEY_POPUP] = value
                "flick_cross_guide" -> prefs[Keys.SHOW_FLICK_CROSS_GUIDE] = value
                "haptic" -> prefs[Keys.HAPTIC_FEEDBACK] = value
                "sound" -> prefs[Keys.SOUND_FEEDBACK] = value
                "live_conversion" -> prefs[Keys.LIVE_CONVERSION_ENABLED] = value
                "next_word_prediction" -> prefs[Keys.NEXT_WORD_PREDICTION_ENABLED] = value
                "kana_typo_correction" -> prefs[Keys.KANA_TYPO_CORRECTION_ENABLED] = value
                "ngram_scoring" -> prefs[Keys.NGRAM_SCORING_ENABLED] = value
                "english_spell_correction" -> prefs[Keys.ENGLISH_SPELL_CORRECTION_ENABLED] = value
                "space_swipe_cursor" -> prefs[Keys.SPACE_SWIPE_CURSOR_ENABLED] = value
                "show_voice_input" -> prefs[Keys.SHOW_VOICE_INPUT_BUTTON] = value
                "auto_clipboard_capture" -> prefs[Keys.AUTO_CLIPBOARD_CAPTURE_ENABLED] = value
                "english_auto_cap" -> prefs[Keys.ENGLISH_AUTO_CAPITALIZE] = value
                "english_double_space" -> prefs[Keys.ENGLISH_DOUBLE_SPACE_PERIOD] = value
                "delete_left" -> prefs[Keys.DELETE_KEY_FLICK_LEFT] = value
                "delete_up" -> prefs[Keys.DELETE_KEY_FLICK_UP] = value
                "delete_down" -> prefs[Keys.DELETE_KEY_FLICK_DOWN] = value
                "formula" -> prefs[Keys.SHOW_FORMULA_CANDIDATES] = value
                "calc" -> prefs[Keys.SHOW_CALCULATION_CANDIDATES] = value
                "date" -> prefs[Keys.SHOW_DATE_ERA_CANDIDATES] = value
                "kana_datetime" -> prefs[Keys.SHOW_KANA_DATETIME_CANDIDATES] = value
                "markdown" -> prefs[Keys.SHOW_MARKDOWN_TOOLBAR] = value
                "toolbar_mode_chip" -> prefs[Keys.SHOW_TOOLBAR_MODE_CHIP] = value
                "numpad_fullwidth" -> prefs[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] = value
                "kana_full_width_space" -> prefs[Keys.KANA_FULL_WIDTH_SPACE] = value
                "qwerty_number_row" -> prefs[Keys.SHOW_QWERTY_NUMBER_ROW] = value
                "candidate_two_rows" -> prefs[Keys.CANDIDATE_BAR_TWO_ROWS] = value
                "learning" -> prefs[Keys.ENABLE_LEARNING] = value
                "emoji" -> prefs[Keys.ENABLE_EMOJI_KAOMOJI] = value
                "show_template_passwords" -> prefs[Keys.SHOW_TEMPLATE_PASSWORDS_BY_DEFAULT] = value
            }
        }
    }

    suspend fun restoreSettings(
        settings: SumireSettings,
        preserveRecentSymbols: Boolean = false
    ) {
        val enabled = InputModeManager.decodeEnabledModes(settings.enabledModes.map { it.name }.toSet())
        val safeDefault = InputModeManager.resolveValidMode(settings.defaultMode, enabled)
        val profile = settings.customThemeProfile.normalized()
        val encodedSymbols = if (preserveRecentSymbols) {
            null
        } else {
            RecentSymbolHistoryManager.encodeJson(settings.recentSymbols)
        }
        context.sumireDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = settings.themePreset.name
            prefs[Keys.CUSTOM_THEME_BG_COLOR] = profile.backgroundArgb
            prefs[Keys.CUSTOM_THEME_KEY_COLOR] = profile.keyArgb
            prefs[Keys.CUSTOM_THEME_ACCENT_COLOR] = profile.accentArgb
            prefs[Keys.DEFAULT_MODE] = safeDefault.name
            prefs[Keys.ENABLED_MODES] = InputModeManager.encodeEnabledModes(enabled)
            prefs[Keys.TENKEY_INPUT_STYLE] = settings.tenKeyInputStyle.name
            prefs[Keys.TENKEY_LEFT_KEY_ACTION] = settings.tenKeyLeftKeyAction.name
            prefs[Keys.KANA_KATAKANA_SWITCH_MODE] = settings.kanaKatakanaSwitchMode.name
            prefs[Keys.SHOW_TOOLBAR_MODE_CHIP] = settings.showToolbarModeChip
            prefs[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] = settings.numberPadFullWidthDigits
            prefs[Keys.KANA_FULL_WIDTH_SPACE] = settings.kanaFullWidthSpace
            prefs[Keys.SHOW_QWERTY_NUMBER_ROW] = settings.showQwertyNumberRow
            prefs[Keys.QWERTY_ABC_OFF_ROMAJI_BEHAVIOR] = settings.qwertyAbcOffRomajiBehavior.name
            prefs[Keys.QWERTY_FLICK_UP_MODE] = settings.qwertyFlickUpMode.name
            prefs[Keys.ENGLISH_AUTO_CAPITALIZE] = settings.englishAutoCapitalize
            prefs[Keys.ENGLISH_DOUBLE_SPACE_PERIOD] = settings.englishDoubleSpacePeriod
            prefs[Keys.KEY_HEIGHT_DP] = settings.keyHeightDp.coerceIn(40f, 68f)
            prefs[Keys.TENKEY_SIDE_COLUMN_WEIGHT] = settings.tenKeySideColumnWeight.coerceIn(0.65f, 1.30f)
            prefs[Keys.KEYBOARD_BOTTOM_OFFSET_DP] =
                KeyboardPositionSpec.clampBottomOffsetDp(settings.keyboardBottomOffsetDp)
            prefs[Keys.KEYBOARD_SIDE_MARGIN_DP] =
                KeyboardPositionSpec.clampSideMarginDp(settings.keyboardSideMarginDp)
            prefs[Keys.KEYBOARD_HORIZONTAL_ALIGNMENT] = settings.keyboardHorizontalAlignment.name
            prefs[Keys.ONE_HANDED_MODE] = settings.oneHandedMode.name
            prefs[Keys.FLICK_SENSITIVITY_DP] = settings.flickSensitivityDp.coerceIn(18f, 52f)
            prefs[Keys.TOUCH_OFFSET_X_DP] = TouchOffsetResolver.clampOffsetDp(settings.touchOffsetXDp)
            prefs[Keys.TOUCH_OFFSET_Y_DP] = TouchOffsetResolver.clampOffsetDp(settings.touchOffsetYDp)
            prefs[Keys.DELETE_KEY_LONG_FLICK_EXTRA_DP] =
                settings.deleteKeyLongFlickExtraDp.coerceIn(24f, 96f)
            prefs[Keys.DELETE_KEY_FLICK_LEFT] = settings.deleteKeyFlickLeft
            prefs[Keys.DELETE_KEY_FLICK_UP] = settings.deleteKeyFlickUp
            prefs[Keys.DELETE_KEY_FLICK_DOWN] = settings.deleteKeyFlickDown
            prefs[Keys.SHOW_KEY_POPUP] = settings.showKeyPopup
            prefs[Keys.SHOW_FLICK_CROSS_GUIDE] = settings.showFlickCrossGuide
            prefs[Keys.HAPTIC_FEEDBACK] = settings.hapticFeedback
            prefs[Keys.SOUND_FEEDBACK] = settings.soundFeedback
            prefs[Keys.LIVE_CONVERSION_ENABLED] = settings.liveConversionEnabled
            prefs[Keys.NEXT_WORD_PREDICTION_ENABLED] = settings.nextWordPredictionEnabled
            prefs[Keys.KANA_TYPO_CORRECTION_ENABLED] = settings.kanaTypoCorrectionEnabled
            prefs[Keys.NGRAM_SCORING_ENABLED] = settings.ngramScoringEnabled
            prefs[Keys.ENGLISH_SPELL_CORRECTION_ENABLED] = settings.englishSpellCorrectionEnabled
            prefs[Keys.SPACE_SWIPE_CURSOR_ENABLED] = settings.spaceSwipeCursorEnabled
            prefs[Keys.SPACE_SWIPE_STEP_DP] = settings.spaceSwipeStepDp.coerceIn(8f, 32f)
            prefs[Keys.SHOW_VOICE_INPUT_BUTTON] = settings.showVoiceInputButton
            prefs[Keys.AUTO_CLIPBOARD_CAPTURE_ENABLED] = settings.autoClipboardCaptureEnabled
            prefs[Keys.SHOW_FORMULA_CANDIDATES] = settings.showFormulaCandidates
            prefs[Keys.SHOW_CALCULATION_CANDIDATES] = settings.showCalculationCandidates
            prefs[Keys.SHOW_DATE_ERA_CANDIDATES] = settings.showDateEraCandidates
            prefs[Keys.SHOW_KANA_DATETIME_CANDIDATES] = settings.showKanaDateTimeCandidates
            prefs[Keys.SHOW_MARKDOWN_TOOLBAR] = settings.showMarkdownToolbar
            prefs[Keys.CANDIDATE_BAR_TWO_ROWS] = settings.candidateBarTwoRows
            prefs[Keys.ENABLE_LEARNING] = settings.enableLearning
            prefs[Keys.ENABLE_EMOJI_KAOMOJI] = settings.enableEmojiAndKaomoji
            prefs[Keys.ENABLED_CATEGORY_DICTIONARIES] =
                CategoryDictionaryCatalog.normalizeIds(settings.enabledCategoryDictionaries)
            prefs[Keys.SHOW_TEMPLATE_PASSWORDS_BY_DEFAULT] = settings.showTemplatePasswordsByDefault
            if (encodedSymbols != null) {
                prefs[Keys.RECENT_SYMBOLS_JSON] = encodedSymbols
            }
        }
    }
}
