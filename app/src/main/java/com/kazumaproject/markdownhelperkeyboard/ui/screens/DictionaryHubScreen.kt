package com.kazumaproject.markdownhelperkeyboard.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.CandidateOrderScope
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.EncryptedBackupCodec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetSpec
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.components.ExportModeChoiceDialog
import com.kazumaproject.markdownhelperkeyboard.ui.components.PassphrasePromptDialog
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import kotlinx.coroutines.launch

@Composable
fun DictionaryHubScreen(
    viewModel: SumireViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ユーザー辞書", "定型文", "候補の並び替え", "学習履歴")
    var showAddWordDialog by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showAddWordDialog = true else showAddTemplateDialog = true
                    },
                    modifier = Modifier.testTag("dictionary_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add entry")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("dict_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> UserDictionaryTab(viewModel)
                1 -> UserTemplatesTab(viewModel)
                2 -> CandidateOrderTab(viewModel)
                3 -> LearnedWordsTab(viewModel)
            }
        }
    }

    if (showAddWordDialog) {
        AddUserWordDialog(
            onDismiss = { showAddWordDialog = false },
            onSave = { reading, word, pos ->
                viewModel.addUserWord(reading, word, pos)
                showAddWordDialog = false
            }
        )
    }

    if (showAddTemplateDialog) {
        AddTemplateDialog(
            onDismiss = { showAddTemplateDialog = false },
            onSave = { reading, content, label ->
                viewModel.addTemplate(reading, content, label)
                showAddTemplateDialog = false
            }
        )
    }
}

