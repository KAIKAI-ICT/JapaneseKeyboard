package com.kazumaproject.markdownhelperkeyboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardPositionSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeColorSlot
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemePaletteBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.ui.theme.KeyboardSkinPalette
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SettingSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun SettingSubheader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

/**
 * M3-compliant switch row using toggleable + Role.Switch on the row itself and
 * onCheckedChange = null on the inner Switch to prevent duplicate TalkBack actions.
 */
@Composable
internal fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Unified slider row with consistent default reset button (shown only when modified)
 * and clean spacing so monospace readout and reset control never crowd each other.
 */
@Composable
internal fun SettingSliderRow(
    title: String,
    subtitle: String? = null,
    value: Float,
    defaultValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    sliderTestTag: String,
    resetTestTag: String? = null,
    resetLabel: String = "標準",
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit = { onValueChange(defaultValue) }
) {
    val isDefault = abs(value - defaultValue) < 0.005f
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = valueLabel,
                fontFamily = SumireMonoFont,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (!isDefault) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = if (resetTestTag != null) {
                        Modifier.testTag(resetTestTag)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(resetLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.testTag(sliderTestTag)
        )
    }
}

/**
 * Scrollable horizontal chip row with a subtle trailing fade cue when more items lie off-screen.
 */
@Composable
internal fun ScrollableChipRow(
    fadeColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
        if (scrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .height(40.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, fadeColor)
                        )
                    )
            )
        }
    }
}

@Composable
internal fun KeyboardGeometryPreview(
    bottomOffsetDp: Float,
    sideMarginDp: Float,
    alignment: KeyboardHorizontalAlignment,
    sideColumnWeight: Float,
    keyHeightDp: Float,
    palette: KeyboardSkinPalette
) {
    val posInsets = KeyboardPositionSpec.resolveInsets(
        bottomOffsetDp = bottomOffsetDp,
        sideMarginDp = sideMarginDp,
        alignment = alignment
    )
    val previewKeyHeight = (22f + ((keyHeightDp - 40f) / 28f) * 12f).coerceIn(22f, 34f).dp

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = palette.background,
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = (6f + posInsets.startDp * 0.8f).dp,
                        end = (6f + posInsets.endDp * 0.8f).dp,
                        bottom = (10f + posInsets.bottomDp * 0.35f).dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = palette.specialKeyBg,
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .weight(sideColumnWeight)
                            .height(previewKeyHeight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("123", color = palette.keyText, fontSize = 9.sp)
                        }
                    }
                    listOf("あ", "か", "さ").forEach { kana ->
                        Surface(
                            color = palette.keyBg,
                            shape = RoundedCornerShape(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(previewKeyHeight)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(kana, color = palette.keyText, fontSize = 10.sp)
                            }
                        }
                    }
                    Surface(
                        color = palette.accentBg,
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .weight(sideColumnWeight)
                            .height(previewKeyHeight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("確定", color = palette.accentText, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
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
}

@Composable
internal fun CustomThemeProfileEditor(
    profile: CustomThemeProfile,
    palette: KeyboardSkinPalette,
    sideColumnWeight: Float,
    keyHeightDp: Float,
    onEditSlot: (CustomThemeColorSlot) -> Unit,
    onReset: () -> Unit
) {
    val previewKeyHeight = (28f + ((keyHeightDp - 40f) / 28f) * 12f).coerceIn(28f, 40f).dp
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
                    contentDescription = "カスタムテーマの色を初期化",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("初期化")
            }
        }

        // Live miniature keyboard preview synced to side column width & key height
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
                        modifier = Modifier
                            .weight(sideColumnWeight)
                            .height(previewKeyHeight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("123", color = palette.keyText, fontSize = 11.sp)
                        }
                    }
                    listOf("あ", "か", "さ").forEach { kana ->
                        Surface(
                            color = palette.keyBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(previewKeyHeight)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(kana, color = palette.keyText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Surface(
                        color = palette.accentBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(sideColumnWeight)
                            .height(previewKeyHeight)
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
                            style = MaterialTheme.typography.bodySmall,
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
internal fun CustomColorPickerDialog(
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

    val isHexValid = CustomThemePaletteBuilder.parseHexColor(hexInput) != null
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
                        supportingText = if (!isHexValid) {
                            { Text("#RRGGBB 形式で入力してください") }
                        } else {
                            null
                        },
                        singleLine = true,
                        isError = !isHexValid,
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
                                    .semantics { contentDescription = "色 $swatchLabel" },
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
                enabled = isHexValid,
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

/**
 * Vertical restore mode dialog so buttons never wrap awkwardly on narrow screens
 * and the destructive overwrite option is clearly separated and styled as an error action.
 */
@Composable
internal fun RestoreModeChoiceDialog(
    onMerge: () -> Unit,
    onOverwrite: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("full_backup_restore_mode_dialog"),
        title = { Text("バックアップの復元方法を選択") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "現在のデータを残す場合は「既存データへマージ」がおすすめです。「上書き復元」は現在の辞書・学習・カスタム配列を消去して置き換えます。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onMerge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("full_backup_merge_button")
                ) {
                    Text("既存データへマージ（推奨）")
                }
                OutlinedButton(
                    onClick = onOverwrite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("full_backup_overwrite_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("上書き復元（現在データを消去）")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        }
    )
}

@Composable
internal fun OpenSourceLicensesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
                Text("Mozc システム辞書データ", fontWeight = FontWeight.Bold)
                Text(
                    "BSD-3-Clause License — Google Inc. / Mozc Contributors. 同梱の辞書データは端末内のみ（完全オフライン）で読み込まれます。",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                Text("英単語・分類辞書データ", fontWeight = FontWeight.Bold)
                Text(
                    "同梱の英単語辞書および各種分類辞書は、それぞれの著作権表示・利用条件（サードパーティ表記）に従って配布されています。",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}

@Composable
internal fun SettingsSaveBar(
    hasUnsavedChanges: Boolean,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (hasUnsavedChanges) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                color = if (hasUnsavedChanges) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (hasUnsavedChanges) Icons.Default.EditNote else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (hasUnsavedChanges) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hasUnsavedChanges) {
                            "未保存の変更があります（「設定を保存」で反映）"
                        } else {
                            "すべての設定は保存済みです"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (hasUnsavedChanges) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasUnsavedChanges) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasUnsavedChanges) {
                        OutlinedButton(
                            onClick = onDiscard,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_discard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("元に戻す")
                        }
                    }
                    Button(
                        onClick = onSave,
                        enabled = hasUnsavedChanges,
                        modifier = Modifier
                            .weight(if (hasUnsavedChanges) 1.3f else 1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("設定を保存")
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnsavedSettingsDialog(
    onSaveAndClose: () -> Unit,
    onDiscardAndClose: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag("unsaved_settings_dialog"),
        title = { Text("未保存の変更があります") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "変更内容が保存されていません。この画面を閉じる前に変更を保存しますか？",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onSaveAndClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("unsaved_settings_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("保存して閉じる")
                }
                OutlinedButton(
                    onClick = onDiscardAndClose,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("unsaved_settings_discard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("保存せず破棄")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("unsaved_settings_cancel_button")
            ) {
                Text("キャンセル")
            }
        }
    )
}
