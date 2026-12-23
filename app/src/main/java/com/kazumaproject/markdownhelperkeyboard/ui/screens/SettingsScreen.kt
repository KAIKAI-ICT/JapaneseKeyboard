package com.kazumaproject.markdownhelperkeyboard.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.BuildConfig
import com.kazumaproject.markdownhelperkeyboard.converter.engine.CategoryDictionaryCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardPositionSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.EncryptedBackupCodec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickUpMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeColorSlot
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemePaletteBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.components.ExportModeChoiceDialog
import com.kazumaproject.markdownhelperkeyboard.ui.components.PassphrasePromptDialog
import com.kazumaproject.markdownhelperkeyboard.ui.theme.paletteForPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsCategory(val label: String) {
    ALL("すべて"),
    APPEARANCE("見た目"),
    INPUT_LAYOUT("入力・サイズ"),
    CONVERSION("変換・辞書"),
    PRIVACY_DATA("プライバシー・データ")
}

private data class SwitchItemSpec(
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val testTag: String,
    val prefKey: String,
    val keywords: String = "",
    val categories: Set<SettingsCategory>
)

private fun SumireSettings.matchesEditableFields(other: SumireSettings): Boolean =
    copy(recentSymbols = emptyList()) == other.copy(recentSymbols = emptyList())

private fun applyBooleanSettingToDraft(
    current: SumireSettings,
    key: String,
    value: Boolean
): SumireSettings = when (key) {
    "popup" -> current.copy(showKeyPopup = value)
    "flick_cross_guide" -> current.copy(showFlickCrossGuide = value)
    "haptic" -> current.copy(hapticFeedback = value)
    "sound" -> current.copy(soundFeedback = value)
    "live_conversion" -> current.copy(liveConversionEnabled = value)
    "next_word_prediction" -> current.copy(nextWordPredictionEnabled = value)
    "kana_typo_correction" -> current.copy(kanaTypoCorrectionEnabled = value)
    "ngram_scoring" -> current.copy(ngramScoringEnabled = value)
    "english_spell_correction" -> current.copy(englishSpellCorrectionEnabled = value)
    "space_swipe_cursor" -> current.copy(spaceSwipeCursorEnabled = value)
    "show_voice_input" -> current.copy(showVoiceInputButton = value)
    "auto_clipboard_capture" -> current.copy(autoClipboardCaptureEnabled = value)
    "english_auto_cap" -> current.copy(englishAutoCapitalize = value)
    "english_double_space" -> current.copy(englishDoubleSpacePeriod = value)
    "delete_left" -> current.copy(deleteKeyFlickLeft = value)
    "delete_up" -> current.copy(deleteKeyFlickUp = value)
    "delete_down" -> current.copy(deleteKeyFlickDown = value)
    "formula" -> current.copy(showFormulaCandidates = value)
    "calc" -> current.copy(showCalculationCandidates = value)
    "date" -> current.copy(showDateEraCandidates = value)
    "kana_datetime" -> current.copy(showKanaDateTimeCandidates = value)
    "markdown" -> current.copy(showMarkdownToolbar = value)
    "toolbar_mode_chip" -> current.copy(showToolbarModeChip = value)
    "numpad_fullwidth" -> current.copy(numberPadFullWidthDigits = value)
    "kana_full_width_space" -> current.copy(kanaFullWidthSpace = value)
    "qwerty_number_row" -> current.copy(showQwertyNumberRow = value)
    "candidate_two_rows" -> current.copy(candidateBarTwoRows = value)
    "learning" -> current.copy(enableLearning = value)
    "emoji" -> current.copy(enableEmojiAndKaomoji = value)
    "show_template_passwords" -> current.copy(showTemplatePasswordsByDefault = value)
    else -> current
}

