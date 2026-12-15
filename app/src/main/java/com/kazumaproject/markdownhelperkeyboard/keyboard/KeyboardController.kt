package com.kazumaproject.markdownhelperkeyboard.keyboard

import com.kazumaproject.core.domain.extensions.cycleKanaModifier
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.engine.JapaneseConversionEngine
import com.kazumaproject.markdownhelperkeyboard.converter.engine.RomajiConverter
import com.kazumaproject.markdownhelperkeyboard.converter.engine.SumireDictionaryStore
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.BackspaceGestureCoordinator
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.DeleteHapticType
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.EditorTextConnection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.FullDeleteController
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadCoordinator
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadFlickDirection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadKeySpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyLayoutSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertySubMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolHistoryManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolGenre
import com.kazumaproject.markdownhelperkeyboard.data.SumireRepository
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeyboardEntity
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DrawerTab(val label: String) {
    RECENT("最近"),
    EMOJI("絵文字"),
    KAOMOJI("顔文字"),
    SYMBOL("記号"),
    CLIPBOARD("クリップボード"),
    MARKDOWN("Markdown")
}

interface ImeTarget {
    fun setComposingText(text: String)
    fun commitText(text: String)
    fun deleteBeforeCursor()
    fun moveCursor(delta: Int)
    fun sendEnter()
    val editorConnection: EditorTextConnection? get() = null
    fun showNotice(message: String) {}
}

data class KeyboardUiState(
    val mode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    val enabledModes: Set<KeyboardInputMode> = InputModeManager.DEFAULT_ENABLED_MODES,
    val composingReading: String = "",
    val pendingRomaji: String = "",
    val candidates: List<Candidate> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val isShift: Boolean = false,
    val isCapsLock: Boolean = false,
    val isSymbolDrawerOpen: Boolean = false,
    val activeDrawerTab: DrawerTab = DrawerTab.EMOJI,
    val emojiList: List<String> = emptyList(),
    val emoticonList: List<String> = emptyList(),
    val symbolList: List<String> = emptyList(),
    val emojiGenres: List<SymbolGenre> = SymbolCatalog.EMOJI_GENRES,
    val kaomojiGenres: List<SymbolGenre> = SymbolCatalog.KAOMOJI_GENRES,
    val symbolGenres: List<SymbolGenre> = SymbolCatalog.SYMBOL_GENRES,
    val recentSymbols: List<RecentSymbolEntry> = emptyList(),
    val isNumberPadActive: Boolean = false,
    val numberPadFullWidthDigits: Boolean = false,
    val qwertySubMode: QwertySubMode = QwertySubMode.LETTERS,
    val clipboardItems: List<ClipboardHistoryItem> = emptyList(),
    val activeCustomKeyboard: CustomKeyboardEntity? = null,
    val customKeys: List<CustomKeySpec> = emptyList(),
    val lastCommittedText: String = "",
    val isSystemDictReady: Boolean = false
) {
    val fullComposingDisplay: String get() = composingReading + pendingRomaji
}

