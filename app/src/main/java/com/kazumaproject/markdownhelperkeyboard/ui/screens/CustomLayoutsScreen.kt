package com.kazumaproject.markdownhelperkeyboard.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeyboardEntity
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import kotlinx.coroutines.launch

@Composable
fun CustomLayoutsScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layouts by viewModel.customKeyboards.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<Pair<CustomKeyboardEntity, CustomKeySpec>?>(null) }
    var renamingTarget by remember { mutableStateOf<CustomKeyboardEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.repository.exportCustomKeyboardsJson()
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, json)
                        .getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "カスタム配列をエクスポートしました", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, "保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                    .readTextBoundedSafely(context, uri)
                    .onSuccess { raw ->
                        runCatching { viewModel.repository.importCustomKeyboardsJson(raw) }
                            .onSuccess { count ->
                                Toast.makeText(context, "${count}件のカスタム配列をインポートしました", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure {
                                Toast.makeText(context, "カスタム配列ファイルの形式が正しくありません", Toast.LENGTH_LONG).show()
                            }
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "読み込みに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("create_custom_layout_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create custom keyboard")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "カスタムフリックレイアウト",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "各キーをタップすると、中央・上下左右5方向のフリック文字を自由に編集できます。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    modifier = Modifier.weight(1f).testTag("custom_layouts_import_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("インポート")
                }
                OutlinedButton(
                    onClick = { exportLauncher.launch("sumire-custom-layouts.json") },
                    enabled = layouts.isNotEmpty(),
                    modifier = Modifier.weight(1f).testTag("custom_layouts_export_button")
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("エクスポート")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "雛形:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(
                    onClick = { viewModel.createPresetCustomKeyboard("kana") },
                    label = { Text("＋ 標準かな 3×3") },
                    modifier = Modifier.testTag("preset_custom_kana")
                )
                AssistChip(
                    onClick = { viewModel.createPresetCustomKeyboard("markdown") },
                    label = { Text("＋ 記号 & Markdown 3×3") },
                    modifier = Modifier.testTag("preset_custom_markdown")
                )
            }

            if (layouts.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.GridView,
                    title = "カスタムレイアウトはまだありません",
                    subtitle = "上の雛形や右下の＋ボタンからテンキー雛形・自由グリッドを作成し、Studio やシステムIMEの「カスタム」モードで利用できます。"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(layouts, key = { it.id }) { layout ->
                        val keys = remember(layout.keysJson) {
                            viewModel.repository.decodeCustomKeys(layout.keysJson)
                        }
                        CustomLayoutCard(
                            entity = layout,
                            keys = keys,
                            onActivate = { viewModel.activateCustomKeyboard(layout.id) },
                            onDuplicate = { viewModel.duplicateCustomKeyboard(layout) },
                            onRename = { renamingTarget = layout },
                            onDelete = { viewModel.deleteCustomKeyboard(layout.id) },
                            onEditKey = { keySpec -> editingTarget = layout to keySpec }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCustomLayoutDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, cols, rows, fromTenKey ->
                viewModel.createCustomKeyboard(name, cols, rows, fromTenKey)
                showCreateDialog = false
            }
        )
    }

    renamingTarget?.let { entity ->
        RenameCustomLayoutDialog(
            currentName = entity.name,
            onDismiss = { renamingTarget = null },
            onRename = { newName ->
                viewModel.renameCustomKeyboard(entity, newName)
                renamingTarget = null
            }
        )
    }

    editingTarget?.let { (entity, keySpec) ->
        EditCustomKeyDialog(
            keySpec = keySpec,
            onDismiss = { editingTarget = null },
            onSave = { updated ->
                viewModel.updateCustomKeyboardKey(entity, updated)
                editingTarget = null
            }
        )
    }
}

@Composable
private fun CustomLayoutCard(
    entity: CustomKeyboardEntity,
    keys: List<CustomKeySpec>,
    onActivate: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onEditKey: (CustomKeySpec) -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (entity.isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entity.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entity.isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "使用中",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${entity.columns}列 × ${entity.rows}行 (${keys.size}キー) • タップして編集",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onActivate,
                    modifier = Modifier.testTag("activate_layout_${entity.id}")
                ) {
                    Icon(
                        imageVector = if (entity.isActive) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (entity.isActive) "Active layout" else "Activate layout",
                        tint = if (entity.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRename,
                    modifier = Modifier.testTag("rename_layout_${entity.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename layout")
                }

                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_layout_${entity.id}")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate layout")
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_layout_${entity.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete layout")
                }
            }

            // Interactive Key Grid Preview
            val cols = entity.columns.coerceAtLeast(1)
            val rowsList = keys.chunked(cols)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowsList.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowKeys.forEach { spec ->
                            val flickHints = listOf(spec.flickLeft, spec.flickUp, spec.flickRight, spec.flickDown)
                                .filter { it.isNotEmpty() }
                                .joinToString("")
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clickable { onEditKey(spec) }
                                    .testTag("custom_key_cell_${entity.id}_${spec.index}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = spec.label.ifEmpty { spec.tapOutput.ifEmpty { "・" } },
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1
                                    )
                                    if (flickHints.isNotEmpty()) {
                                        Text(
                                            text = flickHints,
                                            fontSize = 10.sp,
                                            fontFamily = SumireMonoFont,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (rowKeys.size < cols) {
                            repeat(cols - rowKeys.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (!entity.isActive) {
                OutlinedButton(
                    onClick = onActivate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("このレイアウトを有効化してカスタムモードへ切替")
                }
            }
        }
    }
}

@Composable
private fun CreateCustomLayoutDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("マイフリック配列") }
    var columns by remember { mutableIntStateOf(3) }
    var rows by remember { mutableIntStateOf(3) }
    var fromTenKey by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新しいカスタムレイアウト") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("レイアウト名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_layout_name_input")
                )

                Text("列数", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5).forEach { colOpt ->
                        FilterChip(
                            selected = columns == colOpt,
                            onClick = {
                                columns = colOpt
                                if (colOpt != 3) fromTenKey = false
                            },
                            label = { Text("${colOpt}列") }
                        )
                    }
                }

                Text("行数", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4).forEach { rowOpt ->
                        FilterChip(
                            selected = rows == rowOpt,
                            onClick = {
                                rows = rowOpt
                                if (rowOpt != 3) fromTenKey = false
                            },
                            label = { Text("${rowOpt}行") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("かなテンキー雛形を使用", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "3×3 グリッドに「あ〜わ」フリック初期値を設定します",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = fromTenKey && columns == 3 && rows == 3,
                        onCheckedChange = { checked ->
                            fromTenKey = checked
                            if (checked) {
                                columns = 3
                                rows = 3
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), columns, rows, fromTenKey) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_layout_button")
            ) { Text("作成") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@Composable
private fun EditCustomKeyDialog(
    keySpec: CustomKeySpec,
    onDismiss: () -> Unit,
    onSave: (CustomKeySpec) -> Unit
) {
    var label by remember { mutableStateOf(keySpec.label) }
    var tapOutput by remember { mutableStateOf(keySpec.tapOutput) }
    var flickLeft by remember { mutableStateOf(keySpec.flickLeft) }
    var flickUp by remember { mutableStateOf(keySpec.flickUp) }
    var flickRight by remember { mutableStateOf(keySpec.flickRight) }
    var flickDown by remember { mutableStateOf(keySpec.flickDown) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("キー #${keySpec.index + 1} の割り当て編集") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("キー表示ラベル") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_key_label")
                )
                OutlinedTextField(
                    value = tapOutput,
                    onValueChange = { tapOutput = it },
                    label = { Text("タップ (中央)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_key_tap")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = flickLeft,
                        onValueChange = { flickLeft = it },
                        label = { Text("← 左") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = flickUp,
                        onValueChange = { flickUp = it },
                        label = { Text("↑ 上") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = flickRight,
                        onValueChange = { flickRight = it },
                        label = { Text("→ 右") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = flickDown,
                        onValueChange = { flickDown = it },
                        label = { Text("↓ 下") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        keySpec.copy(
                            label = label,
                            tapOutput = tapOutput,
                            flickLeft = flickLeft,
                            flickUp = flickUp,
                            flickRight = flickRight,
                            flickDown = flickDown
                        )
                    )
                },
                modifier = Modifier.testTag("save_custom_key_button")
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@Composable
private fun RenameCustomLayoutDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("レイアウト名の変更") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("新しいレイアウト名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("rename_layout_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(name.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_rename_layout_button")
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}