@Composable
private fun UserDictionaryTab(viewModel: SumireViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by viewModel.userDictionary.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.repository.exportUserDictionaryJson()
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, json)
                        .getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "JSON形式でエクスポートしました", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, "保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val exportTsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/tab-separated-values")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val tsv = viewModel.repository.exportUserDictionaryTsv()
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, tsv)
                        .getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "Mozc/Gboard TSV形式でエクスポートしました", Toast.LENGTH_SHORT).show()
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
                        val report = runCatching { viewModel.repository.importUserDictionaryAuto(raw) }.getOrNull()
                        val msg = if (report != null) {
                            "${report.formatLabel}: ${report.importedCount}件取込" +
                                if (report.skippedCount > 0) "（スキップ/重複 ${report.skippedCount}件）" else ""
                        } else {
                            "辞書の読み込みに失敗しました"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "読み込みに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter {
            it.reading.contains(query, ignoreCase = true) || it.word.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("user_dict_import_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("TSV/JSON取込", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { exportTsvLauncher.launch("sumire-mozc-dictionary.tsv") },
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("user_dict_export_tsv_button")
            ) {
                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("TSV書出", maxLines = 1)
            }
            OutlinedButton(
                onClick = { exportJsonLauncher.launch("sumire-user-dictionary.json") },
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("user_dict_export_json_button")
            ) {
                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("JSON書出", maxLines = 1)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("よみ・単語で検索") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Book,
                title = "ユーザー辞書は空です",
                subtitle = "右下の＋ボタンから「よみ」と「単語」を登録すると前方一致で予測候補に表示されます。"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.word, style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = entry.reading,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = entry.pos,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.deleteUserWord(entry.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete word")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserTemplatesTab(viewModel: SumireViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val templates by viewModel.userTemplates.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf<QuickSnippetCategory?>(null) }
    var visibilityOverrides by remember(settings.showTemplatePasswordsByDefault) {
        mutableStateOf<Map<Long, Boolean>>(emptyMap())
    }

    val sortedTemplates = remember(templates) {
        QuickSnippetSpec.sortByRecentUsage(
            items = templates,
            lastUsedAt = { it.lastUsedAt },
            createdAt = { it.createdAt },
            id = { it.id }
        )
    }
    val categories = remember(sortedTemplates) {
        QuickSnippetSpec.availableCategories(
            items = sortedTemplates,
            label = { it.label },
            reading = { it.reading }
        )
    }
    val activeCategory = selectedCategory?.takeIf { it in categories }
    val displayedTemplates = remember(sortedTemplates, activeCategory) {
        if (activeCategory == null) {
            sortedTemplates
        } else {
            sortedTemplates.filter {
                QuickSnippetSpec.resolveCategory(it.label, it.reading) == activeCategory
            }
        }
    }

    var showExportChoiceDialog by remember { mutableStateOf(false) }
    var showEncryptPassphraseDialog by remember { mutableStateOf(false) }
    var pendingEncryptedExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedImportRaw by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val report = viewModel.repository.exportTemplatesWithReport(includeSensitive = false)
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, report.json)
                        .getOrThrow()
                    report
                }.onSuccess { report ->
                    val message = if (report.excludedSensitiveCount > 0) {
                        "定型文をエクスポートしました（パスワード等 ${report.excludedSensitiveCount}件は保護のため除外）"
                    } else {
                        "定型文をエクスポートしました"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val encryptedExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val pass = pendingEncryptedExportPassphrase
        pendingEncryptedExportPassphrase = null
        if (uri != null && !pass.isNullOrEmpty()) {
            scope.launch {
                runCatching {
                    val encrypted = viewModel.repository.exportTemplatesEncrypted(pass)
                    com.kazumaproject.markdownhelperkeyboard.data.SafDocumentIo
                        .writeTextSafely(context, uri, encrypted)
                        .getOrThrow()
                }.onSuccess {
                    Toast.makeText(context, "暗号化して定型文（パスワード含む）を保存しました", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "暗号化保存に失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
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
                        if (EncryptedBackupCodec.isEncryptedEnvelope(raw)) {
                            pendingEncryptedImportRaw = raw
                        } else {
                            runCatching { viewModel.repository.importTemplatesJson(raw) }
                                .onSuccess { count ->
                                    Toast.makeText(context, "${count}件の定型文をインポートしました", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure { err ->
                                    Toast.makeText(context, "インポートに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "読み込みに失敗しました: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    if (showExportChoiceDialog) {
        ExportModeChoiceDialog(
            title = "定型文のエクスポート方式",
            onSelectPlaintext = {
                showExportChoiceDialog = false
                exportLauncher.launch("sumire-templates.json")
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
            title = "暗号化パスフレーズを設定",
            description = "復元時にこのパスフレーズが必要です。忘れると復号できません。",
            requireConfirmation = true,
            confirmButtonLabel = "保存先を選択",
            onConfirm = { pass ->
                showEncryptPassphraseDialog = false
                pendingEncryptedExportPassphrase = pass
                encryptedExportLauncher.launch("sumire-templates-encrypted.json")
            },
            onDismiss = { showEncryptPassphraseDialog = false }
        )
    }

    val encryptedRawToImport = pendingEncryptedImportRaw
    if (encryptedRawToImport != null) {
        PassphrasePromptDialog(
            title = "暗号化ファイルの復号",
            description = "エクスポート時に設定したパスフレーズを入力してください。",
            requireConfirmation = false,
            confirmButtonLabel = "復号して復元",
            onConfirm = { pass ->
                pendingEncryptedImportRaw = null
                scope.launch {
                    runCatching { viewModel.repository.importTemplatesEncrypted(encryptedRawToImport, pass) }
                        .onSuccess { count ->
                            Toast.makeText(context, "${count}件の定型文を復元しました", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure {
                            Toast.makeText(context, "復号に失敗しました。パスフレーズを確認してください", Toast.LENGTH_LONG).show()
                        }
                }
            },
            onDismiss = { pendingEncryptedImportRaw = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("インポート")
            }
            OutlinedButton(
                onClick = { showExportChoiceDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("エクスポート")
            }
        }

        if (sortedTemplates.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = activeCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("最近使った") },
                    modifier = Modifier.testTag("hub_template_tab_recent")
                )
                categories.forEach { category ->
                    FilterChip(
                        selected = activeCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) },
                        modifier = Modifier.testTag("hub_template_tab_${category.id}")
                    )
                }
            }
        }

        if (sortedTemplates.isEmpty()) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Filled.TextSnippet,
                title = "定型文（スニペット）はまだありません",
                subtitle = "「めーる」「じゅうしょ」「あいさつ」などの読みで全文一致呼び出しができます。"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(displayedTemplates, key = { it.id }) { tpl ->
                    val sensitive = QuickSnippetSpec.isSensitiveSnippet(tpl.label, tpl.reading)
                    val revealed = QuickSnippetSpec.isSensitiveRevealed(
                        defaultShowPasswords = settings.showTemplatePasswordsByDefault,
                        perItemOverride = visibilityOverrides[tpl.id]
                    )
                    val displayContent = QuickSnippetSpec.previewContent(
                        content = tpl.content,
                        sensitive = sensitive,
                        revealed = revealed
                    )
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = tpl.reading,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (tpl.label.isNotBlank()) {
                                        Text(tpl.label, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                Text(
                                    text = displayContent,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (sensitive) {
                                IconButton(
                                    onClick = {
                                        visibilityOverrides = visibilityOverrides + (tpl.id to !revealed)
                                    },
                                    modifier = Modifier.testTag("hub_template_reveal_${tpl.id}")
                                ) {
                                    Icon(
                                        imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (revealed) "Hide password" else "Show password"
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.deleteTemplate(tpl.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete template")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateOrderTab(viewModel: SumireViewModel) {
    val editor by viewModel.orderEditor.collectAsStateWithLifecycle()
    val savedGroups by viewModel.savedCandidateOrders.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("変換候補の優先順位ルールを作成", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = editor.reading,
                        onValueChange = { viewModel.updateOrderReading(it) },
                        label = { Text("読みを入力 (例: こうせい, きょう)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("order_reading_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = editor.scope == CandidateOrderScope.EXACT_INPUT,
                                onClick = { viewModel.updateOrderScope(CandidateOrderScope.EXACT_INPUT) }
                            )
                            Text("完全一致", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = editor.scope == CandidateOrderScope.LEXICAL_UNIT,
                                onClick = { viewModel.updateOrderScope(CandidateOrderScope.LEXICAL_UNIT) }
                            )
                            Text("文節・語単位", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (editor.orderedCandidates.isNotEmpty()) {
                        Text(
                            text = "上下ボタンで希望の並び順に調整して保存してください:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            editor.orderedCandidates.forEachIndexed { idx, cand ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            fontFamily = SumireMonoFont,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.width(28.dp)
                                        )
                                        Text(
                                            text = cand,
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.moveOrderCandidate(idx, -1) },
                                            enabled = idx > 0
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                                        }
                                        IconButton(
                                            onClick = { viewModel.moveOrderCandidate(idx, 1) },
                                            enabled = idx < editor.orderedCandidates.lastIndex
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { viewModel.saveCandidateOrderRule() },
                            modifier = Modifier.fillMaxWidth().testTag("save_candidate_order_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("この並び順ルールを保存")
                        }
                    }
                }
            }
        }

        item {
            Text("保存済みのルール (${savedGroups.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (savedGroups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.SortByAlpha,
                    title = "保存済みルールはありません",
                    subtitle = "よく使う同音異義語の表示順を固定できます。"
                )
            }
        } else {
            items(savedGroups) { group ->
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${group.input} (${group.scope.name})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = group.candidates.joinToString(" → "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.editSavedOrderRule(group) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit rule")
                        }
                        IconButton(onClick = { viewModel.deleteCandidateOrderRule(group) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete rule")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnedWordsTab(viewModel: SumireViewModel) {
    val learned by viewModel.learnedWords.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("学習済み候補 (${learned.size})", style = MaterialTheme.typography.titleMedium)
            if (learned.isNotEmpty()) {
                OutlinedButton(onClick = { viewModel.clearLearnedWords() }) {
                    Text("すべてリセット")
                }
            }
        }

        if (learned.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Psychology,
                title = "学習履歴はまだありません",
                subtitle = "変換候補を選択すると端末内に学習データが保存され、次回の変換順位に反映されます。"
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(learned, key = { it.id }) { item ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.surface, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "よみ: ${item.reading} • 使用回数: ${item.usageCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteLearnedWord(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete learned word")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddUserWordDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var reading by remember { mutableStateOf("") }
    var word by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf("名詞") }
    val posOptions = listOf("名詞", "人名", "地名", "動詞", "記号・その他")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ユーザー辞書に登録") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reading,
                    onValueChange = { reading = it },
                    label = { Text("よみ (ひらがな)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_word_reading_input")
                )
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("単語") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_word_surface_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    posOptions.take(3).forEach { opt ->
                        FilterChip(
                            selected = pos == opt,
                            onClick = { pos = opt },
                            label = { Text(opt) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(reading, word, pos) },
                enabled = reading.isNotBlank() && word.isNotBlank(),
                modifier = Modifier.testTag("user_word_save_button")
            ) { Text("登録") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}

@Composable
private fun AddTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var reading by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("定型文（スニペット）を登録") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reading,
                    onValueChange = { reading = it },
                    label = { Text("呼び出し読み (例: めーる)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("ラベル (任意)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("挿入する文章") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(reading, content, label) },
                enabled = reading.isNotBlank() && content.isNotBlank()
            ) { Text("登録") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("キャンセル") }
        }
    )
}
