package com.kazumaproject.markdownhelperkeyboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.BuildConfig
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import com.kazumaproject.markdownhelperkeyboard.ui.theme.paletteForPreset
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    var showLicensesDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("設定とテーマ", style = MaterialTheme.typography.headlineSmall)

        // Theme Presets
        ElevatedCard(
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
                        val palette = paletteForPreset(preset, systemDark)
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
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(palette.background))
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(palette.keyBg))
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(palette.accentBg))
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
            }
        }

        // Default Mode & Dimensions
        ElevatedCard(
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
                    Text("入力モードとキーサイズ", style = MaterialTheme.typography.titleMedium)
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
                    modifier = Modifier.fillMaxWidth(),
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
                    text = if (settings.tenKeyInputStyle == TenKeyInputStyle.PETAL_RADIAL) {
                        "上5方向の花びら＋下の修飾扇形（゛゜小）で1ストローク濁点・半濁点・小文字入力を行います"
                    } else {
                        "従来の5方向フリック入力を使用します"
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
                        "「123」タップで即座に数字専用キーボードへ切り替え、1タップで元の配列へ戻れます"
                    } else {
                        "従来通り「かな」キーから入力モードを循環切り替えします"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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

        // Conversion & Feedback Toggles
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("変換エンジン・フィードバック設定", style = MaterialTheme.typography.titleMedium)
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
                    title = "ハプティック振動",
                    subtitle = "キータップとフリック時の触覚フィードバック",
                    checked = settings.hapticFeedback,
                    testTag = "switch_haptic",
                    onCheckedChange = { viewModel.setBoolSetting("haptic", it) }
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
                    title = "かな読み日付・時刻変換 (D / D2)",
                    subtitle = "「あか→1/2」「あわあか→10/12・10:12」などかな行の数字読みから日付・時刻を生成",
                    checked = settings.showKanaDateTimeCandidates,
                    testTag = "switch_kana_datetime",
                    onCheckedChange = { viewModel.setBoolSetting("kana_datetime", it) }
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
                    title = "ツールバーのモード切替チップ表示",
                    subtitle = "アイドル時のツールバー左端「かな」等モードバッジを表示",
                    checked = settings.showToolbarModeChip,
                    testTag = "switch_toolbar_mode_chip",
                    onCheckedChange = { viewModel.setBoolSetting("toolbar_mode_chip", it) }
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
                    title = "変換学習機能",
                    subtitle = "選択した変換候補を端末内に記憶して順位を最適化",
                    checked = settings.enableLearning,
                    testTag = "switch_learning",
                    onCheckedChange = { viewModel.setBoolSetting("learning", it) }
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

        // Privacy & Open-Source Notice
        ElevatedCard(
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
                    text = "Sumire (v${BuildConfig.VERSION_NAME}) は INTERNET 権限を一切宣言していません。すべての漢字変換、学習履歴、クリップボード履歴、ユーザー辞書はお使いの端末内のみで完結します。",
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