class KeyboardController(
    private val scope: CoroutineScope,
    private val engine: JapaneseConversionEngine,
    private val dictStore: SumireDictionaryStore,
    private val repository: SumireRepository,
    private val persistRecentSymbols: (suspend (List<RecentSymbolEntry>) -> Unit)? = null,
    private val persistNumberPadFullWidth: (suspend (Boolean) -> Unit)? = null
) {
    private val _state = MutableStateFlow(KeyboardUiState())
    val state: StateFlow<KeyboardUiState> = _state.asStateFlow()

    private val fullDeleteController = FullDeleteController()
    private val backspaceCoordinator = BackspaceGestureCoordinator(fullDeleteController)
    private val numberPadCoordinator = NumberPadCoordinator()

    private var currentSettings = SumireSettings()
    private var convertJob: Job? = null
    private var target: ImeTarget? = null
    private var pendingRecentWrites: Int = 0
    private var pendingFullWidthWrites: Int = 0

    init {
        scope.launch {
            repository.clipboardHistoryFlow.collect { items ->
                _state.update { it.copy(clipboardItems = items) }
            }
        }
        scope.launch {
            repository.activeCustomKeyboardFlow.collect { custom ->
                val keys = custom?.let { repository.decodeCustomKeys(it.keysJson) }.orEmpty()
                _state.update {
                    it.copy(activeCustomKeyboard = custom, customKeys = keys)
                }
            }
        }
    }

    fun attachTarget(imeTarget: ImeTarget) {
        target = imeTarget
        refreshDrawers()
    }

    fun updateSettings(settings: SumireSettings) {
        val sanitizedEnabled = InputModeManager.sanitizeEnabledModes(settings.enabledModes)
        val safeDefault = InputModeManager.resolveValidMode(settings.defaultMode, sanitizedEnabled)
        val modeChanged = currentSettings.defaultMode != safeDefault && _state.value.fullComposingDisplay.isEmpty()
        currentSettings = settings.copy(defaultMode = safeDefault, enabledModes = sanitizedEnabled)

        val allowTemporaryRomaji =
            !modeChanged &&
                _state.value.mode == KeyboardInputMode.QWERTY_ROMAJI &&
                settings.qwertyAbcOffRomajiBehavior == QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI &&
                KeyboardInputMode.QWERTY_ENGLISH in sanitizedEnabled
        val candidateMode = if (modeChanged) safeDefault else _state.value.mode
        val resolvedMode = if (allowTemporaryRomaji) {
            KeyboardInputMode.QWERTY_ROMAJI
        } else {
            InputModeManager.resolveValidMode(candidateMode, sanitizedEnabled, safeDefault)
        }
        if (_state.value.mode != resolvedMode && _state.value.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        numberPadCoordinator.syncBaseMode(resolvedMode)
        if (pendingFullWidthWrites == 0) {
            numberPadCoordinator.syncFullWidthSetting(settings.numberPadFullWidthDigits)
        }
        _state.update { cur ->
            cur.copy(
                mode = resolvedMode,
                enabledModes = sanitizedEnabled,
                recentSymbols = if (pendingRecentWrites == 0) settings.recentSymbols else cur.recentSymbols,
                numberPadFullWidthDigits = numberPadCoordinator.state.fullWidthDigits,
                isSystemDictReady = dictStore.isSystemReady
            )
        }
        refreshDrawers()
    }

    fun refreshDrawers() {
        _state.update {
            it.copy(
                emojiList = dictStore.emojiGallery.ifEmpty { DEFAULT_EMOJIS },
                emoticonList = dictStore.emoticonGallery.ifEmpty { DEFAULT_KAOMOJI },
                symbolList = dictStore.symbolGallery.ifEmpty { DEFAULT_SYMBOLS },
                emojiGenres = SymbolCatalog.buildGenres(SymbolCategory.EMOJI, dictStore.emojiGallery),
                kaomojiGenres = SymbolCatalog.buildGenres(SymbolCategory.KAOMOJI, dictStore.emoticonGallery),
                symbolGenres = SymbolCatalog.buildGenres(SymbolCategory.SYMBOL, dictStore.symbolGallery),
                isSystemDictReady = dictStore.isSystemReady
            )
        }
    }

    fun setMode(mode: KeyboardInputMode) {
        switchToModeInternal(mode, allowDisabledTarget = false)
    }

    private fun switchToModeInternal(mode: KeyboardInputMode, allowDisabledTarget: Boolean) {
        val enabled = InputModeManager.sanitizeEnabledModes(currentSettings.enabledModes)
        val targetMode = if (allowDisabledTarget) {
            mode
        } else {
            if (mode !in enabled && _state.value.mode in enabled) {
                return
            }
            InputModeManager.resolveDirectSwitch(_state.value.mode, mode, enabled)
        }
        commitComposingRaw()
        numberPadCoordinator.syncBaseMode(targetMode)
        numberPadCoordinator.setNumberPadActive(false, hasComposingText = false) {}
        _state.update {
            it.copy(
                mode = targetMode,
                isNumberPadActive = false,
                isSymbolDrawerOpen = false,
                qwertySubMode = QwertySubMode.LETTERS
            )
        }
    }

    fun setNumberPadActive(active: Boolean) {
        val next = numberPadCoordinator.setNumberPadActive(
            active = active,
            hasComposingText = _state.value.fullComposingDisplay.isNotEmpty(),
            commitComposing = ::commitComposingRaw
        )
        _state.update {
            it.copy(
                isNumberPadActive = next.isNumberPadActive,
                isSymbolDrawerOpen = if (next.isNumberPadActive) false else it.isSymbolDrawerOpen
            )
        }
    }

    fun toggleNumberPad() {
        setNumberPadActive(!_state.value.isNumberPadActive)
    }

    fun applyEditorInputType(inputType: Int, restarting: Boolean = false) {
        val next = numberPadCoordinator.applyEditorInputType(
            inputType = inputType,
            restarting = restarting,
            hasComposingText = _state.value.fullComposingDisplay.isNotEmpty(),
            commitComposing = ::commitComposingRaw
        )
        _state.update {
            it.copy(
                isNumberPadActive = next.isNumberPadActive,
                isSymbolDrawerOpen = if (next.isNumberPadActive) false else it.isSymbolDrawerOpen
            )
        }
    }

    fun onNumberPadKey(spec: NumberPadKeySpec, dir: NumberPadFlickDirection) {
        val out = numberPadCoordinator.resolveKeyOutput(spec, dir)
        commitDirectText(out)
    }

    fun toggleNumberPadFullWidth() {
        val next = numberPadCoordinator.toggleFullWidthDigits()
        _state.update { it.copy(numberPadFullWidthDigits = next) }
        val persister = persistNumberPadFullWidth ?: return
        pendingFullWidthWrites++
        scope.launch {
            try {
                persister(next)
            } finally {
                pendingFullWidthWrites = (pendingFullWidthWrites - 1).coerceAtLeast(0)
            }
        }
    }

    fun cycleMode() {
        val next = InputModeManager.nextCycledMode(_state.value.mode, currentSettings.enabledModes)
        setMode(next)
    }

    fun toggleDrawer(tab: DrawerTab? = null) {
        refreshDrawers()
        _state.update { cur ->
            if (tab == null) {
                cur.copy(isSymbolDrawerOpen = !cur.isSymbolDrawerOpen)
            } else if (cur.isSymbolDrawerOpen && cur.activeDrawerTab == tab) {
                cur.copy(isSymbolDrawerOpen = false)
            } else {
                cur.copy(isSymbolDrawerOpen = true, activeDrawerTab = tab)
            }
        }
    }

    fun onTenKeyCharacter(ch: String) {
        if (ch.isEmpty()) return
        backspaceCoordinator.clearUndoHistory()
        val newReading = _state.value.composingReading + ch
        updateComposing(newReading, "")
    }

    fun onDakutenCycle() {
        val cur = _state.value.composingReading
        if (cur.isEmpty()) return
        backspaceCoordinator.clearUndoHistory()
        val last = cur.last()
        val cycled = last.cycleKanaModifier()
        if (cycled != last) {
            updateComposing(cur.dropLast(1) + cycled, "")
        }
    }

    fun onRomajiChar(ch: Char) {
        backspaceCoordinator.clearUndoHistory()
        if (_state.value.mode == KeyboardInputMode.QWERTY_ENGLISH) {
            val out = if (_state.value.isShift || _state.value.isCapsLock) ch.uppercaseChar() else ch
            val newReading = _state.value.composingReading + out
            if (_state.value.isShift && !_state.value.isCapsLock) {
                _state.update { it.copy(isShift = false) }
            }
            updateComposing(newReading, "")
            return
        }

        val step = RomajiConverter.processChar(_state.value.pendingRomaji, ch)
        val newReading = _state.value.composingReading + step.committedKana
        updateComposing(newReading, step.pendingRomaji)
    }

    fun toggleQwertySymbolMode() {
        _state.update { cur ->
            cur.copy(qwertySubMode = QwertyLayoutSpec.toggleSymbolSubMode(cur.qwertySubMode))
        }
    }

    fun toggleQwertySymbolPage() {
        _state.update { cur ->
            cur.copy(qwertySubMode = QwertyLayoutSpec.toggleSymbolPage(cur.qwertySubMode))
        }
    }

    fun toggleQwertyRomajiEnglish() {
        val enabled = InputModeManager.sanitizeEnabledModes(currentSettings.enabledModes)
        val targetMode = QwertyLayoutSpec.toggleRomajiEnglishTarget(
            currentMode = _state.value.mode,
            enabledModes = enabled,
            abcOffRomajiBehavior = currentSettings.qwertyAbcOffRomajiBehavior
        ) ?: return
        val allowDisabledRomaji =
            targetMode == KeyboardInputMode.QWERTY_ROMAJI &&
                _state.value.mode == KeyboardInputMode.QWERTY_ENGLISH &&
                currentSettings.qwertyAbcOffRomajiBehavior == QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI
        switchToModeInternal(targetMode, allowDisabledTarget = allowDisabledRomaji)
    }

    fun onQwertyDigitChar(digit: Char) {
        if (_state.value.qwertySubMode == QwertySubMode.LETTERS) {
            onRomajiChar(digit)
        } else {
            commitDirectText(digit.toString())
        }
    }

    fun onQwertySymbolChar(symbol: String) {
        commitDirectText(symbol)
    }

    fun toggleShift() {
        _state.update { cur ->
            when {
                cur.isCapsLock -> cur.copy(isShift = false, isCapsLock = false)
                cur.isShift -> cur.copy(isShift = true, isCapsLock = true)
                else -> cur.copy(isShift = true, isCapsLock = false)
            }
        }
    }

    fun onBackspace() {
        val cur = _state.value
        if (cur.pendingRomaji.isNotEmpty()) {
            updateComposing(cur.composingReading, cur.pendingRomaji.dropLast(1))
        } else if (cur.composingReading.isNotEmpty()) {
            updateComposing(cur.composingReading.dropLast(1), "")
        } else {
            target?.deleteBeforeCursor()
        }
    }

    fun onDeleteGesture(
        stage: DeleteKeyFlickStage,
        onNormalHaptic: () -> Unit,
        onStrongHaptic: () -> Unit
    ) {
        val cur = _state.value
        val composing = cur.fullComposingDisplay
        val outcome = backspaceCoordinator.execute(
            stage = stage,
            hasComposingText = composing.isNotEmpty(),
            composingCharCount = composing.length,
            connection = target?.editorConnection,
            allowLeft = currentSettings.deleteKeyFlickLeft,
            allowUp = currentSettings.deleteKeyFlickUp,
            allowDown = currentSettings.deleteKeyFlickDown
        )

        if (outcome.clearComposingRequested) {
            clearComposing()
        } else if (outcome.stepBackspaceComposingRequested) {
            onBackspace()
        } else if (outcome.fallbackSingleDeleteRequested) {
            target?.deleteBeforeCursor()
        }

        when (outcome.hapticType) {
            DeleteHapticType.NONE -> Unit
            DeleteHapticType.NORMAL -> onNormalHaptic()
            DeleteHapticType.STRONG -> onStrongHaptic()
        }

        outcome.noticeMessage?.let { msg ->
            target?.showNotice(msg)
        }
    }

    fun onSpaceOrConvert() {
        backspaceCoordinator.clearUndoHistory()
        val cur = _state.value
        if (cur.fullComposingDisplay.isEmpty()) {
            target?.commitText(" ")
            return
        }
        val cands = cur.candidates
        if (cands.isEmpty()) {
            commitComposingRaw()
        } else {
            val nextIdx = (cur.selectedCandidateIndex + 1) % cands.size
            val preview = cands[nextIdx].commitText
            target?.setComposingText(preview)
            _state.update { it.copy(selectedCandidateIndex = nextIdx) }
        }
    }

    fun onQwertySpace() {
        backspaceCoordinator.clearUndoHistory()
        val cur = _state.value
        if (cur.fullComposingDisplay.isNotEmpty()) {
            val selected = cur.candidates.getOrNull(cur.selectedCandidateIndex)
            if (selected != null && cur.selectedCandidateIndex > 0) {
                onCandidateSelected(selected)
            } else {
                commitComposingRaw()
            }
        }
        target?.commitText(" ")
        _state.update { it.copy(lastCommittedText = " ") }
    }

    fun onQwertyConvert() {
        backspaceCoordinator.clearUndoHistory()
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            onSpaceOrConvert()
        }
    }

    fun onEnter() {
        backspaceCoordinator.clearUndoHistory()
        val cur = _state.value
        if (cur.fullComposingDisplay.isNotEmpty()) {
            val selected = cur.candidates.getOrNull(cur.selectedCandidateIndex)
            if (selected != null && cur.selectedCandidateIndex > 0) {
                onCandidateSelected(selected)
            } else {
                commitComposingRaw()
            }
        } else {
            target?.sendEnter()
        }
    }

    fun onCandidateSelected(candidate: Candidate) {
        convertJob?.cancel()
        backspaceCoordinator.clearUndoHistory()
        val reading = _state.value.composingReading
        val commit = candidate.commitText
        target?.commitText(commit)
        _state.update {
            it.copy(
                composingReading = "",
                pendingRomaji = "",
                candidates = emptyList(),
                selectedCandidateIndex = 0,
                lastCommittedText = commit
            )
        }
        if (currentSettings.enableLearning && reading.isNotEmpty() && commit.isNotEmpty()) {
            scope.launch {
                repository.recordLearnedSelection(reading, commit)
            }
        }
    }

    fun commitDirectText(text: String) {
        if (text.isEmpty()) return
        backspaceCoordinator.clearUndoHistory()
        commitComposingRaw()
        target?.commitText(text)
        _state.update { it.copy(lastCommittedText = text) }
    }

    fun commitSymbolFromPicker(text: String, category: SymbolCategory) {
        if (text.isEmpty()) return
        commitDirectText(text)
        val updatedRecent = RecentSymbolHistoryManager.recordUsage(
            current = _state.value.recentSymbols,
            text = text,
            category = category
        )
        persistRecentSymbolList(updatedRecent)
    }

    fun removeRecentSymbol(text: String) {
        val updatedRecent = RecentSymbolHistoryManager.removeItem(_state.value.recentSymbols, text)
        persistRecentSymbolList(updatedRecent)
    }

    fun clearRecentSymbols() {
        persistRecentSymbolList(RecentSymbolHistoryManager.clearAll())
    }

    private fun persistRecentSymbolList(updated: List<RecentSymbolEntry>) {
        _state.update { it.copy(recentSymbols = updated) }
        val persister = persistRecentSymbols ?: return
        pendingRecentWrites++
        scope.launch {
            try {
                persister(updated)
            } finally {
                pendingRecentWrites = (pendingRecentWrites - 1).coerceAtLeast(0)
            }
        }
    }

    fun commitClipboardItem(item: ClipboardHistoryItem) {
        backspaceCoordinator.clearUndoHistory()
        scope.launch {
            val full = repository.readClipboardText(item)
            commitDirectText(full)
        }
    }

    fun moveCursor(delta: Int) {
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        target?.moveCursor(delta)
    }

    fun clearComposing() {
        convertJob?.cancel()
        _state.update {
            it.copy(
                composingReading = "",
                pendingRomaji = "",
                candidates = emptyList(),
                selectedCandidateIndex = 0
            )
        }
        target?.setComposingText("")
    }

    private fun commitComposingRaw() {
        convertJob?.cancel()
        val cur = _state.value
        val text = if (cur.pendingRomaji == "n") cur.composingReading + "ん" else cur.fullComposingDisplay
        if (text.isNotEmpty()) {
            target?.commitText(text)
            _state.update {
                it.copy(
                    composingReading = "",
                    pendingRomaji = "",
                    candidates = emptyList(),
                    selectedCandidateIndex = 0,
                    lastCommittedText = text
                )
            }
        }
    }

    private fun updateComposing(reading: String, pending: String) {
        val display = reading + pending
        target?.setComposingText(display)
        _state.update {
            it.copy(
                composingReading = reading,
                pendingRomaji = pending,
                selectedCandidateIndex = 0,
                isSystemDictReady = dictStore.isSystemReady
            )
        }
        convertJob?.cancel()
        if (reading.isEmpty()) {
            _state.update { it.copy(candidates = emptyList()) }
            return
        }
        val isEng = _state.value.mode == KeyboardInputMode.QWERTY_ENGLISH
        convertJob = scope.launch {
            val results = engine.convert(
                input = reading,
                settings = currentSettings,
                isEnglishMode = isEng
            )
            _state.update { it.copy(candidates = results) }
        }
    }

    companion object {
        val DEFAULT_EMOJIS = listOf(
            "😀", "😊", "😂", "🥹", "😍", "🤔", "🙏", "👍", "👏", "🎉",
            "✨", "💜", "🔥", "⭐", "🌸", "🍀", "☕", "🍣", "🚀", "💡",
            "📝", "🔒", "✅", "⚡", "🎵", "📷", "💻", "📱", "🇯🇵", "🌈"
        )
        val DEFAULT_KAOMOJI = listOf(
            "(´∀｀)", "(｡･ω･｡)", "(≧▽≦)", "(*^▽^*)", "(；´Д｀)", "(´；ω；｀)",
            "m(_ _)m", "＼(^o^)／", "(・∀・)", "(￣ー￣)ｂ", "ヽ(=´▽`=)ﾉ", "(>_<)",
            "ヾ(｡･ω･｡)", "(*´ω｀*)", "(｀・ω・´)ゞ", "٩(ˊᗜˋ*)و"
        )
        val DEFAULT_SYMBOLS = listOf(
            "「", "」", "『", "』", "【", "】", "（", "）", "・", "〜",
            "…", "※", "〒", "★", "☆", "♪", "→", "←", "↑", "↓",
            "⇒", "⇔", "±", "×", "÷", "≠", "≤", "≥", "∞", "∑",
            "√", "π", "α", "β", "°", "℃", "¥", "$", "#", "@"
        )
        val MARKDOWN_SNIPPETS = listOf(
            "**太字**" to "**text**",
            "*斜体*" to "*text*",
            "`コード`" to "`code`",
            "```ブロック```" to "```\n\n```",
            "# 見出し" to "# ",
            "## H2" to "## ",
            "- [ ] タスク" to "- [ ] ",
            "[リンク](url)" to "[title](https://)",
            "> 引用" to "> ",
            "| 表 |" to "| A | B |\n| --- | --- |\n| 1 | 2 |"
        )
    }
}
