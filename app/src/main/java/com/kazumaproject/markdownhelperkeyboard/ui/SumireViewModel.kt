package com.kazumaproject.markdownhelperkeyboard.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kazumaproject.markdownhelperkeyboard.SumireApplication
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.CandidateOrderScope
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.SavedCandidateOrderGroup
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.EditorTextConnection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing.TextEditingPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardHorizontalAlignment
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeColorSlot
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeyboardEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.UserTemplateEntity
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import com.kazumaproject.markdownhelperkeyboard.keyboard.ImeTarget
import com.kazumaproject.markdownhelperkeyboard.keyboard.KeyboardController
import com.kazumaproject.markdownhelperkeyboard.keyboard.defaultCustomTemplateKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

data class CandidateOrderEditorState(
    val reading: String = "",
    val scope: CandidateOrderScope = CandidateOrderScope.EXACT_INPUT,
    val orderedCandidates: List<String> = emptyList()
)

class SumireViewModel(
    private val app: SumireApplication
) : ViewModel() {

    val repository = app.repository
    val preferences = app.preferences
    val dictionaryStore = app.dictionaryStore
    val conversionEngine = app.conversionEngine

    val settings: StateFlow<SumireSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SumireSettings())

    val systemDictionaryLoaded: StateFlow<Boolean> = app.systemDictionaryLoaded

    val userDictionary: StateFlow<List<UserDictionaryEntity>> = repository.userDictionaryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTemplates: StateFlow<List<UserTemplateEntity>> = repository.userTemplatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learnedWords: StateFlow<List<LearnedWordEntity>> = repository.learnedWordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCandidateOrders: StateFlow<List<SavedCandidateOrderGroup>> = repository.savedCandidateOrdersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customKeyboards: StateFlow<List<CustomKeyboardEntity>> = repository.customKeyboardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clipboardHistory: StateFlow<List<ClipboardHistoryItem>> = repository.clipboardHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _sandboxField = MutableStateFlow(TextFieldValue(""))
    val sandboxField: StateFlow<TextFieldValue> = _sandboxField.asStateFlow()

    private val _composingSpan = MutableStateFlow(0 to 0)
    val composingSpan: StateFlow<Pair<Int, Int>> = _composingSpan.asStateFlow()

    private val _orderEditor = MutableStateFlow(CandidateOrderEditorState())
    val orderEditor: StateFlow<CandidateOrderEditorState> = _orderEditor.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val keyboardController = KeyboardController(
        scope = viewModelScope,
        engine = conversionEngine,
        dictStore = dictionaryStore,
        repository = repository,
        persistRecentSymbols = preferences::updateRecentSymbols,
        persistNumberPadFullWidth = preferences::updateNumberPadFullWidthDigits,
        persistOneHandedMode = preferences::updateOneHandedMode
    )

    private var openAppSettingsHandler: (() -> Unit)? = null

    fun setOpenAppSettingsHandler(handler: (() -> Unit)?) {
        openAppSettingsHandler = handler
    }

    private var composingStartIndex: Int = -1
    private var composingLength: Int = 0

    private val sandboxTarget = object : ImeTarget {
        override fun setComposingText(text: String) {
            val current = _sandboxField.value
            val baseText = current.text
            if (composingStartIndex < 0 || composingStartIndex + composingLength > baseText.length) {
                val cursor = current.selection.start.coerceIn(0, baseText.length)
                composingStartIndex = cursor
                composingLength = 0
            }
            val before = baseText.substring(0, composingStartIndex)
            val after = baseText.substring(composingStartIndex + composingLength)
            val updated = before + text + after
            val newCursor = composingStartIndex + text.length
            composingLength = text.length
            _composingSpan.value = if (text.isEmpty()) (0 to 0) else (composingStartIndex to newCursor)
            _sandboxField.value = TextFieldValue(updated, TextRange(newCursor))
        }

        override fun commitText(text: String) {
            val current = _sandboxField.value
            val baseText = current.text
            val start: Int
            val end: Int
            if (composingStartIndex >= 0 && composingStartIndex + composingLength <= baseText.length) {
                start = composingStartIndex
                end = composingStartIndex + composingLength
            } else {
                start = current.selection.min.coerceIn(0, baseText.length)
                end = current.selection.max.coerceIn(0, baseText.length)
            }
            val updated = baseText.substring(0, start) + text + baseText.substring(end)
            val newCursor = start + text.length
            composingStartIndex = -1
            composingLength = 0
            _composingSpan.value = 0 to 0
            _sandboxField.value = TextFieldValue(updated, TextRange(newCursor))
        }

        override fun deleteBeforeCursor() {
            val current = _sandboxField.value
            val text = current.text
            val selStart = current.selection.min.coerceIn(0, text.length)
            val selEnd = current.selection.max.coerceIn(0, text.length)
            if (selStart != selEnd) {
                val updated = text.removeRange(selStart, selEnd)
                _sandboxField.value = TextFieldValue(updated, TextRange(selStart))
            } else if (selStart > 0) {
                val updated = text.removeRange(selStart - 1, selStart)
                _sandboxField.value = TextFieldValue(updated, TextRange(selStart - 1))
            }
        }

        override fun moveCursor(delta: Int) {
            val current = _sandboxField.value
            val pos = (current.selection.end + delta).coerceIn(0, current.text.length)
            _sandboxField.value = current.copy(selection = TextRange(pos))
        }

        override fun sendEnter() {
            commitText("\n")
        }

        override val editorConnection: EditorTextConnection = object : EditorTextConnection {
            override fun beginBatchEdit() {}
            override fun endBatchEdit() {}

            override fun getTextBeforeCursor(maxChars: Int): String {
                val current = _sandboxField.value
                val start = current.selection.min.coerceIn(0, current.text.length)
                val from = (start - maxChars).coerceAtLeast(0)
                return current.text.substring(from, start)
            }

            override fun getTextAfterCursor(maxChars: Int): String {
                val current = _sandboxField.value
                val end = current.selection.max.coerceIn(0, current.text.length)
                val to = (end + maxChars).coerceAtMost(current.text.length)
                return current.text.substring(end, to)
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                val current = _sandboxField.value
                val text = current.text
                val selStart = current.selection.min.coerceIn(0, text.length)
                val selEnd = current.selection.max.coerceIn(0, text.length)
                val delStart = (selStart - beforeLength).coerceAtLeast(0)
                val delEnd = (selEnd + afterLength).coerceAtMost(text.length)
                val updated = text.substring(0, delStart) + text.substring(selStart, selEnd) + text.substring(delEnd)
                _sandboxField.value = TextFieldValue(updated, TextRange(delStart))
                return true
            }

            override fun commitText(text: String, newCursorPosition: Int) {
                val current = _sandboxField.value
                val baseText = current.text
                val selStart = current.selection.min.coerceIn(0, baseText.length)
                val selEnd = current.selection.max.coerceIn(0, baseText.length)
                val updated = baseText.substring(0, selStart) + text + baseText.substring(selEnd)
                val cursor = if (newCursorPosition > 0) selStart + text.length else selStart
                _sandboxField.value = TextFieldValue(updated, TextRange(cursor))
            }

            override fun getDocumentLength(): Int = _sandboxField.value.text.length

            override fun getCursorPosition(): Int {
                val current = _sandboxField.value
                return current.selection.min.coerceIn(0, current.text.length)
            }

            private var sandboxSelectionAnchor: Int = 0

            override fun performSelectAll(): Boolean {
                val len = _sandboxField.value.text.length
                sandboxSelectionAnchor = 0
                _sandboxField.value = _sandboxField.value.copy(selection = TextRange(0, len))
                return true
            }

            override fun performCopy(): Boolean {
                val current = _sandboxField.value
                val start = current.selection.min.coerceIn(0, current.text.length)
                val end = current.selection.max.coerceIn(0, current.text.length)
                val selected = current.text.substring(start, end)
                if (selected.isEmpty()) return false
                copyToSystemClipboard(selected, saveToHistory = true)
                return true
            }

            override fun performCut(): Boolean {
                val current = _sandboxField.value
                val start = current.selection.min.coerceIn(0, current.text.length)
                val end = current.selection.max.coerceIn(0, current.text.length)
                val selected = current.text.substring(start, end)
                if (selected.isEmpty()) return false
                copyToSystemClipboard(selected, saveToHistory = true)
                val updated = current.text.removeRange(start, end)
                sandboxSelectionAnchor = start
                _sandboxField.value = TextFieldValue(updated, TextRange(start))
                return true
            }

            override fun performPaste(): Boolean {
                val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(app)?.toString().orEmpty()
                if (clipText.isEmpty()) return false
                commitText(clipText, 1)
                return true
            }

            override fun stepCursor(
                deltaHorizontal: Int,
                deltaLines: Int,
                toStart: Boolean,
                toEnd: Boolean,
                extendSelection: Boolean
            ): Boolean {
                val current = _sandboxField.value
                if (!extendSelection || current.selection.collapsed) {
                    sandboxSelectionAnchor = current.selection.start
                }
                val result = TextEditingPolicy.applyCursorStep(
                    text = current.text,
                    selectionStart = current.selection.start,
                    selectionEnd = current.selection.end,
                    anchorIndex = sandboxSelectionAnchor,
                    selectionMode = extendSelection,
                    deltaHorizontal = deltaHorizontal,
                    deltaLines = deltaLines,
                    moveToStart = toStart,
                    moveToEnd = toEnd
                )
                sandboxSelectionAnchor = result.anchor
                _sandboxField.value = current.copy(selection = TextRange(result.rangeStart, result.rangeEnd))
                return true
            }
        }

        override fun showNotice(message: String) {
            showMessage(message)
        }

        override fun requestVoiceInput(): Boolean {
            showMessage("音声入力への切替は実際のキーボード（IME）入力時に動作します")
            return false
        }

        override fun openAppSettings() {
            openAppSettingsHandler?.invoke()
        }
    }

    init {
        keyboardController.attachTarget(sandboxTarget)
        viewModelScope.launch {
            settings.collect { s ->
                keyboardController.updateSettings(s)
            }
        }
        viewModelScope.launch {
            systemDictionaryLoaded.collect {
                keyboardController.refreshDrawers()
            }
        }
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val imm = app.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = app.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } ?: false
        val defaultIme = Settings.Secure.getString(app.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val selected = defaultIme.startsWith("$pkg/")
        _imeStatus.value = ImeStatus(isEnabled = enabled, isSelected = selected)
    }

    fun updateSandboxFieldDirect(value: TextFieldValue) {
        if (keyboardController.state.value.fullComposingDisplay.isNotEmpty()) {
            keyboardController.clearComposing()
        }
        composingStartIndex = -1
        composingLength = 0
        _composingSpan.value = 0 to 0
        _sandboxField.value = value
    }

    fun clearSandbox() {
        keyboardController.clearComposing()
        composingStartIndex = -1
        composingLength = 0
        _composingSpan.value = 0 to 0
        _sandboxField.value = TextFieldValue("")
    }

    fun insertSandboxPromptSample(text: String) {
        clearSandbox()
        keyboardController.setMode(
            if (text.any { it in 'a'..'z' || it in '0'..'9' }) KeyboardInputMode.QWERTY_ENGLISH
            else KeyboardInputMode.TENKEY_FLICK
        )
        if (text.all { it.code < 128 }) {
            text.forEach { keyboardController.onRomajiChar(it) }
        } else {
            text.forEach { keyboardController.onTenKeyCharacter(it.toString()) }
        }
    }

    fun copyToSystemClipboard(text: String, saveToHistory: Boolean = true) {
        if (text.isBlank()) return
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Sumire", text))
        if (saveToHistory) {
            viewModelScope.launch { repository.addClipboardText(text) }
        }
        showMessage("クリップボードにコピーしました")
    }

    fun captureSystemClipboard() {
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(app)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
            showMessage("システムのクリップボードは空です")
        } else {
            viewModelScope.launch {
                repository.addClipboardText(text)
                showMessage("クリップボードから履歴に追加しました")
            }
        }
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    // --- User Dictionary & Templates ---
    fun addUserWord(reading: String, word: String, pos: String) {
        viewModelScope.launch {
            repository.addUserWord(reading, word, pos)
            showMessage("単語を登録しました")
        }
    }

    fun deleteUserWord(id: Long) {
        viewModelScope.launch { repository.deleteUserWord(id) }
    }

    fun addTemplate(reading: String, content: String, label: String) {
        viewModelScope.launch {
            runCatching {
                repository.addTemplate(reading, content, label)
            }.onSuccess {
                showMessage("定型文を登録しました")
            }.onFailure { err ->
                showMessage(err.message ?: "定型文の保存に失敗しました")
            }
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    fun deleteLearnedWord(id: Long) {
        viewModelScope.launch { repository.deleteLearnedWord(id) }
    }

    fun clearLearnedWords() {
        viewModelScope.launch {
            repository.clearLearnedWords()
            showMessage("学習データをリセットしました")
        }
    }

    // --- Candidate Order Override Editor ---
    fun updateOrderReading(reading: String) {
        _orderEditor.update { it.copy(reading = reading) }
        if (reading.isBlank()) {
            _orderEditor.update { it.copy(orderedCandidates = emptyList()) }
            return
        }
        viewModelScope.launch {
            val cands = conversionEngine.convert(reading.trim(), settings.value)
            _orderEditor.update { cur ->
                if (cur.reading == reading) {
                    cur.copy(orderedCandidates = cands.map { it.string }.distinct().take(16))
                } else cur
            }
        }
    }

    fun updateOrderScope(scope: CandidateOrderScope) {
        _orderEditor.update { it.copy(scope = scope) }
    }

    fun moveOrderCandidate(index: Int, delta: Int) {
        _orderEditor.update { cur ->
            val list = cur.orderedCandidates.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update cur
            val item = list.removeAt(index)
            list.add(target, item)
            cur.copy(orderedCandidates = list)
        }
    }

    fun editSavedOrderRule(group: SavedCandidateOrderGroup) {
        _orderEditor.value = CandidateOrderEditorState(
            reading = group.input,
            scope = group.scope,
            orderedCandidates = group.candidates
        )
    }

    fun saveCandidateOrderRule() {
        val state = _orderEditor.value
        if (state.reading.isBlank() || state.orderedCandidates.isEmpty()) return
        viewModelScope.launch {
            repository.saveCandidateOrder(state.reading, state.scope, state.orderedCandidates)
            showMessage("「${state.reading}」の候補順序を保存しました")
        }
    }

    fun deleteCandidateOrderRule(group: SavedCandidateOrderGroup) {
        viewModelScope.launch {
            repository.deleteCandidateOrderRule(group.input, group.scope)
        }
    }

    // --- Custom Keyboards ---
    fun createCustomKeyboard(name: String, columns: Int, rows: Int, fromTenKeyTemplate: Boolean) {
        viewModelScope.launch {
            val keys = if (fromTenKeyTemplate && columns == 3 && rows == 3) {
                defaultCustomTemplateKeys()
            } else {
                List(columns * rows) { idx ->
                    CustomKeySpec(
                        index = idx,
                        label = "${idx + 1}",
                        tapOutput = "${idx + 1}"
                    )
                }
            }
            repository.saveCustomKeyboard(name = name, columns = columns, rows = rows, keys = keys, activate = true)
            showMessage("カスタムキーボード「$name」を作成しました")
        }
    }

    fun updateCustomKeyboardKey(entity: CustomKeyboardEntity, updatedSpec: CustomKeySpec) {
        viewModelScope.launch {
            val list = repository.decodeCustomKeys(entity.keysJson).toMutableList()
            val idx = list.indexOfFirst { it.index == updatedSpec.index }
            if (idx >= 0) {
                list[idx] = updatedSpec
                repository.saveCustomKeyboard(
                    id = entity.id,
                    name = entity.name,
                    columns = entity.columns,
                    rows = entity.rows,
                    keys = list,
                    activate = entity.isActive
                )
            }
        }
    }

    fun activateCustomKeyboard(id: Long) {
        viewModelScope.launch {
            repository.activateCustomKeyboard(id)
            keyboardController.setMode(KeyboardInputMode.CUSTOM)
            showMessage("カスタムキーボードを有効化しました")
        }
    }

    fun duplicateCustomKeyboard(entity: CustomKeyboardEntity) {
        viewModelScope.launch {
            val keys = repository.decodeCustomKeys(entity.keysJson)
            repository.saveCustomKeyboard(
                name = "${entity.name} コピー",
                columns = entity.columns,
                rows = entity.rows,
                keys = keys,
                activate = true
            )
            showMessage("「${entity.name}」を複製しました")
        }
    }

    fun renameCustomKeyboard(entity: CustomKeyboardEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val keys = repository.decodeCustomKeys(entity.keysJson)
            repository.saveCustomKeyboard(
                id = entity.id,
                name = trimmed,
                columns = entity.columns,
                rows = entity.rows,
                keys = keys,
                activate = entity.isActive
            )
        }
    }

    fun createPresetCustomKeyboard(presetId: String) {
        viewModelScope.launch {
            val (name, cols, rows, keys) = when (presetId) {
                "markdown" -> QuadCustom(
                    "記号 & Markdown 3×3",
                    3,
                    3,
                    listOf(
                        CustomKeySpec(0, "#見出", "# ", "## ", "### ", "- ", "- [ ] "),
                        CustomKeySpec(1, "**太字**", "**", "*", "~~", "`", "```\n"),
                        CustomKeySpec(2, "括弧", "「", "」", "（", "）", "【"),
                        CustomKeySpec(3, "矢印", "→", "←", "↑", "↓", "⇒"),
                        CustomKeySpec(4, "記号", "・", "…", "※", "〜", "★"),
                        CustomKeySpec(5, "数式", "+", "-", "*", "/", "="),
                        CustomKeySpec(6, "URL", "https://", "[", "]", "(", ")"),
                        CustomKeySpec(7, "句読", "、", "。", "？", "！", "："),
                        CustomKeySpec(8, "挨拶", "お世話になっております。", "よろしくお願いいたします。", "ありがとうございます。", "承知いたしました。", "お疲れ様です。")
                    )
                )
                else -> QuadCustom(
                    "標準かな 3×3",
                    3,
                    3,
                    defaultCustomTemplateKeys()
                )
            }
            repository.saveCustomKeyboard(name = name, columns = cols, rows = rows, keys = keys, activate = true)
            keyboardController.setMode(KeyboardInputMode.CUSTOM)
            showMessage("プリセット「$name」を作成しました")
        }
    }

    fun deleteCustomKeyboard(id: Long) {
        viewModelScope.launch { repository.deleteCustomKeyboard(id) }
    }

    // --- Clipboard ---
    fun addManualClipboard(text: String) {
        viewModelScope.launch {
            repository.addClipboardText(text)
            showMessage("クリップボード履歴に保存しました")
        }
    }

    fun toggleClipboardPin(item: ClipboardHistoryItem) {
        viewModelScope.launch {
            repository.toggleClipboardPin(item)
            showMessage(if (item.isPinned) "ピン止めを解除しました" else "ピン止め固定しました")
        }
    }

    fun updateClipboardText(item: ClipboardHistoryItem, text: String) {
        viewModelScope.launch { repository.updateClipboardText(item, text) }
    }

    fun deleteClipboardItem(item: ClipboardHistoryItem) {
        viewModelScope.launch { repository.deleteClipboardItem(item) }
    }

    fun clearUnpinnedClipboard() {
        viewModelScope.launch {
            val count = repository.clearUnpinnedClipboard()
            showMessage("未固定の履歴を${count}件削除しました")
        }
    }

    fun clearAllClipboard() {
        viewModelScope.launch {
            repository.clearAllClipboard()
            showMessage("クリップボード履歴をすべて削除しました")
        }
    }

    // --- Settings ---
    fun setThemePreset(preset: SumireThemePreset) = viewModelScope.launch { preferences.updateTheme(preset) }
    fun setCustomThemeColor(slot: CustomThemeColorSlot, argb: Int) =
        viewModelScope.launch { preferences.updateCustomThemeColor(slot, argb) }
    fun resetCustomThemeProfile() = viewModelScope.launch { preferences.resetCustomThemeProfile() }
    fun setDefaultMode(mode: KeyboardInputMode) = viewModelScope.launch { preferences.updateDefaultMode(mode) }
    fun setModeEnabled(mode: KeyboardInputMode, enabled: Boolean) = viewModelScope.launch { preferences.updateModeEnabled(mode, enabled) }
    fun setTenKeyInputStyle(style: TenKeyInputStyle) = viewModelScope.launch { preferences.updateTenKeyInputStyle(style) }
    fun setTenKeyLeftKeyAction(action: TenKeyLeftKeyAction) = viewModelScope.launch { preferences.updateTenKeyLeftKeyAction(action) }
    fun setKanaKatakanaSwitchMode(mode: KanaKatakanaSwitchMode) = viewModelScope.launch { preferences.updateKanaKatakanaSwitchMode(mode) }
    fun setQwertyAbcOffRomajiBehavior(behavior: QwertyAbcOffRomajiBehavior) =
        viewModelScope.launch { preferences.updateQwertyAbcOffRomajiBehavior(behavior) }
    fun setQwertyFlickUpMode(mode: com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickUpMode) =
        viewModelScope.launch { preferences.updateQwertyFlickUpMode(mode) }
    fun setKeyHeight(heightDp: Float) = viewModelScope.launch { preferences.updateKeyHeight(heightDp) }
    fun setTenKeySideColumnWeight(weight: Float) =
        viewModelScope.launch { preferences.updateTenKeySideColumnWeight(weight) }
    fun setKeyboardBottomOffsetDp(offsetDp: Float) =
        viewModelScope.launch { preferences.updateKeyboardBottomOffsetDp(offsetDp) }
    fun setKeyboardSideMarginDp(marginDp: Float) =
        viewModelScope.launch { preferences.updateKeyboardSideMarginDp(marginDp) }
    fun setKeyboardHorizontalAlignment(alignment: KeyboardHorizontalAlignment) =
        viewModelScope.launch { preferences.updateKeyboardHorizontalAlignment(alignment) }
    fun setOneHandedMode(mode: OneHandedMode) =
        viewModelScope.launch { preferences.updateOneHandedMode(mode) }
    fun resetKeyboardPosition() = viewModelScope.launch { preferences.resetKeyboardPosition() }
    fun setFlickSensitivity(sensDp: Float) = viewModelScope.launch { preferences.updateFlickSensitivity(sensDp) }
    fun setTouchOffsetXDp(offsetDp: Float) = viewModelScope.launch { preferences.updateTouchOffsetXDp(offsetDp) }
    fun setTouchOffsetYDp(offsetDp: Float) = viewModelScope.launch { preferences.updateTouchOffsetYDp(offsetDp) }
    fun resetTouchOffsetDp() = viewModelScope.launch { preferences.resetTouchOffsetDp() }
    fun setDeleteLongFlickExtraDp(extraDp: Float) = viewModelScope.launch { preferences.updateDeleteLongFlickExtraDp(extraDp) }
    fun setSpaceSwipeStepDp(stepDp: Float) = viewModelScope.launch { preferences.updateSpaceSwipeStepDp(stepDp) }
    fun setBoolSetting(key: String, value: Boolean) = viewModelScope.launch { preferences.updateBooleanSetting(key, value) }

    fun saveSettings(updated: SumireSettings) {
        viewModelScope.launch {
            preferences.restoreSettings(updated, preserveRecentSymbols = true)
            showMessage("設定を保存しました")
        }
    }

    class Factory(private val app: SumireApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SumireViewModel(app) as T
    }

    private data class QuadCustom(
        val name: String,
        val cols: Int,
        val rows: Int,
        val keys: List<CustomKeySpec>
    )
}
