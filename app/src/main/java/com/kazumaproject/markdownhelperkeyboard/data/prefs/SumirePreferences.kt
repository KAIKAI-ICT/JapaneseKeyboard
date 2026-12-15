package com.kazumaproject.markdownhelperkeyboard.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolHistoryManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeColorSlot
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemePaletteBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sumireDataStore: DataStore<Preferences> by preferencesDataStore(name = "sumire_prefs")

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
    STANDARD_FIVE_WAY("標準5方向"),
    PETAL_RADIAL("花びら入力")
}

enum class TenKeyLeftKeyAction(val label: String) {
    NUMBER_PAD("数字キーボード (123)"),
    CYCLE_MODE("モード循環 (かな)")
}

data class SumireSettings(
    val themePreset: SumireThemePreset = SumireThemePreset.SUMIRE_VIOLET,
    val customThemeProfile: CustomThemeProfile = CustomThemeProfile.DEFAULT,
    val defaultMode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    val enabledModes: Set<KeyboardInputMode> = InputModeManager.DEFAULT_ENABLED_MODES,
    val tenKeyInputStyle: TenKeyInputStyle = TenKeyInputStyle.STANDARD_FIVE_WAY,
    val tenKeyLeftKeyAction: TenKeyLeftKeyAction = TenKeyLeftKeyAction.NUMBER_PAD,
    val showToolbarModeChip: Boolean = true,
    val numberPadFullWidthDigits: Boolean = false,
    val showQwertyNumberRow: Boolean = true,
    val qwertyAbcOffRomajiBehavior: QwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.HIDE,
    val keyHeightDp: Float = 52f,
    val flickSensitivityDp: Float = 30f,
    val touchOffsetXDp: Float = 0f,
    val touchOffsetYDp: Float = 0f,
    val deleteKeyLongFlickExtraDp: Float = 48f,
    val deleteKeyFlickLeft: Boolean = true,
    val deleteKeyFlickUp: Boolean = true,
    val deleteKeyFlickDown: Boolean = true,
    val showKeyPopup: Boolean = true,
    val hapticFeedback: Boolean = true,
    val showFormulaCandidates: Boolean = true,
    val showCalculationCandidates: Boolean = true,
    val showDateEraCandidates: Boolean = true,
    val showKanaDateTimeCandidates: Boolean = true,
    val showMarkdownToolbar: Boolean = true,
    val enableLearning: Boolean = true,
    val enableEmojiAndKaomoji: Boolean = true,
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
        val SHOW_TOOLBAR_MODE_CHIP = booleanPreferencesKey("show_toolbar_mode_chip_preference")
        val NUMBER_PAD_FULL_WIDTH_DIGITS = booleanPreferencesKey("number_pad_full_width_digits_preference")
        val SHOW_QWERTY_NUMBER_ROW = booleanPreferencesKey("show_qwerty_number_row_preference")
        val QWERTY_ABC_OFF_ROMAJI_BEHAVIOR = stringPreferencesKey("qwerty_abc_off_romaji_behavior_preference")
        val KEY_HEIGHT_DP = floatPreferencesKey("key_height_dp")
        val FLICK_SENSITIVITY_DP = floatPreferencesKey("flick_sensitivity_dp")
        val TOUCH_OFFSET_X_DP = floatPreferencesKey("touch_offset_x_dp_preference")
        val TOUCH_OFFSET_Y_DP = floatPreferencesKey("touch_offset_y_dp_preference")
        val DELETE_KEY_LONG_FLICK_EXTRA_DP = floatPreferencesKey("delete_key_long_flick_extra_dp_preference")
        val DELETE_KEY_FLICK_LEFT = booleanPreferencesKey("delete_key_flick_left_preference")
        val DELETE_KEY_FLICK_UP = booleanPreferencesKey("delete_key_flick_up_preference")
        val DELETE_KEY_FLICK_DOWN = booleanPreferencesKey("delete_key_flick_down_preference")
        val SHOW_KEY_POPUP = booleanPreferencesKey("show_key_popup")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_FORMULA_CANDIDATES = booleanPreferencesKey("show_formula_candidates")
        val SHOW_CALCULATION_CANDIDATES = booleanPreferencesKey("show_calculation_candidates")
        val SHOW_DATE_ERA_CANDIDATES = booleanPreferencesKey("show_date_era_candidates")
        val SHOW_KANA_DATETIME_CANDIDATES = booleanPreferencesKey("kana_datetime_candidate_enable_preference")
        val SHOW_MARKDOWN_TOOLBAR = booleanPreferencesKey("show_markdown_toolbar")
        val ENABLE_LEARNING = booleanPreferencesKey("enable_learning")
        val ENABLE_EMOJI_KAOMOJI = booleanPreferencesKey("enable_emoji_kaomoji")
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
            showToolbarModeChip = prefs[Keys.SHOW_TOOLBAR_MODE_CHIP] ?: true,
            numberPadFullWidthDigits = prefs[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] ?: false,
            showQwertyNumberRow = prefs[Keys.SHOW_QWERTY_NUMBER_ROW] ?: true,
            qwertyAbcOffRomajiBehavior = prefs[Keys.QWERTY_ABC_OFF_ROMAJI_BEHAVIOR]?.let { name ->
                QwertyAbcOffRomajiBehavior.entries.firstOrNull { it.name == name }
            } ?: QwertyAbcOffRomajiBehavior.HIDE,
            keyHeightDp = prefs[Keys.KEY_HEIGHT_DP] ?: 52f,
            flickSensitivityDp = prefs[Keys.FLICK_SENSITIVITY_DP] ?: 30f,
            touchOffsetXDp = TouchOffsetResolver.clampOffsetDp(prefs[Keys.TOUCH_OFFSET_X_DP] ?: 0f),
            touchOffsetYDp = TouchOffsetResolver.clampOffsetDp(prefs[Keys.TOUCH_OFFSET_Y_DP] ?: 0f),
            deleteKeyLongFlickExtraDp = (prefs[Keys.DELETE_KEY_LONG_FLICK_EXTRA_DP] ?: 48f).coerceIn(24f, 96f),
            deleteKeyFlickLeft = prefs[Keys.DELETE_KEY_FLICK_LEFT] ?: true,
            deleteKeyFlickUp = prefs[Keys.DELETE_KEY_FLICK_UP] ?: true,
            deleteKeyFlickDown = prefs[Keys.DELETE_KEY_FLICK_DOWN] ?: true,
            showKeyPopup = prefs[Keys.SHOW_KEY_POPUP] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showFormulaCandidates = prefs[Keys.SHOW_FORMULA_CANDIDATES] ?: true,
            showCalculationCandidates = prefs[Keys.SHOW_CALCULATION_CANDIDATES] ?: true,
            showDateEraCandidates = prefs[Keys.SHOW_DATE_ERA_CANDIDATES] ?: true,
            showKanaDateTimeCandidates = prefs[Keys.SHOW_KANA_DATETIME_CANDIDATES] ?: true,
            showMarkdownToolbar = prefs[Keys.SHOW_MARKDOWN_TOOLBAR] ?: true,
            enableLearning = prefs[Keys.ENABLE_LEARNING] ?: true,
            enableEmojiAndKaomoji = prefs[Keys.ENABLE_EMOJI_KAOMOJI] ?: true,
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

    suspend fun updateNumberPadFullWidthDigits(fullWidth: Boolean) {
        context.sumireDataStore.edit { it[Keys.NUMBER_PAD_FULL_WIDTH_DIGITS] = fullWidth }
    }

    suspend fun updateQwertyAbcOffRomajiBehavior(behavior: QwertyAbcOffRomajiBehavior) {
        context.sumireDataStore.edit { it[Keys.QWERTY_ABC_OFF_ROMAJI_BEHAVIOR] = behavior.name }
    }

    suspend fun updateKeyHeight(heightDp: Float) {
        context.sumireDataStore.edit { it[Keys.KEY_HEIGHT_DP] = heightDp.coerceIn(40f, 68f) }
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

    suspend fun updateBooleanSetting(keyName: String, value: Boolean) {
        context.sumireDataStore.edit { prefs ->
            when (keyName) {
                "popup" -> prefs[Keys.SHOW_KEY_POPUP] = value
                "haptic" -> prefs[Keys.HAPTIC_FEEDBACK] = value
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
                "qwerty_number_row" -> prefs[Keys.SHOW_QWERTY_NUMBER_ROW] = value
                "learning" -> prefs[Keys.ENABLE_LEARNING] = value
                "emoji" -> prefs[Keys.ENABLE_EMOJI_KAOMOJI] = value
            }
        }
    }
}
