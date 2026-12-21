package com.kazumaproject.markdownhelperkeyboard.ui.screens

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClipboardScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by viewModel.clipboardHistory.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Pair<ClipboardHistoryItem, String>?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<ClipboardHistoryItem?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.repository.exportClipboardJson()
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, json)
                        .getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "クリップボード履歴をエクスポートしました", Toast.LENGTH_SHORT).show()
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
                        runCatching { viewModel.repository.importClipboardJson(raw) }
                            .onSuccess { count ->
                                Toast.makeText(context, "${count}件をインポートしました", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure {
                                Toast.makeText(context, "履歴ファイルの形式が正しくありません", Toast.LENGTH_LONG).show()
                            }
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "読み込みに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    val pinnedCount = remember(items) { items.count { it.isPinned } }
    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.preview.contains(query, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("clipboard_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add clipboard entry")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("クリップボード履歴", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (pinnedCount > 0) {
                            "ピン留め ${pinnedCount}件 / 合計 ${items.size}件（端末内にローカル保存）"
                        } else {
                            "端末内の専用ストレージに暗号化なしでローカル保存 (${items.size}件)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (items.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clipboard_clear_all_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all clipboard history")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { viewModel.captureSystemClipboard() },
                    modifier = Modifier.weight(1f).testTag("clipboard_capture_button")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("端末から取込", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("読込", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { exportLauncher.launch("sumire-clipboard.json") },
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("書出", maxLines = 1)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("クリップボード履歴を検索") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("clipboard_search_input")
            )

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.ContentPaste,
                    title = if (items.isEmpty()) "クリップボード履歴は空です" else "一致する履歴がありません",
                    subtitle = "「端末から取込」や右下の＋ボタンでテキストを保存できます。キーボードの「履歴」ボタンからも即座に貼り付け可能です。"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        ClipboardHistoryCard(
                            item = item,
                            viewModel = viewModel,
                            onEdit = { fullText -> editingItem = item to fullText },
                            onRequestDelete = { pendingDeleteItem = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ClipboardTextDialog(
            title = "クリップボードにテキストを追加",
            initialText = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { text ->
                viewModel.addManualClipboard(text)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { (item, initialText) ->
        ClipboardTextDialog(
            title = "クリップボード項目を編集",
            initialText = initialText,
            onDismiss = { editingItem = null },
            onConfirm = { updated ->
                viewModel.updateClipboardText(item, updated)
                editingItem = null
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("クリップボード履歴を削除") },
            text = {
                Text(
                    if (pinnedCount > 0) {
                        "ピン止め固定中の項目が${pinnedCount}件あります。未固定のみ削除するか、すべて削除するか選べます。"
                    } else {
                        "すべてのクリップボード履歴を削除しますか？"
                    }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pinnedCount > 0 && pinnedCount < items.size) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.clearUnpinnedClipboard()
                                showClearDialog = false
                            },
                            modifier = Modifier.testTag("clipboard_clear_unpinned_button")
                        ) { Text("未固定のみ削除") }
                    }
                    Button(
                        onClick = {
                            viewModel.clearAllClipboard()
                            showClearDialog = false
                        }
                    ) { Text("すべて削除") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("キャンセル") }
            }
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text("履歴を削除しますか？") },
            text = {
                Text(
                    text = item.preview,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClipboardItem(item)
                        viewModel.showMessage("クリップボード履歴から1件削除しました")
                        pendingDeleteItem = null
                    }
                ) { Text("削除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) { Text("キャンセル") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipboardHistoryCard(
    item: ClipboardHistoryItem,
    viewModel: SumireViewModel,
    onEdit: (String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val view = LocalView.current
    var fullText by remember(item.id, item.contentPath) { mutableStateOf(item.preview) }
    LaunchedEffect(item.id, item.contentPath) {
        fullText = viewModel.repository.readClipboardText(item)
    }
    val dateLabel = remember(item.timestamp) {
        SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (item.isPinned) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { viewModel.copyToSystemClipboard(fullText, saveToHistory = false) },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onRequestDelete()
                }
            )
            .testTag("clipboard_history_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.isPinned) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "ピン留め",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = dateLabel,
                        fontFamily = SumireMonoFont,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(
                        onClick = { viewModel.toggleClipboardPin(item) },
                        modifier = Modifier.testTag("clipboard_pin_button_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (item.isPinned) "ピン止めを解除" else "ピン止め固定",
                            tint = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.copyToSystemClipboard(fullText, saveToHistory = false) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy text")
                    }
                    IconButton(onClick = { onEdit(fullText) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit text")
                    }
                    IconButton(onClick = { viewModel.deleteClipboardItem(item) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete item")
                    }
                }
            }

            Text(
                text = fullText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClipboardTextDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("テキスト内容") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("clipboard_dialog_text_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("clipboard_dialog_save_button")
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}