@Composable
fun SettingsScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier,
    externalExitRequestKey: Int = 0,
    onUnsavedChangesChanged: (Boolean) -> Unit = {},
    onExternalExitConfirmed: () -> Unit = {},
    onExternalExitCancelled: () -> Unit = {},
    onBackConfirmed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val persistedSettings by viewModel.settings.collectAsStateWithLifecycle()
    val loadingCategoryIds by viewModel.dictionaryStore.loadingCategoryIds.collectAsStateWithLifecycle()
    val loadedCategoryIds by viewModel.dictionaryStore.loadedCategoryIds.collectAsStateWithLifecycle()
    var settings by remember { mutableStateOf(persistedSettings) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var pendingExitFromBack by remember { mutableStateOf(false) }
    var pendingExitFromExternal by remember { mutableStateOf(false) }

    LaunchedEffect(persistedSettings) {
        if (!hasUnsavedChanges) {
            settings = persistedSettings
        }
    }

    LaunchedEffect(hasUnsavedChanges) {
        onUnsavedChangesChanged(hasUnsavedChanges)
    }

    DisposableEffect(Unit) {
        onDispose { onUnsavedChangesChanged(false) }
    }

    LaunchedEffect(externalExitRequestKey) {
        if (externalExitRequestKey > 0 && hasUnsavedChanges) {
            pendingExitFromExternal = true
            pendingExitFromBack = false
            showUnsavedDialog = true
        }
    }

    BackHandler(enabled = hasUnsavedChanges) {
        pendingExitFromBack = true
        pendingExitFromExternal = false
        showUnsavedDialog = true
    }

    fun updateDraft(transform: (SumireSettings) -> SumireSettings) {
        val updated = transform(settings)
        settings = updated
        hasUnsavedChanges = !updated.matchesEditableFields(persistedSettings)
    }

    fun saveDraft() {
        viewModel.saveSettings(settings)
        hasUnsavedChanges = false
        onUnsavedChangesChanged(false)
    }

    fun discardDraft() {
        settings = persistedSettings
        hasUnsavedChanges = false
        onUnsavedChangesChanged(false)
    }

    val systemDark = isSystemInDarkTheme()
    val activePalette = remember(settings.themePreset, systemDark, settings.customThemeProfile) {
        paletteForPreset(settings.themePreset, systemDark, settings.customThemeProfile)
    }

    var showLicensesDialog by remember { mutableStateOf(false) }
    var editingColorSlot by remember { mutableStateOf<CustomThemeColorSlot?>(null) }
    var pendingRestoreRawJson by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedRestoreRaw by remember { mutableStateOf<String?>(null) }
    var showExportChoiceDialog by remember { mutableStateOf(false) }
    var showEncryptPassphraseDialog by remember { mutableStateOf(false) }
    var pendingEncryptPassphrase by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var advancedModeExpanded by remember { mutableStateOf(false) }
    var categoryDictExpanded by remember { mutableStateOf(false) }

    val normalizedQuery = searchQuery.trim().lowercase(Locale.ROOT)
    val isSearching = normalizedQuery.isNotEmpty()

    fun matchesItem(
        categories: Set<SettingsCategory>,
        title: String,
        subtitle: String = "",
        keywords: String = ""
    ): Boolean {
        val catMatch = isSearching ||
            selectedCategory == SettingsCategory.ALL ||
            selectedCategory in categories
        if (!catMatch) return false
        if (!isSearching) return true
        return "$title $subtitle $keywords".lowercase(Locale.ROOT).contains(normalizedQuery)
    }

    val appearanceCats = remember { setOf(SettingsCategory.APPEARANCE) }
    val inputLayoutCats = remember { setOf(SettingsCategory.INPUT_LAYOUT) }
    val conversionCats = remember { setOf(SettingsCategory.CONVERSION) }
    val privacyDataCats = remember { setOf(SettingsCategory.PRIVACY_DATA) }
    val candidateRowCats = remember { setOf(SettingsCategory.APPEARANCE, SettingsCategory.CONVERSION) }

    val fullBackupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val report = viewModel.repository.exportFullBackupWithReport(
                        settings = persistedSettings,
                        includeSensitiveTemplates = false
                    )
                    SafDocumentIo.writeTextSafely(context, uri, report.json).getOrThrow()
                    report
                }.onSuccess { report ->
                    val message = if (report.excludedSensitiveCount > 0) {
                        "全体バックアップを保存しました（パスワード等の定型文 ${report.excludedSensitiveCount}件は保護のため除外）"
                    } else {
                        "全体バックアップを保存しました"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val fullBackupEncryptedExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pass = pendingEncryptPassphrase
        pendingEncryptPassphrase = null
        if (uri != null && !pass.isNullOrEmpty()) {
            scope.launch {
                runCatching {
                    val encrypted = viewModel.repository.exportFullBackupEncrypted(persistedSettings, pass)
                    SafDocumentIo.writeTextSafely(context, uri, encrypted).getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "暗号化バックアップ（パスワード含む）を保存しました", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "暗号化保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val fullBackupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SafDocumentIo.readTextBoundedSafely(context, uri)
                    .onSuccess { raw ->
                        when {
                            raw.isBlank() ->
                                Toast.makeText(context, "バックアップファイルが空です", Toast.LENGTH_SHORT).show()
                            EncryptedBackupCodec.isEncryptedEnvelope(raw) ->
                                pendingEncryptedRestoreRaw = raw
                            else ->
                                pendingRestoreRawJson = raw
                        }
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "読み込みに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    // --- 1. Theme matching ---
    val themeGeneralMatch = matchesItem(
        appearanceCats,
        title = "キーボードスキン・テーマ",
        subtitle = "色 カラー スキン プリセット コントラスト",
        keywords = "カスタム プロファイル"
    )
    val visiblePresets = SumireThemePreset.entries.filter { preset ->
        themeGeneralMatch || matchesItem(
            appearanceCats,
            title = preset.japaneseName,
            subtitle = preset.displayName,
            keywords = "テーマ スキン 色 カラー"
        )
    }
    val showCustomThemeEditor = settings.themePreset == SumireThemePreset.CUSTOM &&
        (themeGeneralMatch || matchesItem(
            appearanceCats,
            title = "カスタムテーマ ユーザープロファイル 3色設定",
            keywords = "hex rgb 背景 キー アクセント カスタム"
        ))
    val showThemeCard = visiblePresets.isNotEmpty() || showCustomThemeEditor

    // --- 2. Display & Feedback matching ---
    val displayGuideItems = listOf(
        SwitchItemSpec(
            title = "フリック拡大ポップアップ",
            subtitle = "入力中の文字をキー上部にプレビュー表示",
            checked = settings.showKeyPopup,
            testTag = "switch_popup",
            prefKey = "popup",
            keywords = "表示 ガイド プレビュー",
            categories = appearanceCats
        ),
        SwitchItemSpec(
            title = "テンキー十字フリックガイド",
            subtitle = "12キー・数字キー面の上下左右ヒントと十字フリック拡大ガイドを表示",
            checked = settings.showFlickCrossGuide,
            testTag = "switch_flick_cross_guide",
            prefKey = "flick_cross_guide",
            keywords = "表示 ガイド ヒント テンキー",
            categories = appearanceCats
        ),
        SwitchItemSpec(
            title = "変換候補欄を2段で表示",
            subtitle = "候補を2行で並べて表示（下フリックで全画面拡張も利用できます）",
            checked = settings.candidateBarTwoRows,
            testTag = "switch_candidate_two_rows",
            prefKey = "candidate_two_rows",
            keywords = "候補 2段 2行 変換 表示",
            categories = candidateRowCats
        ),
        SwitchItemSpec(
            title = "ツールバーのモード切替チップ表示",
            subtitle = "アイドル時のツールバー左端「かな」等モードバッジを表示",
            checked = settings.showToolbarModeChip,
            testTag = "switch_toolbar_mode_chip",
            prefKey = "toolbar_mode_chip",
            keywords = "ツールバー モード チップ バッジ 表示",
            categories = appearanceCats
        ),
        SwitchItemSpec(
            title = "Markdown クイックツールバー",
            subtitle = "見出し・太字・コードブロック・チェックリスト補助",
            checked = settings.showMarkdownToolbar,
            testTag = "switch_markdown",
            prefKey = "markdown",
            keywords = "markdown マークダウン ツールバー 見出し コード",
            categories = appearanceCats
        )
    ).filter { item ->
        // Keep testTag("switch_candidate_two_rows") unique when browsing ALL or searching;
        // also show it in CONVERSION card only when filtered strictly to CONVERSION.
        val suppressHere = item.testTag == "switch_candidate_two_rows" &&
            !isSearching &&
            selectedCategory == SettingsCategory.CONVERSION
        !suppressHere && matchesItem(item.categories, item.title, item.subtitle, item.keywords)
    }

    val feedbackItems = listOf(
        SwitchItemSpec(
            title = "ハプティック振動",
            subtitle = "キータップとフリック時の触覚フィードバック",
            checked = settings.hapticFeedback,
            testTag = "switch_haptic",
            prefKey = "haptic",
            keywords = "振動 バイブ 触覚 フィードバック",
            categories = appearanceCats
        ),
        SwitchItemSpec(
            title = "キー入力音",
            subtitle = "キー押下・削除・空白・改行時のシステム効果音を再生",
            checked = settings.soundFeedback,
            testTag = "switch_sound",
            prefKey = "sound",
            keywords = "音 効果音 サウンド フィードバック",
            categories = appearanceCats
        )
    ).filter { matchesItem(it.categories, it.title, it.subtitle, it.keywords) }
    val showDisplayFeedbackCard = displayGuideItems.isNotEmpty() || feedbackItems.isNotEmpty()

    // --- 3. Input Modes & Layout matching ---
    val modeGeneralMatch = matchesItem(
        inputLayoutCats,
        title = "入力モードと配列の挙動",
        keywords = "入力 モード 配列"
    )
    val showEnabledModes = modeGeneralMatch || matchesItem(
        inputLayoutCats,
        title = "使用する入力モード",
        subtitle = KeyboardInputMode.entries.joinToString(" ") { "${it.label} ${it.shortLabel}" },
        keywords = "かな ローマ字 abc 50音 カスタム 有効"
    )
    val showDefaultMode = modeGeneralMatch || matchesItem(
        inputLayoutCats,
        title = "起動時のデフォルト入力モード",
        keywords = "初期 デフォルト 起動 モード"
    )
    val showTenKeyStyle = modeGeneralMatch || matchesItem(
        inputLayoutCats,
        title = "かな入力方式（12キー文字キー）",
        subtitle = TenKeyInputStyle.entries.joinToString(" ") { it.label },
        keywords = "フリック 花びら トグル 連続タップ 濁点 小文字 12キー"
    )
    val showTenKeyLeftKey = modeGeneralMatch || matchesItem(
        inputLayoutCats,
        title = "テンキー左キー（2行目）",
        subtitle = TenKeyLeftKeyAction.entries.joinToString(" ") { it.label },
        keywords = "123 数字 左キー モード循環 テンキー"
    )
    val showKanaKatakanaSwitch = matchesItem(
        inputLayoutCats,
        title = "かな入力中の切替ボタン（カタカナ変換）",
        subtitle = KanaKatakanaSwitchMode.entries.joinToString(" ") { it.label },
        keywords = "カナ 全角 半角 カタカナ 切替"
    )
    val showAbcOffRomaji = matchesItem(
        inputLayoutCats,
        title = "ABC配列の切替ボタン（ローマ字オフ時）",
        subtitle = QwertyAbcOffRomajiBehavior.entries.joinToString(" ") { it.label },
        keywords = "abc ローマ字 qwerty 切替"
    )
    val showQwertyFlickUp = matchesItem(
        inputLayoutCats,
        title = "QWERTY 上フリック入力",
        subtitle = QwertyFlickUpMode.entries.joinToString(" ") { it.label },
        keywords = "qwerty 上フリック 数字 記号 大文字"
    )
    val advancedModeSwitches = listOf(
        SwitchItemSpec(
            title = "QWERTY 数字行を表示",
            subtitle = "ローマ字・ABC 配列の上部に 1〜0 の数字キー行を常時表示",
            checked = settings.showQwertyNumberRow,
            testTag = "switch_qwerty_number_row",
            prefKey = "qwerty_number_row",
            keywords = "qwerty 数字行 1-0 ローマ字 abc",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "数字キーボードの全角数字出力",
            subtitle = "ON で ０〜９ を全角出力（キーボード上の「半角/全角」でも切替可）",
            checked = settings.numberPadFullWidthDigits,
            testTag = "switch_numpad_fullwidth",
            prefKey = "numpad_fullwidth",
            keywords = "数字 全角 半角 テンキー",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "かなモードの空白を全角にする",
            subtitle = "かな・ローマ字・50音モードの空白キーで全角スペース（　）を入力",
            checked = settings.kanaFullWidthSpace,
            testTag = "switch_kana_full_width_space",
            prefKey = "kana_full_width_space",
            keywords = "空白 スペース 全角 半角 かな",
            categories = inputLayoutCats
        )
    ).filter { modeGeneralMatch || matchesItem(it.categories, it.title, it.subtitle, it.keywords) }

    val hasAdvancedModeMatches = showKanaKatakanaSwitch || showAbcOffRomaji ||
        showQwertyFlickUp || advancedModeSwitches.isNotEmpty()
    val hasPrimaryModeMatches = showEnabledModes || showDefaultMode || showTenKeyStyle || showTenKeyLeftKey
    val showModeCard = hasPrimaryModeMatches || hasAdvancedModeMatches
    val effectiveAdvancedExpanded = advancedModeExpanded || (isSearching && hasAdvancedModeMatches)

    // --- 4. Size, Position & Sensitivity matching ---
    val showKeyHeight = matchesItem(
        inputLayoutCats,
        title = "キーの高さ",
        keywords = "サイズ 高さ dp"
    )
    val showSideColumnWeight = matchesItem(
        inputLayoutCats,
        title = "左右列のボタン幅（均等）",
        subtitle = "左列（123・記・絵等）と右列（削除・改行等）を同じ幅で調整",
        keywords = "幅 サイズ 左右 均等 テンキー"
    )
    val showFlickSensitivity = matchesItem(
        inputLayoutCats,
        title = "フリック判定感度（しきい値）",
        keywords = "感度 フリック しきい値 距離"
    )
    val showDeleteLongFlick = matchesItem(
        inputLayoutCats,
        title = "削除キー長フリック追加距離",
        keywords = "削除 長フリック 距離 感度"
    )
    val showSpaceSwipeStep = matchesItem(
        inputLayoutCats,
        title = "スペース横スワイプ移動感度（1文字あたり）",
        keywords = "スペース スワイプ カーソル 感度"
    )
    val showBottomOffset = matchesItem(
        inputLayoutCats,
        title = "下部の余白（持ち上げ高さ）",
        keywords = "位置 余白 下端 ジェスチャー 持ち上げ"
    )
    val showSideMargin = matchesItem(
        inputLayoutCats,
        title = "左右の余白（端ジェスチャー回避）",
        keywords = "位置 余白 左右 戻る ジェスチャー 幅"
    )
    val showHorizontalAlignment = matchesItem(
        inputLayoutCats,
        title = "横方向の配置（左右余白設定時）",
        keywords = "位置 左寄せ 中央 右寄せ 配置"
    )
    val showOneHandedMode = matchesItem(
        inputLayoutCats,
        title = "片手モード",
        subtitle = "キーボードを片側に寄せ、反対側のガターから全幅復帰・左右反転を行えます",
        keywords = "片手 左 右 ガター"
    )
    val showTouchOffset = matchesItem(
        inputLayoutCats,
        title = "タッチ位置オフセット補正",
        subtitle = "横方向オフセット (X) 縦方向オフセット (Y) キー押下開始時の判定位置のみを補正",
        keywords = "タッチ オフセット 補正 位置"
    )

    val showBasicSizeGroup = showKeyHeight || showSideColumnWeight || showFlickSensitivity ||
        showDeleteLongFlick || showSpaceSwipeStep
    val showPositionGroup = showBottomOffset || showSideMargin || showHorizontalAlignment || showOneHandedMode
    val showSizePositionCard = showBasicSizeGroup || showPositionGroup || showTouchOffset

    // --- 5. Gestures & English Typing matching ---
    val gestureEnglishItems = listOf(
        SwitchItemSpec(
            title = "スペースキー横スワイプでカーソル移動",
            subtitle = "変換前・待機中にスペースキーを左右へスワイプして文字カーソルを連続移動",
            checked = settings.spaceSwipeCursorEnabled,
            testTag = "switch_space_swipe_cursor",
            prefKey = "space_swipe_cursor",
            keywords = "スペース スワイプ カーソル ジェスチャー",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "ツールバーに音声入力切替ボタンを表示",
            subtitle = "マイクアイコンの1タップで端末の音声入力 IME サブタイプへ切替",
            checked = settings.showVoiceInputButton,
            testTag = "switch_show_voice_input",
            prefKey = "show_voice_input",
            keywords = "音声入力 マイク ツールバー",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "削除キー 左フリック（単語消去 / 全消去）",
            subtitle = "短フリックでカーソル前1単語、長フリックでカーソル前全消去",
            checked = settings.deleteKeyFlickLeft,
            testTag = "switch_delete_left",
            prefKey = "delete_left",
            keywords = "削除 左フリック 単語消去 全消去",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "削除キー 上フリック（後方消去 / 以降全消去）",
            subtitle = "短フリックでカーソル後1単語、長フリックでカーソル後全消去",
            checked = settings.deleteKeyFlickUp,
            testTag = "switch_delete_up",
            prefKey = "delete_up",
            keywords = "削除 上フリック 後方消去",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "削除キー 下フリック（Undo 復元）",
            subtitle = "直前に削除・全消去した文字列を復元",
            checked = settings.deleteKeyFlickDown,
            testTag = "switch_delete_down",
            prefKey = "delete_down",
            keywords = "削除 下フリック undo 復元 取り消し",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "英語入力の自動大文字化",
            subtitle = "ABC 配列で入力先頭や文末ピリオド後に自動で次の英字を大文字にします",
            checked = settings.englishAutoCapitalize,
            testTag = "switch_english_auto_cap",
            prefKey = "english_auto_cap",
            keywords = "英語 abc 自動大文字 大文字",
            categories = inputLayoutCats
        ),
        SwitchItemSpec(
            title = "英語スペース2連打で「. 」",
            subtitle = "ABC 配列で英単語直後に空白を2回続けて押すとピリオド＋空白に変換",
            checked = settings.englishDoubleSpacePeriod,
            testTag = "switch_english_double_space",
            prefKey = "english_double_space",
            keywords = "英語 abc ピリオド スペース 2連打",
            categories = inputLayoutCats
        )
    ).filter { matchesItem(it.categories, it.title, it.subtitle, it.keywords) }
    val showGestureEnglishCard = gestureEnglishItems.isNotEmpty()

    // --- 6. Conversion Engine & Learning matching ---
    val showCandidateRowInConversion = !isSearching &&
        selectedCategory == SettingsCategory.CONVERSION
    val conversionEngineItems = listOf(
        SwitchItemSpec(
            title = "ライブ変換",
            subtitle = "文字入力中に最有力候補をリアルタイム変換表示（Enter で確定、変換キーで次候補）",
            checked = settings.liveConversionEnabled,
            testTag = "switch_live_conversion",
            prefKey = "live_conversion",
            keywords = "ライブ変換 リアルタイム 変換",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "変換学習機能",
            subtitle = "選択した変換候補を端末内に記憶して順位を最適化",
            checked = settings.enableLearning,
            testTag = "switch_learning",
            prefKey = "learning",
            keywords = "学習 記憶 辞書 変換",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "次単語・文脈予測",
            subtitle = "確定後の前文脈・バイグラム学習から次に続く語句を候補バーに予測表示",
            checked = settings.nextWordPredictionEnabled,
            testTag = "switch_next_word_prediction",
            prefKey = "next_word_prediction",
            keywords = "予測 次単語 文脈 バイグラム",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "N-gram・文節境界・Zero-Query 予測強化",
            subtitle = "同梱の N-gram 統計、文節コスト、記号/助数詞 Zero-Query 予測を変換へ統合",
            checked = settings.ngramScoringEnabled,
            testTag = "switch_ngram_scoring",
            prefKey = "ngram_scoring",
            keywords = "ngram n-gram 文節 予測 統計",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "かな誤入力・濁点補正",
            subtitle = "隣接キー誤タップや濁点・半濁点抜けを補完して変換候補を提案",
            checked = settings.kanaTypoCorrectionEnabled,
            testTag = "switch_kana_typo_correction",
            prefKey = "kana_typo_correction",
            keywords = "誤入力 濁点 半濁点 補正 かな",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "英語 QWERTY スペル補正",
            subtitle = "ABC 配列で隣接キー誤入力や文字転置のスペル候補を自動提案",
            checked = settings.englishSpellCorrectionEnabled,
            testTag = "switch_english_spell_correction",
            prefKey = "english_spell_correction",
            keywords = "英語 スペル補正 qwerty abc",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "数式 [文字] / [TeX] 候補",
            subtitle = "sqrt(x^2), 25^2, 3/4 などを自動変換",
            checked = settings.showFormulaCandidates,
            testTag = "switch_formula",
            prefKey = "formula",
            keywords = "数式 tex latex sqrt 分数",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "四則演算電卓",
            subtitle = "125*4 や 2+3*4 などの計算結果を候補表示",
            checked = settings.showCalculationCandidates,
            prefKey = "calc",
            testTag = "switch_calc",
            keywords = "電卓 計算 四則演算",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "相対日付・時刻語彙候補",
            subtitle = "「きょう」「あした」「あす」「いま」等から和暦・日付・時刻候補を生成",
            checked = settings.showDateEraCandidates,
            testTag = "switch_date",
            prefKey = "date",
            keywords = "日付 時刻 和暦 元号 令和 きょう あした いま",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "かな読み・数字の日付・時刻変換",
            subtitle = "1〜4文字のかなや1〜4・6〜8桁の数字から月・日・時・分・半・西暦日付を生成（例：な→5月/5時/5分、930→9時半、20260512）",
            checked = settings.showKanaDateTimeCandidates,
            testTag = "switch_kana_datetime",
            prefKey = "kana_datetime",
            keywords = "日付 時刻 かな 数字 半 2桁 西暦 令和 元号 20260512 月 日 時 分",
            categories = conversionCats
        ),
        SwitchItemSpec(
            title = "絵文字・顔文字・ことわざ候補",
            subtitle = "分類辞書による関連シンボル提案",
            checked = settings.enableEmojiAndKaomoji,
            testTag = "switch_emoji",
            prefKey = "emoji",
            keywords = "絵文字 顔文字 ことわざ シンボル 辞書",
            categories = conversionCats
        )
    ).filter { matchesItem(it.categories, it.title, it.subtitle, it.keywords) }
    val showConversionCard = showCandidateRowInConversion || conversionEngineItems.isNotEmpty()

    val matchingCategoryGroups = CategoryDictionaryCatalog.ALL_GROUPS.filter { group ->
        matchesItem(
            categories = conversionCats,
            title = group.title,
            subtitle = group.description,
            keywords = "分類辞書 辞書 固有名詞 ${group.id} ${group.title} ${group.description}"
        )
    }
    val showCategoryDictCard = matchingCategoryGroups.isNotEmpty() || matchesItem(
        categories = conversionCats,
        title = "分類辞書",
        subtitle = "住所・地名・駅名・人名・施設・専門用語などの同梱辞書",
        keywords = "分類辞書 住所 地名 駅 人名 施設 組織 路線 製品 医療 専門用語 作品 キャラクター"
    )

    // --- 7. Privacy & Sensitive Data Controls matching ---
    val privacyItems = listOf(
        SwitchItemSpec(
            title = "コピーの自動クリップボード履歴保存",
            subtitle = "他アプリでコピーしたテキストを自動保存（初期値 OFF / パスワード等の機密クリップは除外）",
            checked = settings.autoClipboardCaptureEnabled,
            testTag = "switch_auto_clipboard_capture",
            prefKey = "auto_clipboard_capture",
            keywords = "クリップボード コピー 履歴 自動保存 プライバシー 機密",
            categories = privacyDataCats
        ),
        SwitchItemSpec(
            title = "定型文のパスワードをデフォルトで表示",
            subtitle = "OFF で「••••••••」マスク表示（定型文一覧の目アイコンで個別に表示切替可）",
            checked = settings.showTemplatePasswordsByDefault,
            testTag = "switch_show_template_passwords",
            prefKey = "show_template_passwords",
            keywords = "パスワード 定型文 マスク プライバシー 機密 表示",
            categories = privacyDataCats
        )
    ).filter { matchesItem(it.categories, it.title, it.subtitle, it.keywords) }
    val showPrivacyCard = privacyItems.isNotEmpty()

    // --- 8. Backup & Restore matching ---
    val showBackupCard = matchesItem(
        privacyDataCats,
        title = "全体バックアップと復元",
        subtitle = "ユーザー辞書・定型文・学習データ・候補順序・カスタム配列・設定",
        keywords = "バックアップ 復元 エクスポート インポート 暗号化 パスワード"
    )

    // --- 9. App Info & Open-Source Licenses matching ---
    val showAppInfoCard = matchesItem(
        privacyDataCats,
        title = "アプリ情報・ライセンス",
        subtitle = "Sumire v${BuildConfig.VERSION_NAME} オフライン Keystore AES-256-GCM",
        keywords = "ライセンス オープンソース バージョン 情報 internet 権限 プライバシー"
    )

    val anyVisible = showThemeCard || showDisplayFeedbackCard || showModeCard ||
        showSizePositionCard || showGestureEnglishCard || showConversionCard ||
        showCategoryDictCard || showPrivacyCard || showBackupCard || showAppInfoCard

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky header: title, search input, category filter chips
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("設定", style = MaterialTheme.typography.headlineSmall)

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("設定を検索（例: 半, 20260512, 花びら, パスワード）") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "検索をクリア")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )

                ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surface) {
                    SettingsCategory.entries.forEach { category ->
                        FilterChip(
                            selected = !isSearching && selectedCategory == category,
                            onClick = {
                                searchQuery = ""
                                selectedCategory = category
                            },
                            label = { Text(category.label) },
                            modifier = Modifier.testTag("settings_category_${category.name}")
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        // Scrollable settings body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!anyVisible) {
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("該当する設定が見つかりません", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "「$searchQuery」に一致する項目はありませんでした。別のキーワードで検索するか、検索をクリアしてください。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                searchQuery = ""
                                selectedCategory = SettingsCategory.ALL
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("検索をクリア")
                        }
                    }
                }
            }

            // 1. Theme Presets (Appearance)
            if (showThemeCard) {
                SettingSectionCard(
                    icon = Icons.Default.Palette,
                    title = "キーボードスキン・テーマ"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visiblePresets.forEach { preset ->
                            val palette = paletteForPreset(preset, systemDark, settings.customThemeProfile)
                            val selected = settings.themePreset == preset
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { updateDraft { it.copy(themePreset = preset) } }
                                    .testTag("theme_preset_${preset.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dotBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(palette.background).border(1.dp, dotBorder, CircleShape))
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(palette.keyBg).border(1.dp, dotBorder, CircleShape))
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(palette.accentBg).border(1.dp, dotBorder, CircleShape))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.japaneseName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "選択中のテーマ",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCustomThemeEditor) {
                        CustomThemeProfileEditor(
                            profile = settings.customThemeProfile,
                            palette = paletteForPreset(
                                preset = SumireThemePreset.CUSTOM,
                                isSystemDark = systemDark,
                                customProfile = settings.customThemeProfile
                            ),
                            sideColumnWeight = settings.tenKeySideColumnWeight,
                            keyHeightDp = settings.keyHeightDp,
                            onEditSlot = { slot -> editingColorSlot = slot },
                            onReset = {
                                updateDraft { it.copy(customThemeProfile = CustomThemeProfile.DEFAULT) }
                            }
                        )
                    }
                }
            }

            // 2. Display & Feedback (Appearance)
            if (showDisplayFeedbackCard) {
                SettingSectionCard(
                    icon = Icons.Default.Visibility,
                    title = "表示ガイド・候補欄・フィードバック"
                ) {
                    if (displayGuideItems.isNotEmpty()) {
                        SettingSubheader("表示・ガイド")
                        displayGuideItems.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            SettingSwitchRow(
                                title = item.title,
                                subtitle = item.subtitle,
                                checked = item.checked,
                                testTag = item.testTag,
                                onCheckedChange = { checked ->
                                    updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                                }
                            )
                        }
                    }
                    if (feedbackItems.isNotEmpty()) {
                        if (displayGuideItems.isNotEmpty()) HorizontalDivider()
                        SettingSubheader("フィードバック")
                        feedbackItems.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            SettingSwitchRow(
                                title = item.title,
                                subtitle = item.subtitle,
                                checked = item.checked,
                                testTag = item.testTag,
                                onCheckedChange = { checked ->
                                    updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                                }
                            )
                        }
                    }
                }
            }

            // 3. Input Mode & Layout Behavior
            if (showModeCard) {
                SettingSectionCard(
                    icon = Icons.Default.Keyboard,
                    title = "入力モードと配列の挙動"
                ) {
                    if (showEnabledModes) {
                        SettingSubheader("使用する入力モード（最低1つ有効）")
                        KeyboardInputMode.entries.forEach { mode ->
                            val isEnabled = mode in settings.enabledModes
                            val canToggleOff = InputModeManager.canDisableMode(settings.enabledModes, mode)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .toggleable(
                                        value = isEnabled,
                                        enabled = !isEnabled || canToggleOff,
                                        role = Role.Switch,
                                        onValueChange = { checked ->
                                            updateDraft { cur ->
                                                val updatedModes = InputModeManager.setModeEnabled(cur.enabledModes, mode, checked)
                                                val safeDefault = InputModeManager.resolveValidMode(cur.defaultMode, updatedModes)
                                                cur.copy(enabledModes = updatedModes, defaultMode = safeDefault)
                                            }
                                        }
                                    )
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${mode.label}（${mode.shortLabel}）",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    if (isEnabled && !canToggleOff) {
                                        Text(
                                            text = "最低1つのモードを有効にする必要があります",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = isEnabled,
                                    enabled = !isEnabled || canToggleOff,
                                    onCheckedChange = null,
                                    modifier = Modifier.testTag("switch_enabled_mode_${mode.name}")
                                )
                            }
                        }
                    }

                    if (showDefaultMode) {
                        if (showEnabledModes) HorizontalDivider()
                        SettingSubheader("起動時のデフォルト入力モード")
                        ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            KeyboardInputMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.defaultMode == mode,
                                    enabled = mode in settings.enabledModes,
                                    onClick = {
                                        updateDraft { cur ->
                                            if (mode in cur.enabledModes) cur.copy(defaultMode = mode) else cur
                                        }
                                    },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("default_mode_chip_${mode.name}")
                                )
                            }
                        }
                    }

                    if (showTenKeyStyle) {
                        SettingSubheader("かな入力方式（12キー文字キー）")
                        ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            TenKeyInputStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.tenKeyInputStyle == style,
                                    onClick = { updateDraft { it.copy(tenKeyInputStyle = style) } },
                                    label = { Text(style.label) },
                                    modifier = Modifier.testTag("tenkey_input_style_${style.name}")
                                )
                            }
                        }
                        Text(
                            text = when (settings.tenKeyInputStyle) {
                                TenKeyInputStyle.STANDARD_FIVE_WAY ->
                                    "従来の5方向フリック入力を使用します（連続タップでも同じ行の先頭文字を追加）"
                                TenKeyInputStyle.TOGGLE_AND_FLICK ->
                                    "フリックに加えて、同じキーの連続タップ（あ→い→う→え→お）でも入力できます。「→」で次文字へ送れます"
                                TenKeyInputStyle.PETAL_RADIAL ->
                                    "上5方向の花びら＋下の修飾扇形（゛゜小）で1ストローク濁点・半濁点・小文字入力を行います"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showTenKeyLeftKey) {
                        SettingSubheader("テンキー左キー（2行目）")
                        ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            TenKeyLeftKeyAction.entries.forEach { action ->
                                FilterChip(
                                    selected = settings.tenKeyLeftKeyAction == action,
                                    onClick = { updateDraft { it.copy(tenKeyLeftKeyAction = action) } },
                                    label = { Text(action.label) },
                                    modifier = Modifier.testTag("tenkey_left_key_${action.name}")
                                )
                            }
                        }
                        Text(
                            text = if (settings.tenKeyLeftKeyAction == TenKeyLeftKeyAction.NUMBER_PAD) {
                                "「123」タップで即座に数字専用キーボードへ切り替え、1タップで元の配列へ戻れます（キーボード切替ボタン長押しでアプリ設定へ移動）"
                            } else {
                                "従来通り「かな」キーから入力モードを循環切り替えします（長押しでアプリ設定へ移動）"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasAdvancedModeMatches) {
                        if (hasPrimaryModeMatches) HorizontalDivider()
                        TextButton(
                            onClick = { advancedModeExpanded = !effectiveAdvancedExpanded },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (effectiveAdvancedExpanded) "詳細設定を閉じる" else "詳細設定を表示（カタカナ切替・QWERTY・全角）",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (effectiveAdvancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = effectiveAdvancedExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (showKanaKatakanaSwitch) {
                                    SettingSubheader("かな入力中の切替ボタン（カタカナ変換）")
                                    ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        KanaKatakanaSwitchMode.entries.forEach { kMode ->
                                            FilterChip(
                                                selected = settings.kanaKatakanaSwitchMode == kMode,
                                                onClick = { updateDraft { it.copy(kanaKatakanaSwitchMode = kMode) } },
                                                label = { Text(kMode.label) },
                                                modifier = Modifier.testTag("kana_katakana_switch_mode_${kMode.name}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = when (settings.kanaKatakanaSwitchMode) {
                                            KanaKatakanaSwitchMode.CYCLE_FULL_HALF ->
                                                "かな入力〜変換確定前は「カナ」キーになり、タップで 全角カナ → 半角ｶﾅ → ひらがな を順番に切り替えます"
                                            KanaKatakanaSwitchMode.FULL_WIDTH ->
                                                "かな入力〜変換確定前は「カナ」キーになり、タップで全角カタカナとひらがなを切り替えます"
                                            KanaKatakanaSwitchMode.HALF_WIDTH ->
                                                "かな入力〜変換確定前は「ｶﾅ」キーになり、タップで半角カタカナとひらがなを切り替えます"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (showAbcOffRomaji) {
                                    SettingSubheader("ABC配列の切替ボタン（ローマ字オフ時）")
                                    ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        QwertyAbcOffRomajiBehavior.entries.forEach { behavior ->
                                            FilterChip(
                                                selected = settings.qwertyAbcOffRomajiBehavior == behavior,
                                                onClick = { updateDraft { it.copy(qwertyAbcOffRomajiBehavior = behavior) } },
                                                label = { Text(behavior.label) },
                                                modifier = Modifier.testTag("qwerty_abc_off_romaji_${behavior.name}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = when (settings.qwertyAbcOffRomajiBehavior) {
                                            QwertyAbcOffRomajiBehavior.HIDE ->
                                                "使用する入力モードでローマ字がオフのとき、ABC上の切替ボタンを非表示にします"
                                            QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI ->
                                                "ローマ字が通常循環オフでも、ABC上の「ローマ」ボタンからローマ字入力へ切り替えられます"
                                            QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA ->
                                                "ローマ字がオフのとき、ABC上のボタンから「かな」（または有効な別配列）へ1タップで戻れます"
                                        } + if (KeyboardInputMode.QWERTY_ROMAJI in settings.enabledModes) {
                                            "（※現在はローマ字がオンのため「ローマ ↔ ABC」で動作中）"
                                        } else {
                                            ""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (showQwertyFlickUp) {
                                    SettingSubheader("QWERTY 上フリック入力")
                                    ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        QwertyFlickUpMode.entries.forEach { flickUpMode ->
                                            FilterChip(
                                                selected = settings.qwertyFlickUpMode == flickUpMode,
                                                onClick = { updateDraft { it.copy(qwertyFlickUpMode = flickUpMode) } },
                                                label = { Text(flickUpMode.label) },
                                                modifier = Modifier.testTag("qwerty_flick_up_mode_${flickUpMode.name}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = when (settings.qwertyFlickUpMode) {
                                            QwertyFlickUpMode.DIGIT_AND_SYMBOL ->
                                                "文字キーを上にフリックすると数字（q〜p→1〜0）や記号（a〜m→@#\$_&-+()*\"':;!?）を素早く入力します"
                                            QwertyFlickUpMode.UPPERCASE ->
                                                "英字キーを上にフリックすると1タップで大文字を入力します"
                                            QwertyFlickUpMode.OFF ->
                                                "QWERTY キーの上フリック補助を無効にします"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (advancedModeSwitches.isNotEmpty()) {
                                    HorizontalDivider()
                                    advancedModeSwitches.forEachIndexed { index, item ->
                                        if (index > 0) HorizontalDivider()
                                        SettingSwitchRow(
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            checked = item.checked,
                                            testTag = item.testTag,
                                            onCheckedChange = { checked ->
                                                updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Size, Position & Sensitivity
            if (showSizePositionCard) {
                SettingSectionCard(
                    icon = Icons.Default.Tune,
                    title = "サイズ・位置・感度"
                ) {
                    if (showKeyHeight || showSideColumnWeight || showPositionGroup) {
                        KeyboardGeometryPreview(
                            bottomOffsetDp = settings.keyboardBottomOffsetDp,
                            sideMarginDp = settings.keyboardSideMarginDp,
                            alignment = settings.keyboardHorizontalAlignment,
                            sideColumnWeight = settings.tenKeySideColumnWeight,
                            keyHeightDp = settings.keyHeightDp,
                            palette = activePalette
                        )
                    }

                    if (showBasicSizeGroup) {
                        SettingSubheader("キーサイズと感度")
                        if (showKeyHeight) {
                            SettingSliderRow(
                                title = "キーの高さ",
                                value = settings.keyHeightDp,
                                defaultValue = 52f,
                                valueRange = 40f..68f,
                                valueLabel = "${settings.keyHeightDp.roundToInt()} dp",
                                sliderTestTag = "key_height_slider",
                                onValueChange = { h -> updateDraft { it.copy(keyHeightDp = h.coerceIn(40f, 68f)) } }
                            )
                        }
                        if (showSideColumnWeight) {
                            SettingSliderRow(
                                title = "左右列のボタン幅（均等）",
                                subtitle = "左列（123・記・絵等）と右列（削除・改行等）を同じ幅で調整",
                                value = settings.tenKeySideColumnWeight,
                                defaultValue = 0.90f,
                                valueRange = 0.65f..1.30f,
                                steps = 12,
                                valueLabel = String.format(Locale.US, "%.2fx", settings.tenKeySideColumnWeight),
                                sliderTestTag = "tenkey_side_column_weight_slider",
                                resetTestTag = "reset_side_column_weight_button",
                                onValueChange = {
                                    val stepped = (it * 20f).roundToInt() / 20f
                                    updateDraft { cur -> cur.copy(tenKeySideColumnWeight = stepped.coerceIn(0.65f, 1.30f)) }
                                }
                            )
                        }
                        if (showFlickSensitivity) {
                            SettingSliderRow(
                                title = "フリック判定感度（しきい値）",
                                value = settings.flickSensitivityDp,
                                defaultValue = 30f,
                                valueRange = 18f..52f,
                                valueLabel = "${settings.flickSensitivityDp.roundToInt()} dp",
                                sliderTestTag = "flick_sensitivity_slider",
                                onValueChange = { s -> updateDraft { it.copy(flickSensitivityDp = s.coerceIn(18f, 52f)) } }
                            )
                        }
                        if (showDeleteLongFlick) {
                            SettingSliderRow(
                                title = "削除キー長フリック追加距離",
                                value = settings.deleteKeyLongFlickExtraDp,
                                defaultValue = 48f,
                                valueRange = 24f..96f,
                                valueLabel = "${settings.deleteKeyLongFlickExtraDp.roundToInt()} dp",
                                sliderTestTag = "delete_long_flick_extra_slider",
                                onValueChange = { d -> updateDraft { it.copy(deleteKeyLongFlickExtraDp = d.coerceIn(24f, 96f)) } }
                            )
                        }
                        if (showSpaceSwipeStep) {
                            SettingSliderRow(
                                title = "スペース横スワイプ移動感度（1文字あたり）",
                                value = settings.spaceSwipeStepDp,
                                defaultValue = 14f,
                                valueRange = 8f..32f,
                                valueLabel = "${settings.spaceSwipeStepDp.roundToInt()} dp",
                                sliderTestTag = "space_swipe_step_slider",
                                onValueChange = { s -> updateDraft { it.copy(spaceSwipeStepDp = s.coerceIn(8f, 32f)) } }
                            )
                        }
                    }

                    if (showPositionGroup) {
                        if (showBasicSizeGroup) HorizontalDivider()
                        val isDefaultPosition =
                            settings.keyboardBottomOffsetDp == KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP &&
                                settings.keyboardSideMarginDp == KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP &&
                                settings.keyboardHorizontalAlignment == KeyboardHorizontalAlignment.CENTER

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SettingSubheader("キーボード位置・余白（ジェスチャー対策）")
                                Text(
                                    text = "下端ジェスチャーや画面端の戻るジェスチャーとの誤爆を防ぎます",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    updateDraft {
                                        it.copy(
                                            keyboardBottomOffsetDp = KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP,
                                            keyboardSideMarginDp = KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP,
                                            keyboardHorizontalAlignment = KeyboardHorizontalAlignment.CENTER,
                                            oneHandedMode = OneHandedMode.OFF
                                        )
                                    }
                                },
                                enabled = !isDefaultPosition,
                                modifier = Modifier.testTag("reset_keyboard_position_button")
                            ) {
                                Text("標準に戻す")
                            }
                        }

                        if (showBottomOffset) {
                            SettingSliderRow(
                                title = "下部の余白（持ち上げ高さ）",
                                value = settings.keyboardBottomOffsetDp,
                                defaultValue = KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP,
                                valueRange = KeyboardPositionSpec.MIN_BOTTOM_OFFSET_DP..KeyboardPositionSpec.MAX_BOTTOM_OFFSET_DP,
                                steps = 39,
                                valueLabel = "${settings.keyboardBottomOffsetDp.roundToInt()} dp",
                                sliderTestTag = "keyboard_bottom_offset_slider",
                                onValueChange = {
                                    val stepped = KeyboardPositionSpec.clampBottomOffsetDp((it / 2f).roundToInt() * 2f)
                                    updateDraft { cur -> cur.copy(keyboardBottomOffsetDp = stepped) }
                                }
                            )
                        }
                        if (showSideMargin) {
                            SettingSliderRow(
                                title = "左右の余白（端ジェスチャー回避）",
                                value = settings.keyboardSideMarginDp,
                                defaultValue = KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP,
                                valueRange = KeyboardPositionSpec.MIN_SIDE_MARGIN_DP..KeyboardPositionSpec.MAX_SIDE_MARGIN_DP,
                                steps = 19,
                                valueLabel = "${settings.keyboardSideMarginDp.roundToInt()} dp",
                                sliderTestTag = "keyboard_side_margin_slider",
                                onValueChange = {
                                    val stepped = KeyboardPositionSpec.clampSideMarginDp((it / 2f).roundToInt() * 2f)
                                    updateDraft { cur -> cur.copy(keyboardSideMarginDp = stepped) }
                                }
                            )
                        }
                        if (showHorizontalAlignment) {
                            SettingSubheader("横方向の配置（左右余白設定時）")
                            ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                KeyboardHorizontalAlignment.entries.forEach { alignment ->
                                    FilterChip(
                                        selected = settings.keyboardHorizontalAlignment == alignment,
                                        onClick = { updateDraft { it.copy(keyboardHorizontalAlignment = alignment) } },
                                        label = { Text(alignment.label) },
                                        modifier = Modifier.testTag("keyboard_alignment_${alignment.name}")
                                    )
                                }
                            }
                        }
                        if (showOneHandedMode) {
                            SettingSubheader("片手モード")
                            ScrollableChipRow(fadeColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                OneHandedMode.entries.forEach { oneHanded ->
                                    FilterChip(
                                        selected = settings.oneHandedMode == oneHanded,
                                        onClick = { updateDraft { it.copy(oneHandedMode = oneHanded) } },
                                        label = { Text(oneHanded.label) },
                                        modifier = Modifier.testTag("one_handed_mode_${oneHanded.name}")
                                    )
                                }
                            }
                            Text(
                                text = "キーボードを片側に寄せ、反対側のガターから全幅復帰・左右反転を行えます（ツールバーのアイコンからも切替可能）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showTouchOffset) {
                        if (showBasicSizeGroup || showPositionGroup) HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SettingSubheader("タッチ位置オフセット補正")
                                Text(
                                    text = "キー押下開始時の判定位置のみを補正（フリック判定距離には非干渉）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    updateDraft {
                                        it.copy(
                                            touchOffsetXDp = TouchOffsetResolver.DEFAULT_OFFSET_DP,
                                            touchOffsetYDp = TouchOffsetResolver.DEFAULT_OFFSET_DP
                                        )
                                    }
                                },
                                enabled = settings.touchOffsetXDp != 0f || settings.touchOffsetYDp != 0f,
                                modifier = Modifier.testTag("reset_touch_offset_button")
                            ) {
                                Text("0 dp にリセット")
                            }
                        }
                        val xInt = settings.touchOffsetXDp.roundToInt()
                        SettingSliderRow(
                            title = "横方向オフセット (X)",
                            value = settings.touchOffsetXDp,
                            defaultValue = 0f,
                            valueRange = -12f..12f,
                            steps = 23,
                            valueLabel = if (xInt > 0) "+${xInt} dp" else "${xInt} dp",
                            sliderTestTag = "touch_offset_x_slider",
                            onValueChange = { x ->
                                updateDraft { it.copy(touchOffsetXDp = TouchOffsetResolver.clampOffsetDp(x.roundToInt().toFloat())) }
                            }
                        )
                        val yInt = settings.touchOffsetYDp.roundToInt()
                        SettingSliderRow(
                            title = "縦方向オフセット (Y)",
                            value = settings.touchOffsetYDp,
                            defaultValue = 0f,
                            valueRange = -12f..12f,
                            steps = 23,
                            valueLabel = if (yInt > 0) "+${yInt} dp" else "${yInt} dp",
                            sliderTestTag = "touch_offset_y_slider",
                            onValueChange = { y ->
                                updateDraft { it.copy(touchOffsetYDp = TouchOffsetResolver.clampOffsetDp(y.roundToInt().toFloat())) }
                            }
                        )
                    }
                }
            }

            // 5. Gestures & English Typing
            if (showGestureEnglishCard) {
                SettingSectionCard(
                    icon = Icons.Default.Gesture,
                    title = "操作・ジェスチャ・英語入力"
                ) {
                    gestureEnglishItems.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider()
                        SettingSwitchRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            checked = item.checked,
                            testTag = item.testTag,
                            onCheckedChange = { checked ->
                                updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                            }
                        )
                    }
                }
            }

            // 6. Conversion Engine & Learning
            if (showConversionCard) {
                SettingSectionCard(
                    icon = Icons.Default.Psychology,
                    title = "変換エンジン・学習・候補生成"
                ) {
                    if (showCandidateRowInConversion) {
                        SettingSubheader("候補欄の表示")
                        SettingSwitchRow(
                            title = "変換候補欄を2段で表示",
                            subtitle = "候補を2行で並べて表示（下フリックで全画面拡張も利用できます）",
                            checked = settings.candidateBarTwoRows,
                            testTag = "switch_candidate_two_rows",
                            onCheckedChange = { checked ->
                                updateDraft { it.copy(candidateBarTwoRows = checked) }
                            }
                        )
                        if (conversionEngineItems.isNotEmpty()) HorizontalDivider()
                    }
                    if (conversionEngineItems.isNotEmpty()) {
                        if (showCandidateRowInConversion) SettingSubheader("変換・辞書・候補生成")
                        conversionEngineItems.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            SettingSwitchRow(
                                title = item.title,
                                subtitle = item.subtitle,
                                checked = item.checked,
                                testTag = item.testTag,
                                onCheckedChange = { checked ->
                                    updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                                }
                            )
                        }
                    }
                }
            }

            // 6.5 Bundled Category Dictionaries
            if (showCategoryDictCard) {
                val enabledCategoryIds = settings.enabledCategoryDictionaries
                val enabledCount = enabledCategoryIds.size
                val totalGroups = CategoryDictionaryCatalog.ALL_GROUPS.size
                val enabledLeaves = CategoryDictionaryCatalog.totalLeafCount(enabledCategoryIds)
                val enabledSizeText = String.format(
                    Locale.JAPAN,
                    "%.1f",
                    CategoryDictionaryCatalog.totalSizeMb(enabledCategoryIds)
                )
                val totalLeaves = CategoryDictionaryCatalog.totalLeafCount(CategoryDictionaryCatalog.ALL_IDS)
                val isExpanded = isSearching ||
                    selectedCategory == SettingsCategory.CONVERSION ||
                    categoryDictExpanded
                SettingSectionCard(
                    icon = Icons.Default.Tune,
                    title = "分類辞書（同梱）",
                    subtitle = "$enabledCount / $totalGroups 有効（${enabledLeaves}/${totalLeaves}辞書・約${enabledSizeText}MB）"
                ) {
                    Text(
                        text = "必要な分類だけをバックグラウンドで読み込みます。OFF にした分類はメモリから解放され、通常変換より少し控えめな順位で候補に表示されます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (loadingCategoryIds.isNotEmpty()) {
                        Text(
                            text = "読み込み中: ${loadingCategoryIds.size}分類…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("category_dict_loading_label")
                        )
                    } else if (loadedCategoryIds.isNotEmpty()) {
                        Text(
                            text = "メモリ読込済: ${loadedCategoryIds.size}分類",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                updateDraft {
                                    it.copy(enabledCategoryDictionaries = CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("category_dict_preset_basic")
                        ) {
                            Text("基本のみ", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                updateDraft {
                                    it.copy(enabledCategoryDictionaries = CategoryDictionaryCatalog.ALL_IDS)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("category_dict_preset_all_on")
                        ) {
                            Text("すべてON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                updateDraft {
                                    it.copy(enabledCategoryDictionaries = emptySet())
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("category_dict_preset_all_off")
                        ) {
                            Text("すべてOFF", maxLines = 1)
                        }
                    }
                    if (!isSearching && selectedCategory != SettingsCategory.CONVERSION) {
                        TextButton(
                            onClick = { categoryDictExpanded = !categoryDictExpanded },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("category_dict_expand_toggle")
                        ) {
                            Text(if (categoryDictExpanded) "分類一覧を閉じる" else "分類一覧を表示（${totalGroups}件）")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (categoryDictExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        val groupsToShow = if (matchingCategoryGroups.isNotEmpty()) {
                            matchingCategoryGroups
                        } else {
                            CategoryDictionaryCatalog.ALL_GROUPS
                        }
                        Column {
                            groupsToShow.forEachIndexed { index, group ->
                                if (index > 0) HorizontalDivider()
                                val sizeText = String.format(Locale.JAPAN, "%.1f", group.approxSizeMb)
                                val statusSuffix = when {
                                    group.id in loadingCategoryIds -> "・読込中…"
                                    group.id in loadedCategoryIds -> "・読込済"
                                    else -> ""
                                }
                                SettingSwitchRow(
                                    title = group.title,
                                    subtitle = "${group.description}（${group.assetDirs.size}辞書・約${sizeText}MB$statusSuffix）",
                                    checked = group.id in enabledCategoryIds,
                                    testTag = "category_dict_switch_${group.id}",
                                    onCheckedChange = { checked ->
                                        updateDraft { current ->
                                            val next = if (checked) {
                                                current.enabledCategoryDictionaries + group.id
                                            } else {
                                                current.enabledCategoryDictionaries - group.id
                                            }
                                            current.copy(enabledCategoryDictionaries = next)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 7. Privacy & Sensitive Data Controls
            if (showPrivacyCard) {
                SettingSectionCard(
                    icon = Icons.Default.Lock,
                    title = "プライバシー・機密設定"
                ) {
                    privacyItems.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider()
                        SettingSwitchRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            checked = item.checked,
                            testTag = item.testTag,
                            onCheckedChange = { checked ->
                                updateDraft { applyBooleanSettingToDraft(it, item.prefKey, checked) }
                            }
                        )
                    }
                }
            }

            // 8. Full App Backup & Restore (stacked full-width buttons to prevent cramped labels)
            if (showBackupCard) {
                SettingSectionCard(
                    icon = Icons.Default.Backup,
                    title = "全体バックアップと復元"
                ) {
                    Text(
                        text = "ユーザー辞書・定型文・学習データ・候補順序・カスタム配列・設定を保存します。パスワード等の定型文も含める場合は「暗号化保存」を選択できます。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showExportChoiceDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("full_backup_export_button")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("バックアップ保存")
                        }
                        OutlinedButton(
                            onClick = { fullBackupImportLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("full_backup_restore_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ファイルから復元")
                        }
                    }
                }
            }

            // 9. App Info & Open-Source Licenses (distinct from Privacy controls)
            if (showAppInfoCard) {
                SettingSectionCard(
                    icon = Icons.Default.Info,
                    title = "アプリ情報・ライセンス",
                    subtitle = "Sumire v${BuildConfig.VERSION_NAME}"
                ) {
                    Text(
                        text = "Sumire は INTERNET 権限を一切宣言していません。すべての漢字変換、学習履歴、クリップボード履歴、ユーザー辞書はお使いの端末内のみで完結します。パスワード欄や非学習フラグ付き入力欄では学習とクリップボード自動保存を自動停止し、機密定型文は Android Keystore（AES-256-GCM）で暗号化保存されます。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showLicensesDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_licenses_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("オープンソースライセンスを表示")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        // Sticky save / discard bar so changes only persist when explicitly saved
        SettingsSaveBar(
            hasUnsavedChanges = hasUnsavedChanges,
            onDiscard = { discardDraft() },
            onSave = { saveDraft() }
        )
    }

    if (showUnsavedDialog) {
        UnsavedSettingsDialog(
            onSaveAndClose = {
                val fromExternal = pendingExitFromExternal
                val fromBack = pendingExitFromBack
                showUnsavedDialog = false
                pendingExitFromExternal = false
                pendingExitFromBack = false
                saveDraft()
                when {
                    fromExternal -> onExternalExitConfirmed()
                    fromBack -> onBackConfirmed()
                }
            },
            onDiscardAndClose = {
                val fromExternal = pendingExitFromExternal
                val fromBack = pendingExitFromBack
                showUnsavedDialog = false
                pendingExitFromExternal = false
                pendingExitFromBack = false
                discardDraft()
                when {
                    fromExternal -> onExternalExitConfirmed()
                    fromBack -> onBackConfirmed()
                }
            },
            onCancel = {
                val fromExternal = pendingExitFromExternal
                showUnsavedDialog = false
                pendingExitFromExternal = false
                pendingExitFromBack = false
                if (fromExternal) onExternalExitCancelled()
            }
        )
    }

    if (showLicensesDialog) {
        OpenSourceLicensesDialog(onDismiss = { showLicensesDialog = false })
    }

    val activeSlot = editingColorSlot
    if (activeSlot != null) {
        CustomColorPickerDialog(
            slot = activeSlot,
            initialArgb = settings.customThemeProfile.colorFor(activeSlot),
            onDismiss = { editingColorSlot = null },
            onApply = { argb ->
                val normalized = CustomThemePaletteBuilder.opaqueArgb(argb)
                updateDraft { cur ->
                    val updatedProfile = when (activeSlot) {
                        CustomThemeColorSlot.BACKGROUND -> cur.customThemeProfile.copy(backgroundArgb = normalized)
                        CustomThemeColorSlot.KEY -> cur.customThemeProfile.copy(keyArgb = normalized)
                        CustomThemeColorSlot.ACCENT -> cur.customThemeProfile.copy(accentArgb = normalized)
                    }
                    cur.copy(
                        themePreset = SumireThemePreset.CUSTOM,
                        customThemeProfile = updatedProfile
                    )
                }
                editingColorSlot = null
            }
        )
    }

    if (showExportChoiceDialog) {
        ExportModeChoiceDialog(
            title = "バックアップのエクスポート方式",
            plaintextLabel = "通常保存（パスワード除外）",
            encryptedLabel = "暗号化保存（パスワード含む）",
            onSelectPlaintext = {
                showExportChoiceDialog = false
                fullBackupExportLauncher.launch("sumire-full-backup.json")
            },
            onSelectEncrypted = {
                showExportChoiceDialog = false
                showEncryptPassphraseDialog = true
            },
            onDismiss = { showExportChoiceDialog = false }
        )
    }

    if (showEncryptPassphraseDialog) {
        PassphrasePromptDialog(
            title = "バックアップ暗号化パスフレーズ",
            description = "復元時にこのパスフレーズが必要です。忘れると復号できません。",
            requireConfirmation = true,
            confirmButtonLabel = "保存先を選択",
            onConfirm = { pass ->
                showEncryptPassphraseDialog = false
                pendingEncryptPassphrase = pass
                fullBackupEncryptedExportLauncher.launch("sumire-full-backup-encrypted.json")
            },
            onDismiss = { showEncryptPassphraseDialog = false }
        )
    }

    val encryptedRestoreRaw = pendingEncryptedRestoreRaw
    if (encryptedRestoreRaw != null) {
        PassphrasePromptDialog(
            title = "暗号化バックアップの復号",
            description = "バックアップ作成時に設定したパスフレーズを入力してください。",
            requireConfirmation = false,
            confirmButtonLabel = "復号して次へ",
            onConfirm = { pass ->
                pendingEncryptedRestoreRaw = null
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.Default) {
                            EncryptedBackupCodec.decrypt(
                                rawEnvelope = encryptedRestoreRaw,
                                passphrase = pass,
                                expectedKind = EncryptedBackupCodec.KIND_FULL_BACKUP
                            )
                        }
                    }.onSuccess { decryptedJson ->
                        pendingRestoreRawJson = decryptedJson
                    }.onFailure {
                        Toast.makeText(context, "復号に失敗しました。パスフレーズを確認してください", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = { pendingEncryptedRestoreRaw = null }
        )
    }

    val restorePayload = pendingRestoreRawJson
    if (restorePayload != null) {
        RestoreModeChoiceDialog(
            onMerge = {
                pendingRestoreRawJson = null
                scope.launch {
                    val report = runCatching {
                        viewModel.repository.importFullBackupJson(
                            raw = restorePayload,
                            overwriteExisting = false,
                            preferences = viewModel.preferences
                        )
                    }.getOrNull()
                    val msg = if (report != null) {
                        hasUnsavedChanges = false
                        "マージ復元完了: 辞書${report.userWordsCount}件 / 定型文${report.templatesCount}件 / 学習${report.learnedWordsCount}件"
                    } else {
                        "バックアップファイルの形式が正しくありません"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onOverwrite = {
                pendingRestoreRawJson = null
                scope.launch {
                    val report = runCatching {
                        viewModel.repository.importFullBackupJson(
                            raw = restorePayload,
                            overwriteExisting = true,
                            preferences = viewModel.preferences
                        )
                    }.getOrNull()
                    val msg = if (report != null) {
                        hasUnsavedChanges = false
                        "上書き復元完了: 辞書${report.userWordsCount}件 / 定型文${report.templatesCount}件 / 学習${report.learnedWordsCount}件"
                    } else {
                        "バックアップファイルの形式が正しくありません"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { pendingRestoreRawJson = null }
        )
    }
}
