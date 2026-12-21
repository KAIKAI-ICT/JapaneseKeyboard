package com.kazumaproject.markdownhelperkeyboard.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.BuildConfig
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
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.components.ExportModeChoiceDialog
import com.kazumaproject.markdownhelperkeyboard.ui.components.PassphrasePromptDialog
import com.kazumaproject.markdownhelperkeyboard.ui.theme.KeyboardSkinPalette
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import com.kazumaproject.markdownhelperkeyboard.ui.theme.paletteForPreset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SettingsCategory(val label: String) {
    ALL("すべて"),
    APPEARANCE("見た目"),
    INPUT_LAYOUT("入力・サイズ"),
    CONVERSION("変換・辞書"),
    PRIVACY_DATA("プライバシー・データ")
}

@Composable
fun SettingsScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    var showLicensesDialog by remember { mutableStateOf(false) }
    var editingColorSlot by remember { mutableStateOf<CustomThemeColorSlot?>(null) }
    var pendingRestoreRawJson by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedRestoreRaw by remember { mutableStateOf<String?>(null) }
    var showExportChoiceDialog by remember { mutableStateOf(false) }
    var showEncryptPassphraseDialog by remember { mutableStateOf(false) }
    var pendingEncryptPassphrase by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    fun matchesSection(category: SettingsCategory, keywords: String): Boolean {
        val catMatch = searchQuery.isNotBlank() ||
            selectedCategory == SettingsCategory.ALL ||
            selectedCategory == category
        if (!catMatch) return false
        val q = searchQuery.trim().lowercase()
        return q.isEmpty() || keywords.lowercase().contains(q)
    }

    val fullBackupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val report = viewModel.repository.exportFullBackupWithReport(
                    settings = settings,
                    includeSensitiveTemplates = false
                )
                context.contentResolver.openOutputStream(uri)?.use { it.write(report.json.toByteArray()) }
                val message = if (report.excludedSensitiveCount > 0) {
                    "全体バックアップを保存しました（パスワード等の定型文 ${report.excludedSensitiveCount}件は保護のため除外）"
                } else {
                    "全体バックアップを保存しました"
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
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
                    val encrypted = viewModel.repository.exportFullBackupEncrypted(settings, pass)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(encrypted.toByteArray()) }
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
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                when {
                    raw.isBlank() ->
                        Toast.makeText(context, "バックアップファイルが空です", Toast.LENGTH_SHORT).show()
                    EncryptedBackupCodec.isEncryptedEnvelope(raw) ->
                        pendingEncryptedRestoreRaw = raw
                    else ->
                        pendingRestoreRawJson = raw
                }
            }
        }
    }

    val showThemeCard = matchesSection(
        SettingsCategory.APPEARANCE,
        "テーマ スキン 色 カラー カスタム プリセット すみれ 黒曜 白紙 桜 コントラスト"
    )
    val showDisplayFeedbackCard = matchesSection(
        SettingsCategory.APPEARANCE,
        "表示 ガイド フィードバック ポップアップ 十字 振動 ハプティック 効果音 入力音 候補 2段 モードチップ Markdown ツールバー"
    )
    val showModeCard = matchesSection(
        SettingsCategory.INPUT_LAYOUT,
        "入力モード デフォルト かな ローマ字 ABC 50音 カスタム フリック 花びら トグル 左キー 123 カタカナ 全角 半角 QWERTY 数字行"
    )
    val showSizePositionCard = matchesSection(
        SettingsCategory.INPUT_LAYOUT,
        "サイズ 高さ 幅 左右列 均等 感度 フリック 削除 長フリック スペース スワイプ 位置 余白 片手 タッチ オフセット 補正"
    )
    val showGestureEnglishCard = matchesSection(
        SettingsCategory.INPUT_LAYOUT,
        "ジェスチャー 操作 削除キー 左フリック 上フリック 下フリック Undo スペース 音声入力 英語 自動大文字 ピリオド 2連打"
    )
    val showConversionCard = matchesSection(
        SettingsCategory.CONVERSION,
        "変換 辞書 学習 ライブ変換 次単語 予測 N-gram 文節 誤入力 濁点 スペル補正 数式 TeX 電卓 計算 日付 時刻 元号 かな読み 絵文字 顔文字 ことわざ"
    )
    val showPrivacyCard = matchesSection(
        SettingsCategory.PRIVACY_DATA,
        "プライバシー 機密 セキュリティ クリップボード 自動保存 パスワード 定型文 マスク 表示 オフライン Keystore"
    )
    val showBackupLicenseCard = matchesSection(
        SettingsCategory.PRIVACY_DATA,
        "バックアップ 復元 エクスポート インポート 暗号化 パスワード ライセンス オープンソース"
    )
    val anyVisible = showThemeCard || showDisplayFeedbackCard || showModeCard ||
        showSizePositionCard || showGestureEnglishCard || showConversionCard ||
        showPrivacyCard || showBackupLicenseCard

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("設定", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("設定を検索（例: パスワード, 幅, 花びら）") },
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingsCategory.entries.forEach { category ->
                FilterChip(
                    selected = searchQuery.isBlank() && selectedCategory == category,
                    onClick = {
                        searchQuery = ""
                        selectedCategory = category
                    },
                    label = { Text(category.label) },
                    modifier = Modifier.testTag("settings_category_${category.name}")
                )
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("該当する設定が見つかりません", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "別のキーワードで検索するか、カテゴリを「すべて」に戻してください。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. Theme Presets (Appearance)
        if (showThemeCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("キーボードスキン・テーマ", style = MaterialTheme.typography.titleMedium)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SumireThemePreset.entries.forEach { preset ->
                        val palette = paletteForPreset(preset, systemDark, settings.customThemeProfile)
                        val selected = settings.themePreset == preset
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setThemePreset(preset) }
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
                                        contentDescription = "Selected theme",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = settings.themePreset == SumireThemePreset.CUSTOM) {
                    CustomThemeProfileEditor(
                        profile = settings.customThemeProfile,
                        palette = paletteForPreset(
                            preset = SumireThemePreset.CUSTOM,
                            isSystemDark = systemDark,
                            customProfile = settings.customThemeProfile
                        ),
                        onEditSlot = { slot -> editingColorSlot = slot },
                        onReset = { viewModel.resetCustomThemeProfile() }
                    )
                }
            }
        }

        // 2. Display & Feedback (Appearance)
        if (showDisplayFeedbackCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("表示ガイド・候補欄・フィードバック", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "フリック拡大ポップアップ",
                    subtitle = "入力中の文字をキー上部にプレビュー表示",
                    checked = settings.showKeyPopup,
                    testTag = "switch_popup",
                    onCheckedChange = { viewModel.setBoolSetting("popup", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "テンキー十字フリックガイド",
                    subtitle = "12キー・数字キー面の上下左右ヒントと十字フリック拡大ガイドを表示",
                    checked = settings.showFlickCrossGuide,
                    testTag = "switch_flick_cross_guide",
                    onCheckedChange = { viewModel.setBoolSetting("flick_cross_guide", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "変換候補欄を2段で表示",
                    subtitle = "候補を2行で並べて表示（下フリックで全画面拡張も利用できます）",
                    checked = settings.candidateBarTwoRows,
                    testTag = "switch_candidate_two_rows",
                    onCheckedChange = { viewModel.setBoolSetting("candidate_two_rows", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "ツールバーのモード切替チップ表示",
                    subtitle = "アイドル時のツールバー左端「かな」等モードバッジを表示",
                    checked = settings.showToolbarModeChip,
                    testTag = "switch_toolbar_mode_chip",
                    onCheckedChange = { viewModel.setBoolSetting("toolbar_mode_chip", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "Markdown クイックツールバー",
                    subtitle = "見出し・太字・コードブロック・チェックリスト補助",
                    checked = settings.showMarkdownToolbar,
                    testTag = "switch_markdown",
                    onCheckedChange = { viewModel.setBoolSetting("markdown", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "ハプティック振動",
                    subtitle = "キータップとフリック時の触覚フィードバック",
                    checked = settings.hapticFeedback,
                    testTag = "switch_haptic",
                    onCheckedChange = { viewModel.setBoolSetting("haptic", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "キー入力音",
                    subtitle = "キー押下・削除・空白・改行時のシステム効果音を再生",
                    checked = settings.soundFeedback,
                    testTag = "switch_sound",
                    onCheckedChange = { viewModel.setBoolSetting("sound", it) }
                )
            }
        }

        // 3. Input Mode & Layout Behavior
        if (showModeCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("入力モードと配列の挙動", style = MaterialTheme.typography.titleMedium)
                }

                Text("使用する入力モード（最低1つ有効）", style = MaterialTheme.typography.bodyMedium)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    KeyboardInputMode.entries.forEach { mode ->
                        val isEnabled = mode in settings.enabledModes
                        val canToggleOff = InputModeManager.canDisableMode(settings.enabledModes, mode)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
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
                            Switch(
                                checked = isEnabled,
                                enabled = !isEnabled || canToggleOff,
                                onCheckedChange = { checked -> viewModel.setModeEnabled(mode, checked) },
                                modifier = Modifier.testTag("switch_enabled_mode_${mode.name}")
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text("起動時のデフォルト入力モード", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyboardInputMode.entries.forEach { mode ->
                        val modeEnabled = mode in settings.enabledModes
                        FilterChip(
                            selected = settings.defaultMode == mode,
                            enabled = modeEnabled,
                            onClick = { viewModel.setDefaultMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("default_mode_chip_${mode.name}")
                        )
                    }
                }

                Text("かな入力方式（12キー文字キー）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TenKeyInputStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.tenKeyInputStyle == style,
                            onClick = { viewModel.setTenKeyInputStyle(style) },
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

                Text("テンキー左キー（2行目）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TenKeyLeftKeyAction.entries.forEach { action ->
                        FilterChip(
                            selected = settings.tenKeyLeftKeyAction == action,
                            onClick = { viewModel.setTenKeyLeftKeyAction(action) },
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

                Text("かな入力中の切替ボタン（カタカナ変換）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KanaKatakanaSwitchMode.entries.forEach { kMode ->
                        FilterChip(
                            selected = settings.kanaKatakanaSwitchMode == kMode,
                            onClick = { viewModel.setKanaKatakanaSwitchMode(kMode) },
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

                Text("ABC配列の切替ボタン（ローマ字オフ時）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QwertyAbcOffRomajiBehavior.entries.forEach { behavior ->
                        FilterChip(
                            selected = settings.qwertyAbcOffRomajiBehavior == behavior,
                            onClick = { viewModel.setQwertyAbcOffRomajiBehavior(behavior) },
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

                Text("QWERTY 上フリック入力", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QwertyFlickUpMode.entries.forEach { flickUpMode ->
                        FilterChip(
                            selected = settings.qwertyFlickUpMode == flickUpMode,
                            onClick = { viewModel.setQwertyFlickUpMode(flickUpMode) },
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

                HorizontalDivider()
                SettingSwitchRow(
                    title = "QWERTY 数字行を表示",
                    subtitle = "ローマ字・ABC 配列の上部に 1〜0 の数字キー行を常時表示",
                    checked = settings.showQwertyNumberRow,
                    testTag = "switch_qwerty_number_row",
                    onCheckedChange = { viewModel.setBoolSetting("qwerty_number_row", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "数字キーボードの全角数字出力",
                    subtitle = "ON で ０〜９ を全角出力（キーボード上の「半角/全角」でも切替可）",
                    checked = settings.numberPadFullWidthDigits,
                    testTag = "switch_numpad_fullwidth",
                    onCheckedChange = { viewModel.setBoolSetting("numpad_fullwidth", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "かなモードの空白を全角にする",
                    subtitle = "かな・ローマ字・50音モードの空白キーで全角スペース（　）を入力",
                    checked = settings.kanaFullWidthSpace,
                    testTag = "switch_kana_full_width_space",
                    onCheckedChange = { viewModel.setBoolSetting("kana_full_width_space", it) }
                )
            }
        }

        // 4. Size, Position & Sensitivity
        if (showSizePositionCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("サイズ・位置・感度", style = MaterialTheme.typography.titleMedium)
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("キーの高さ", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.keyHeightDp.roundToInt()} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.keyHeightDp,
                        onValueChange = { viewModel.setKeyHeight(it) },
                        valueRange = 40f..68f,
                        modifier = Modifier.testTag("key_height_slider")
                    )
                }

                Column {
                    val isDefaultSideWeight = abs(settings.tenKeySideColumnWeight - 0.90f) < 0.005f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("左右列のボタン幅（均等）", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "左列（123・記・絵等）と右列（削除・改行等）を同じ幅で調整",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isDefaultSideWeight) {
                            TextButton(
                                onClick = { viewModel.setTenKeySideColumnWeight(0.90f) },
                                modifier = Modifier.testTag("reset_side_column_weight_button")
                            ) {
                                Text("標準")
                            }
                        }
                        Text(
                            text = String.format("%.2fx", settings.tenKeySideColumnWeight),
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.tenKeySideColumnWeight,
                        onValueChange = {
                            val stepped = (it * 20f).roundToInt() / 20f
                            viewModel.setTenKeySideColumnWeight(stepped)
                        },
                        valueRange = 0.65f..1.30f,
                        steps = 12,
                        modifier = Modifier.testTag("tenkey_side_column_weight_slider")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("フリック判定感度 (しきい値)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.flickSensitivityDp.roundToInt()} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.flickSensitivityDp,
                        onValueChange = { viewModel.setFlickSensitivity(it) },
                        valueRange = 18f..52f,
                        modifier = Modifier.testTag("flick_sensitivity_slider")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("削除キー長フリック追加距離", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.deleteKeyLongFlickExtraDp.roundToInt()} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.deleteKeyLongFlickExtraDp,
                        onValueChange = { viewModel.setDeleteLongFlickExtraDp(it) },
                        valueRange = 24f..96f,
                        modifier = Modifier.testTag("delete_long_flick_extra_slider")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("スペース横スワイプ移動感度 (1文字あたり)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.spaceSwipeStepDp.roundToInt()} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.spaceSwipeStepDp,
                        onValueChange = { viewModel.setSpaceSwipeStepDp(it) },
                        valueRange = 8f..32f,
                        modifier = Modifier.testTag("space_swipe_step_slider")
                    )
                }

                HorizontalDivider()

                val isDefaultPosition =
                    settings.keyboardBottomOffsetDp == KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP &&
                        settings.keyboardSideMarginDp == KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP &&
                        settings.keyboardHorizontalAlignment == KeyboardHorizontalAlignment.CENTER
                val posInsets = KeyboardPositionSpec.resolveInsets(
                    bottomOffsetDp = settings.keyboardBottomOffsetDp,
                    sideMarginDp = settings.keyboardSideMarginDp,
                    alignment = settings.keyboardHorizontalAlignment
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("キーボード位置・余白（ジェスチャー対策）", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "下端ジェスチャーや画面端の戻るジェスチャーとの誤爆を防ぎます",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { viewModel.resetKeyboardPosition() },
                        enabled = !isDefaultPosition,
                        modifier = Modifier.testTag("reset_keyboard_position_button")
                    ) {
                        Text("標準に戻す")
                    }
                }

                // Live compact visual preview of keyboard clearance above the bottom gesture pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(
                                    start = (6f + posInsets.startDp * 0.8f).dp,
                                    end = (6f + posInsets.endDp * 0.8f).dp,
                                    bottom = (10f + posInsets.bottomDp * 0.35f).dp
                                )
                                .height(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "キーボード表示領域",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .width(64.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                        )
                    }
                }

                Column {
                    val bottomInt = settings.keyboardBottomOffsetDp.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("下部の余白（持ち上げ高さ）", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "$bottomInt dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.keyboardBottomOffsetDp,
                        onValueChange = {
                            val stepped = ((it / 2f).roundToInt() * 2f)
                            viewModel.setKeyboardBottomOffsetDp(stepped)
                        },
                        valueRange = KeyboardPositionSpec.MIN_BOTTOM_OFFSET_DP..KeyboardPositionSpec.MAX_BOTTOM_OFFSET_DP,
                        steps = 39,
                        modifier = Modifier.testTag("keyboard_bottom_offset_slider")
                    )
                }

                Column {
                    val sideInt = settings.keyboardSideMarginDp.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("左右の余白（端ジェスチャー回避）", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "$sideInt dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.keyboardSideMarginDp,
                        onValueChange = {
                            val stepped = ((it / 2f).roundToInt() * 2f)
                            viewModel.setKeyboardSideMarginDp(stepped)
                        },
                        valueRange = KeyboardPositionSpec.MIN_SIDE_MARGIN_DP..KeyboardPositionSpec.MAX_SIDE_MARGIN_DP,
                        steps = 19,
                        modifier = Modifier.testTag("keyboard_side_margin_slider")
                    )
                }

                Text("横方向の配置（左右余白設定時）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHorizontalAlignment.entries.forEach { alignment ->
                        FilterChip(
                            selected = settings.keyboardHorizontalAlignment == alignment,
                            onClick = { viewModel.setKeyboardHorizontalAlignment(alignment) },
                            label = { Text(alignment.label) },
                            modifier = Modifier.testTag("keyboard_alignment_${alignment.name}")
                        )
                    }
                }

                Text("片手モード", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OneHandedMode.entries.forEach { oneHanded ->
                        FilterChip(
                            selected = settings.oneHandedMode == oneHanded,
                            onClick = { viewModel.setOneHandedMode(oneHanded) },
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

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("タッチ位置オフセット補正 (F)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "キー押下開始時の判定位置のみを補正（フリック判定距離には非干渉）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { viewModel.resetTouchOffsetDp() },
                        enabled = settings.touchOffsetXDp != 0f || settings.touchOffsetYDp != 0f,
                        modifier = Modifier.testTag("reset_touch_offset_button")
                    ) {
                        Text("0 dp にリセット")
                    }
                }

                Column {
                    val xInt = settings.touchOffsetXDp.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("横方向オフセット (X)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (xInt > 0) "+${xInt} dp" else "${xInt} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.touchOffsetXDp,
                        onValueChange = { viewModel.setTouchOffsetXDp(it.roundToInt().toFloat()) },
                        valueRange = -12f..12f,
                        steps = 23,
                        modifier = Modifier.testTag("touch_offset_x_slider")
                    )
                }

                Column {
                    val yInt = settings.touchOffsetYDp.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("縦方向オフセット (Y)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (yInt > 0) "+${yInt} dp" else "${yInt} dp",
                            fontFamily = SumireMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.touchOffsetYDp,
                        onValueChange = { viewModel.setTouchOffsetYDp(it.roundToInt().toFloat()) },
                        valueRange = -12f..12f,
                        steps = 23,
                        modifier = Modifier.testTag("touch_offset_y_slider")
                    )
                }
            }
        }

        // 5. Gestures & English Typing
        if (showGestureEnglishCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Gesture, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("操作・ジェスチャ・英語入力", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "スペースキー横スワイプでカーソル移動",
                    subtitle = "変換前・待機中にスペースキーを左右へスワイプして文字カーソルを連続移動",
                    checked = settings.spaceSwipeCursorEnabled,
                    testTag = "switch_space_swipe_cursor",
                    onCheckedChange = { viewModel.setBoolSetting("space_swipe_cursor", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "ツールバーに音声入力切替ボタンを表示",
                    subtitle = "マイクアイコンの1タップで端末の音声入力 IME サブタイプへ切替",
                    checked = settings.showVoiceInputButton,
                    testTag = "switch_show_voice_input",
                    onCheckedChange = { viewModel.setBoolSetting("show_voice_input", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "削除キー 左フリック（単語消去 / 全消去）",
                    subtitle = "短フリックでカーソル前1単語、長フリックでカーソル前全消去",
                    checked = settings.deleteKeyFlickLeft,
                    testTag = "switch_delete_left",
                    onCheckedChange = { viewModel.setBoolSetting("delete_left", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "削除キー 上フリック（後方消去 / 以降全消去）",
                    subtitle = "短フリックでカーソル後1単語、長フリックでカーソル後全消去",
                    checked = settings.deleteKeyFlickUp,
                    testTag = "switch_delete_up",
                    onCheckedChange = { viewModel.setBoolSetting("delete_up", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "削除キー 下フリック（Undo 復元）",
                    subtitle = "直前に削除・全消去した文字列を復元",
                    checked = settings.deleteKeyFlickDown,
                    testTag = "switch_delete_down",
                    onCheckedChange = { viewModel.setBoolSetting("delete_down", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "英語入力の自動大文字化",
                    subtitle = "ABC 配列で入力先頭や文末ピリオド後に自動で次の英字を大文字にします",
                    checked = settings.englishAutoCapitalize,
                    testTag = "switch_english_auto_cap",
                    onCheckedChange = { viewModel.setBoolSetting("english_auto_cap", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "英語スペース2連打で「. 」",
                    subtitle = "ABC 配列で英単語直後に空白を2回続けて押すとピリオド＋空白に変換",
                    checked = settings.englishDoubleSpacePeriod,
                    testTag = "switch_english_double_space",
                    onCheckedChange = { viewModel.setBoolSetting("english_double_space", it) }
                )
            }
        }

        // 6. Conversion Engine & Learning
        if (showConversionCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("変換エンジン・学習・候補生成", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "ライブ変換",
                    subtitle = "文字入力中に最有力候補をリアルタイム変換表示（Enter で確定、変換キーで次候補）",
                    checked = settings.liveConversionEnabled,
                    testTag = "switch_live_conversion",
                    onCheckedChange = { viewModel.setBoolSetting("live_conversion", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "変換学習機能",
                    subtitle = "選択した変換候補を端末内に記憶して順位を最適化",
                    checked = settings.enableLearning,
                    testTag = "switch_learning",
                    onCheckedChange = { viewModel.setBoolSetting("learning", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "次単語・文脈予測",
                    subtitle = "確定後の前文脈・バイグラム学習から次に続く語句を候補バーに予測表示",
                    checked = settings.nextWordPredictionEnabled,
                    testTag = "switch_next_word_prediction",
                    onCheckedChange = { viewModel.setBoolSetting("next_word_prediction", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "N-gram・文節境界・Zero-Query 予測強化",
                    subtitle = "同梱の N-gram 統計、文節コスト、記号/助数詞 Zero-Query 予測を変換へ統合",
                    checked = settings.ngramScoringEnabled,
                    testTag = "switch_ngram_scoring",
                    onCheckedChange = { viewModel.setBoolSetting("ngram_scoring", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "かな誤入力・濁点補正",
                    subtitle = "隣接キー誤タップや濁点・半濁点抜けを補完して変換候補を提案",
                    checked = settings.kanaTypoCorrectionEnabled,
                    testTag = "switch_kana_typo_correction",
                    onCheckedChange = { viewModel.setBoolSetting("kana_typo_correction", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "英語 QWERTY スペル補正",
                    subtitle = "ABC 配列で隣接キー誤入力や文字転置のスペル候補を自動提案",
                    checked = settings.englishSpellCorrectionEnabled,
                    testTag = "switch_english_spell_correction",
                    onCheckedChange = { viewModel.setBoolSetting("english_spell_correction", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "数式 [文字] / [TeX] 候補",
                    subtitle = "sqrt(x^2), 25^2, 3/4 などを自動変換",
                    checked = settings.showFormulaCandidates,
                    testTag = "switch_formula",
                    onCheckedChange = { viewModel.setBoolSetting("formula", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "四則演算電卓",
                    subtitle = "125*4 や 2+3*4 などの計算結果を候補表示",
                    checked = settings.showCalculationCandidates,
                    testTag = "switch_calc",
                    onCheckedChange = { viewModel.setBoolSetting("calc", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "相対日付・時刻語彙候補 (E)",
                    subtitle = "「きょう」「あした」「あす」「いま」等から和暦・日付・時刻候補を生成",
                    checked = settings.showDateEraCandidates,
                    testTag = "switch_date",
                    onCheckedChange = { viewModel.setBoolSetting("date", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "かな読み・数字の日付・時刻変換 (D / D2)",
                    subtitle = "1〜4文字のかなや1〜4・6〜8桁の数字から月・日・時・分・半・西暦日付（例：な→5月/5時/5分、930→9時半、20260512）を生成",
                    checked = settings.showKanaDateTimeCandidates,
                    testTag = "switch_kana_datetime",
                    onCheckedChange = { viewModel.setBoolSetting("kana_datetime", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "絵文字・顔文字・ことわざ候補",
                    subtitle = "分類辞書による関連シンボル提案",
                    checked = settings.enableEmojiAndKaomoji,
                    testTag = "switch_emoji",
                    onCheckedChange = { viewModel.setBoolSetting("emoji", it) }
                )
            }
        }

        // 7. Privacy & Sensitive Data Controls
        if (showPrivacyCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("プライバシー・機密設定", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "コピーの自動クリップボード履歴保存",
                    subtitle = "他アプリでコピーしたテキストを自動保存（初期値 OFF / パスワード等の機密クリップは除外）",
                    checked = settings.autoClipboardCaptureEnabled,
                    testTag = "switch_auto_clipboard_capture",
                    onCheckedChange = { viewModel.setBoolSetting("auto_clipboard_capture", it) }
                )
                HorizontalDivider()
                SettingSwitchRow(
                    title = "定型文のパスワードをデフォルトで表示",
                    subtitle = "OFF で「••••••••」マスク表示（定型文一覧の目アイコンで個別に表示切替可）",
                    checked = settings.showTemplatePasswordsByDefault,
                    testTag = "switch_show_template_passwords",
                    onCheckedChange = { viewModel.setBoolSetting("show_template_passwords", it) }
                )
            }
        }

        // 8. Full App Backup & Restore (supports encrypted password backup!)
        if (showBackupLicenseCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("全体バックアップと復元", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "ユーザー辞書・定型文・学習データ・候補順序・カスタム配列・設定を保存します。パスワード等の定型文も含める場合は「暗号化エクスポート」を選択できます。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showExportChoiceDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("full_backup_export_button")
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("バックアップ保存")
                    }
                    OutlinedButton(
                        onClick = { fullBackupImportLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("full_backup_restore_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ファイルから復元")
                    }
                }
            }
        }

        // 9. Privacy & Open-Source Notice
        if (showBackupLicenseCard) ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("プライバシーとライセンス", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Sumire (v${BuildConfig.VERSION_NAME}) は INTERNET 権限を一切宣言していません。すべての漢字変換、学習履歴、クリップボード履歴、ユーザー辞書はお使いの端末内のみで完結します。パスワード欄や非学習フラグ付き入力欄では学習とクリップボード自動保存を自動停止し、機密定型文は Android Keystore（AES-256-GCM）で暗号化保存されます。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showLicensesDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("open_licenses_button")
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("オープンソースライセンスを表示")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("オープンソースライセンス") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Sumire / JapaneseKeyboard", fontWeight = FontWeight.Bold)
                    Text(
                        "MIT License — Copyright (c) KazumaProject & KAIKAI-ICT Contributors.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text("Mozc System Dictionary Assets", fontWeight = FontWeight.Bold)
                    Text(
                        "BSD-3-Clause License — Google Inc. / Mozc Contributors. バンドルされた LOUDS トライ辞書は完全にオフラインで読み込まれます。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text("English & Classified Dictionaries", fontWeight = FontWeight.Bold)
                    Text(
                        "リポジトリ同梱の ENGLISH_DICTIOANRY_LICENSE および THIRD-PARTY-NOTICES.md に準拠します。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("閉じる") }
            }
        )
    }

    val activeSlot = editingColorSlot
    if (activeSlot != null) {
        CustomColorPickerDialog(
            slot = activeSlot,
            initialArgb = settings.customThemeProfile.colorFor(activeSlot),
            onDismiss = { editingColorSlot = null },
            onApply = { argb ->
                viewModel.setCustomThemeColor(activeSlot, argb)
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
                runCatching {
                    EncryptedBackupCodec.decrypt(
                        rawEnvelope = encryptedRestoreRaw,
                        passphrase = pass,
                        expectedKind = EncryptedBackupCodec.KIND_FULL_BACKUP
                    )
                }.onSuccess { decryptedJson ->
                    pendingRestoreRawJson = decryptedJson
                }.onFailure {
                    Toast.makeText(context, "復号に失敗しました。パスフレーズを確認してください", Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { pendingEncryptedRestoreRaw = null }
        )
    }

    val restorePayload = pendingRestoreRawJson
    if (restorePayload != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreRawJson = null },
            modifier = Modifier.testTag("full_backup_restore_mode_dialog"),
            title = { Text("バックアップの復元方法を選択") },
            text = {
                Text(
                    "「既存データへマージ」は現在の辞書や配列を保持したまま不足分を追加します。\n" +
                        "「上書き復元」は現在の辞書・学習・カスタム配列を消去してからバックアップ内容で置き換えます。"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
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
                                "マージ復元完了: 辞書${report.userWordsCount}件 / 定型文${report.templatesCount}件 / 学習${report.learnedWordsCount}件"
                            } else {
                                "バックアップファイルの形式が正しくありません"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.testTag("full_backup_merge_button")
                ) {
                    Text("既存データへマージ")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { pendingRestoreRawJson = null }) {
                        Text("キャンセル")
                    }
                    OutlinedButton(
                        onClick = {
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
                                    "上書き復元完了: 辞書${report.userWordsCount}件 / 定型文${report.templatesCount}件 / 学習${report.learnedWordsCount}件"
                                } else {
                                    "バックアップファイルの形式が正しくありません"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.testTag("full_backup_overwrite_button")
                    ) {
                        Text("上書き復元")
                    }
                }
            }
        )
    }
}

@Composable
private fun CustomThemeProfileEditor(
    profile: CustomThemeProfile,
    palette: KeyboardSkinPalette,
    onEditSlot: (CustomThemeColorSlot) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ユーザープロファイル（3色設定）",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onReset,
                modifier = Modifier.testTag("custom_theme_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = "Reset custom theme colors",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("初期化")
            }
        }

        // Live miniature keyboard preview
        Surface(
            color = palette.background,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_theme_mini_preview")
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.candidateBarBg)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = palette.accentBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "変換候補",
                            color = palette.accentText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(color = palette.keyBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "プレビュー",
                            color = palette.keyText,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = palette.specialKeyBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(0.9f).height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("ABC", color = palette.keyText, fontSize = 11.sp)
                        }
                    }
                    listOf("あ", "か", "さ").forEach { kana ->
                        Surface(
                            color = palette.keyBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(kana, color = palette.keyText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Surface(
                        color = palette.accentBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("確定", color = palette.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        CustomThemeColorSlot.entries.forEach { slot ->
            val argb = profile.colorFor(slot)
            val hex = CustomThemePaletteBuilder.formatHexColor(argb)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { onEditSlot(slot) }
                    .testTag("custom_color_slot_${slot.name}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            text = slot.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = hex,
                        fontFamily = SumireMonoFont,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "変更",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomColorPickerDialog(
    slot: CustomThemeColorSlot,
    initialArgb: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var selectedArgb by remember(slot, initialArgb) {
        mutableIntStateOf(CustomThemePaletteBuilder.opaqueArgb(initialArgb))
    }
    var hexInput by remember(slot, initialArgb) {
        mutableStateOf(CustomThemePaletteBuilder.formatHexColor(initialArgb))
    }

    val r = CustomThemePaletteBuilder.red(selectedArgb)
    val g = CustomThemePaletteBuilder.green(selectedArgb)
    val b = CustomThemePaletteBuilder.blue(selectedArgb)
    val previewInk = Color(CustomThemePaletteBuilder.bestInkOn(selectedArgb))

    fun applyFromSliders(newR: Int, newG: Int, newB: Int) {
        val updated = CustomThemePaletteBuilder.fromRgb(newR, newG, newB)
        selectedArgb = updated
        hexInput = CustomThemePaletteBuilder.formatHexColor(updated)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("custom_color_picker_dialog"),
        title = { Text("${slot.label}を選択") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(selectedArgb))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Aa", color = previewInk, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            CustomThemePaletteBuilder.parseHexColor(raw)?.let { parsed ->
                                selectedArgb = parsed
                            }
                        },
                        label = { Text("HEX (#RRGGBB)") },
                        singleLine = true,
                        isError = CustomThemePaletteBuilder.parseHexColor(hexInput) == null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_color_hex_input")
                    )
                }

                Text("プリセットカラー", style = MaterialTheme.typography.labelLarge)
                CustomThemePaletteBuilder.CURATED_SWATCHES.chunked(4).forEach { rowSwatches ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowSwatches.forEach { swatchArgb ->
                            val isChosen = swatchArgb == selectedArgb
                            val swatchLabel = CustomThemePaletteBuilder.formatHexColor(swatchArgb)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedArgb = swatchArgb
                                        hexInput = swatchLabel
                                    }
                                    .semantics { contentDescription = "Color $swatchLabel" },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatchArgb))
                                        .border(
                                            width = if (isChosen) 2.5.dp else 1.dp,
                                            color = if (isChosen) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(CustomThemePaletteBuilder.bestInkOn(swatchArgb)),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                RgbChannelSlider("R (赤)", r, Color(0xFFE53935)) { applyFromSliders(it, g, b) }
                RgbChannelSlider("G (緑)", g, Color(0xFF43A047)) { applyFromSliders(r, it, b) }
                RgbChannelSlider("B (青)", b, Color(0xFF1E88E5)) { applyFromSliders(r, g, it) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedArgb) },
                modifier = Modifier.testTag("custom_color_apply_button")
            ) {
                Text("適用")
            }
        }
    )
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    trackColor: Color,
    onValueChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value.toString(),
                fontFamily = SumireMonoFont,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
