package com.kazumaproject.markdownhelperkeyboard.keyboard

import com.kazumaproject.core.domain.extensions.cycleKanaModifier
import com.kazumaproject.core.domain.extensions.hiraganaToHalfWidthKatakana
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.CandidateOrderScope
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_HALF_WIDTH_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.engine.JapaneseConversionEngine
import com.kazumaproject.markdownhelperkeyboard.converter.engine.RomajiConverter
import com.kazumaproject.markdownhelperkeyboard.converter.engine.SumireDictionaryStore
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.CommitUndoCoordinator
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ConversionSegmentAdjuster
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LiveConversionPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.SpaceCharacterPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime.KanaReadingDateTimeConverter
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.BackspaceGestureCoordinator
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.DeleteHapticType
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.EditorTextConnection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.FullDeleteController
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadCoordinator
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadFlickDirection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadKeySpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.InputPrivacyPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.InputPrivacyState
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.EnglishAssistPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyAbcOffRomajiBehavior
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyLayoutSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertySubMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.SnippetDraftState
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolHistoryManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolGenre
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.tenkey.TenKeyToggleEngine
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.tenkey.ToggleCommitAction
import com.kazumaproject.markdownhelperkeyboard.data.SumireRepository
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeyboardEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.UserTemplateEntity
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KanaKatakanaSwitchMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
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
    EDIT("編集"),
    TEMPLATES("定型文"),
    CLIPBOARD("クリップボード"),
    MARKDOWN("Markdown")
}

enum class ComposingKatakanaOverride {
    NONE,
    FULL_WIDTH,
    HALF_WIDTH
}

interface ImeTarget {
    fun setComposingText(text: String)
    fun commitText(text: String)
    fun deleteBeforeCursor()
    fun moveCursor(delta: Int)
    fun sendEnter()
    val editorConnection: EditorTextConnection? get() = null
    fun showNotice(message: String) {}
    fun requestVoiceInput(): Boolean = false
    fun openAppSettings() {}
}

data class KeyboardUiState(
    val mode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    val enabledModes: Set<KeyboardInputMode> = InputModeManager.DEFAULT_ENABLED_MODES,
    val composingReading: String = "",
    val pendingRomaji: String = "",
    val rawRomajiInput: String = "",
    val isTogglePending: Boolean = false,
    val conversionSegmentLength: Int? = null,
    val katakanaOverride: ComposingKatakanaOverride = ComposingKatakanaOverride.NONE,
    val candidates: List<Candidate> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val isConverting: Boolean = false,
    val isCandidateExpanded: Boolean = false,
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
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val qwertySubMode: QwertySubMode = QwertySubMode.LETTERS,
    val clipboardItems: List<ClipboardHistoryItem> = emptyList(),
    val userTemplates: List<UserTemplateEntity> = emptyList(),
    val snippetDraft: SnippetDraftState = SnippetDraftState(),
    val activeCustomKeyboard: CustomKeyboardEntity? = null,
    val customKeys: List<CustomKeySpec> = emptyList(),
    val lastCommittedText: String = "",
    val canUndoDelete: Boolean = false,
    val canUndoCommit: Boolean = false,
    val undoCommitPreview: String = "",
    val nextWordSuggestions: List<String> = emptyList(),
    val isEditSelectionMode: Boolean = false,
    val isIncognitoInput: Boolean = false,
    val isPasswordField: Boolean = false,
    val isSystemDictReady: Boolean = false
) {
    val fullComposingDisplay: String get() = composingReading + pendingRomaji

    val activeConversionReading: String
        get() = ConversionSegmentAdjuster.splitReading(composingReading, conversionSegmentLength).first

    val remainingConversionReading: String
        get() = ConversionSegmentAdjuster.splitReading(composingReading, conversionSegmentLength).second

    val isSegmentAdjusted: Boolean
        get() = conversionSegmentLength != null && conversionSegmentLength in 1 until composingReading.length
}

class KeyboardController(
    private val scope: CoroutineScope,
    private val engine: JapaneseConversionEngine,
    private val dictStore: SumireDictionaryStore,
    private val repository: SumireRepository,
    private val persistRecentSymbols: (suspend (List<RecentSymbolEntry>) -> Unit)? = null,
    private val persistNumberPadFullWidth: (suspend (Boolean) -> Unit)? = null,
    private val persistOneHandedMode: (suspend (OneHandedMode) -> Unit)? = null
) {
    private val _state = MutableStateFlow(KeyboardUiState())
    val state: StateFlow<KeyboardUiState> = _state.asStateFlow()

    private val fullDeleteController = FullDeleteController()
    private val backspaceCoordinator = BackspaceGestureCoordinator(fullDeleteController)
    private val numberPadCoordinator = NumberPadCoordinator()
    private val toggleEngine = TenKeyToggleEngine()
    private val commitUndoCoordinator = CommitUndoCoordinator()

    private var currentSettings = SumireSettings()
    private var currentPrivacyState = InputPrivacyState()
    private var currentEditorInputClass: Int = InputPrivacyPolicy.TYPE_CLASS_TEXT
    private var convertJob: Job? = null
    private var nextWordJob: Job? = null
    private var target: ImeTarget? = null
    private var pendingRecentWrites: Int = 0
    private var pendingFullWidthWrites: Int = 0
    private var cachedEmojiSource: List<String>? = null
    private var cachedEmoticonSource: List<String>? = null
    private var cachedSymbolSource: List<String>? = null
    private var cachedEmojiGenres: List<SymbolGenre> = SymbolCatalog.EMOJI_GENRES
    private var cachedKaomojiGenres: List<SymbolGenre> = SymbolCatalog.KAOMOJI_GENRES
    private var cachedSymbolGenres: List<SymbolGenre> = SymbolCatalog.SYMBOL_GENRES
    private var pendingOneHandedWrites: Int = 0
    private var previousWordForBigram: String = ""
    private var lastEnglishSpaceTapMs: Long = 0L
    private var manualShiftOverrideThisWord: Boolean = false

    private val draftTarget: ImeTarget = object : ImeTarget {
        override fun setComposingText(text: String) {
            // Draft composing text is rendered directly via KeyboardUiState.fullComposingDisplay.
        }

        override fun commitText(text: String) {
            if (text.isEmpty()) return
            _state.update { cur ->
                if (!cur.snippetDraft.isActive) cur
                else cur.copy(snippetDraft = cur.snippetDraft.copy(text = cur.snippetDraft.text + text))
            }
        }

        override fun deleteBeforeCursor() {
            _state.update { cur ->
                if (!cur.snippetDraft.isActive || cur.snippetDraft.text.isEmpty()) cur
                else cur.copy(snippetDraft = cur.snippetDraft.copy(text = cur.snippetDraft.text.dropLast(1)))
            }
        }

        override fun moveCursor(delta: Int) = Unit

        override fun sendEnter() {
            commitText("\n")
        }

        override val editorConnection: EditorTextConnection = object : EditorTextConnection {
            override fun beginBatchEdit() {}
            override fun endBatchEdit() {}

            override fun getTextBeforeCursor(maxChars: Int): String =
                _state.value.snippetDraft.text.takeLast(maxChars.coerceAtLeast(0))

            override fun getTextAfterCursor(maxChars: Int): String = ""

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                val safeLen = beforeLength.coerceAtLeast(0)
                _state.update { cur ->
                    if (!cur.snippetDraft.isActive || safeLen == 0) cur
                    else cur.copy(
                        snippetDraft = cur.snippetDraft.copy(
                            text = cur.snippetDraft.text.dropLast(safeLen.coerceAtMost(cur.snippetDraft.text.length))
                        )
                    )
                }
                return true
            }

            override fun commitText(text: String, newCursorPosition: Int) {
                draftTarget.commitText(text)
            }

            override fun getDocumentLength(): Int = _state.value.snippetDraft.text.length

            override fun getCursorPosition(): Int = _state.value.snippetDraft.text.length
        }

        override fun showNotice(message: String) {
            target?.showNotice(message)
        }
    }

    private fun currentTarget(): ImeTarget? =
        if (_state.value.snippetDraft.isActive) draftTarget else target

    init {
        scope.launch {
            repository.clipboardHistoryFlow.collect { items ->
                _state.update { it.copy(clipboardItems = items) }
            }
        }
        scope.launch {
            repository.userTemplatesFlow.collect { templates ->
                _state.update { it.copy(userTemplates = templates) }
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
                oneHandedMode = if (pendingOneHandedWrites == 0) settings.oneHandedMode else cur.oneHandedMode,
                isSystemDictReady = dictStore.isSystemReady
            )
        }
        refreshDrawers()
    }

    fun refreshDrawers(force: Boolean = false) {
        val emojiSource = dictStore.emojiGallery
        val emoticonSource = dictStore.emoticonGallery
        val symbolSource = dictStore.symbolGallery
        val dictReady = dictStore.isSystemReady

        val emojiChanged = force || emojiSource !== cachedEmojiSource
        val emoticonChanged = force || emoticonSource !== cachedEmoticonSource
        val symbolChanged = force || symbolSource !== cachedSymbolSource
        val readyChanged = _state.value.isSystemDictReady != dictReady

        if (!emojiChanged && !emoticonChanged && !symbolChanged && !readyChanged) {
            return
        }

        if (emojiChanged) {
            cachedEmojiSource = emojiSource
            cachedEmojiGenres = SymbolCatalog.buildGenres(SymbolCategory.EMOJI, emojiSource)
        }
        if (emoticonChanged) {
            cachedEmoticonSource = emoticonSource
            cachedKaomojiGenres = SymbolCatalog.buildGenres(SymbolCategory.KAOMOJI, emoticonSource)
        }
        if (symbolChanged) {
            cachedSymbolSource = symbolSource
            cachedSymbolGenres = SymbolCatalog.buildGenres(SymbolCategory.SYMBOL, symbolSource)
        }

        _state.update {
            it.copy(
                emojiList = if (emojiChanged) emojiSource.ifEmpty { DEFAULT_EMOJIS } else it.emojiList,
                emoticonList = if (emoticonChanged) emoticonSource.ifEmpty { DEFAULT_KAOMOJI } else it.emoticonList,
                symbolList = if (symbolChanged) symbolSource.ifEmpty { DEFAULT_SYMBOLS } else it.symbolList,
                emojiGenres = cachedEmojiGenres,
                kaomojiGenres = cachedKaomojiGenres,
                symbolGenres = cachedSymbolGenres,
                isSystemDictReady = dictReady
            )
        }
    }

    fun resetToDefaultInputState() {
        val enabled = InputModeManager.sanitizeEnabledModes(currentSettings.enabledModes)
        val defaultMode = InputModeManager.resolveValidMode(currentSettings.defaultMode, enabled)
        numberPadCoordinator.syncBaseMode(defaultMode)
        numberPadCoordinator.setNumberPadActive(false, hasComposingText = false) {}
        _state.update { cur ->
            if (cur.mode == defaultMode &&
                !cur.isSymbolDrawerOpen &&
                !cur.isCandidateExpanded &&
                !cur.isEditSelectionMode &&
                !cur.isNumberPadActive &&
                cur.qwertySubMode == QwertySubMode.LETTERS &&
                cur.composingReading.isEmpty() &&
                cur.pendingRomaji.isEmpty()
            ) {
                cur
            } else {
                cur.copy(
                    mode = defaultMode,
                    isNumberPadActive = false,
                    isSymbolDrawerOpen = false,
                    isCandidateExpanded = false,
                    isEditSelectionMode = false,
                    qwertySubMode = QwertySubMode.LETTERS
                )
            }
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
                isCandidateExpanded = false,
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
                isSymbolDrawerOpen = if (next.isNumberPadActive) false else it.isSymbolDrawerOpen,
                isCandidateExpanded = if (next.isNumberPadActive) false else it.isCandidateExpanded
            )
        }
    }

    fun toggleNumberPad() {
        setNumberPadActive(!_state.value.isNumberPadActive)
    }

    fun onStartInput(
        inputType: Int,
        restarting: Boolean,
        imeOptions: Int = 0
    ) {
        val privacy = InputPrivacyPolicy.evaluate(inputType = inputType, imeOptions = imeOptions)
        currentPrivacyState = privacy
        if (InputPrivacyPolicy.shouldClearUndoOnStartInput(restarting, privacy)) {
            clearUndo()
        }
        if (privacy.isPrivateInput) {
            previousWordForBigram = ""
            clearNextWordSuggestions()
        }
        _state.update {
            it.copy(
                isIncognitoInput = privacy.isPrivateInput,
                isPasswordField = privacy.isPasswordField
            )
        }
    }

    fun applyEditorInputType(
        inputType: Int,
        restarting: Boolean = false,
        imeOptions: Int = 0
    ) {
        val privacy = InputPrivacyPolicy.evaluate(inputType = inputType, imeOptions = imeOptions)
        currentPrivacyState = privacy
        val inputClass = inputType and InputPrivacyPolicy.TYPE_MASK_CLASS
        currentEditorInputClass = if (inputClass == 0) InputPrivacyPolicy.TYPE_CLASS_TEXT else inputClass
        if (InputPrivacyPolicy.shouldClearUndoOnStartInput(restarting, privacy)) {
            clearUndo()
        }
        if (privacy.isPrivateInput) {
            previousWordForBigram = ""
            clearNextWordSuggestions()
        }
        val next = numberPadCoordinator.applyEditorInputType(
            inputType = inputType,
            restarting = restarting,
            hasComposingText = _state.value.fullComposingDisplay.isNotEmpty(),
            commitComposing = ::commitComposingRaw
        )
        _state.update {
            it.copy(
                isNumberPadActive = next.isNumberPadActive,
                isSymbolDrawerOpen = if (next.isNumberPadActive) false else it.isSymbolDrawerOpen,
                isCandidateExpanded = if (next.isNumberPadActive) false else it.isCandidateExpanded,
                isIncognitoInput = privacy.isPrivateInput,
                isPasswordField = privacy.isPasswordField
            )
        }
    }

    fun onNumberPadKey(spec: NumberPadKeySpec, dir: NumberPadFlickDirection) {
        val out = numberPadCoordinator.resolveKeyOutput(spec, dir)
        if (shouldComposeDirectDigit(out)) {
            appendDirectDigit(out)
        } else {
            commitDirectText(out)
        }
    }

    private fun shouldComposeDirectDigit(text: String): Boolean {
        if (!currentSettings.showKanaDateTimeCandidates) return false
        if (currentPrivacyState.isPasswordField) return false
        if (currentEditorInputClass != InputPrivacyPolicy.TYPE_CLASS_TEXT) return false
        if (_state.value.mode == KeyboardInputMode.QWERTY_ENGLISH) return false
        if (text.isEmpty() || !text.all(KanaReadingDateTimeConverter::isHalfOrFullDigit)) return false
        val curReading = _state.value.composingReading
        return curReading.isEmpty() || curReading.all(KanaReadingDateTimeConverter::isHalfOrFullDigit)
    }

    private fun appendDirectDigit(digits: String) {
        toggleEngine.reset()
        clearUndo()
        val newReading = _state.value.composingReading + digits
        updateComposing(newReading, "", rawRomaji = "", togglePending = false)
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

    fun setOneHandedMode(nextMode: OneHandedMode) {
        _state.update { it.copy(oneHandedMode = nextMode) }
        val persister = persistOneHandedMode ?: return
        pendingOneHandedWrites++
        scope.launch {
            try {
                persister(nextMode)
            } finally {
                pendingOneHandedWrites = (pendingOneHandedWrites - 1).coerceAtLeast(0)
            }
        }
    }

    fun cycleOneHandedMode() {
        setOneHandedMode(_state.value.oneHandedMode.nextCycled())
    }

    fun flipOneHandedMode() {
        setOneHandedMode(_state.value.oneHandedMode.flipped())
    }

    fun toggleDrawer(tab: DrawerTab? = null) {
        _state.update { cur ->
            val nextOpen = when {
                tab == null -> !cur.isSymbolDrawerOpen
                cur.isSymbolDrawerOpen && cur.activeDrawerTab == tab -> false
                else -> true
            }
            cur.copy(
                isSymbolDrawerOpen = nextOpen,
                activeDrawerTab = if (nextOpen && tab != null) tab else cur.activeDrawerTab,
                isCandidateExpanded = if (nextOpen) false else cur.isCandidateExpanded
            )
        }
        if (_state.value.isSymbolDrawerOpen) {
            refreshDrawers()
        }
    }

    fun setCandidateExpanded(expanded: Boolean) {
        _state.update { cur ->
            val canExpand = cur.candidates.isNotEmpty() || cur.fullComposingDisplay.isNotEmpty()
            cur.copy(isCandidateExpanded = expanded && canExpand && !cur.isSymbolDrawerOpen)
        }
    }

    fun toggleCandidateExpanded() {
        setCandidateExpanded(!_state.value.isCandidateExpanded)
    }

    private fun spaceCharacter(): String = SpaceCharacterPolicy.resolveSpaceText(
        mode = _state.value.mode,
        isNumberPadActive = _state.value.isNumberPadActive,
        numberPadFullWidthDigits = _state.value.numberPadFullWidthDigits,
        kanaFullWidthSpace = currentSettings.kanaFullWidthSpace
    )

    private fun clearUndo() {
        backspaceCoordinator.clearUndoHistory()
        commitUndoCoordinator.clear()
        if (_state.value.canUndoDelete || _state.value.canUndoCommit) {
            _state.update {
                it.copy(
                    canUndoDelete = false,
                    canUndoCommit = false,
                    undoCommitPreview = ""
                )
            }
        }
    }

    private fun clearCommitUndoOnly() {
        commitUndoCoordinator.clear()
        if (_state.value.canUndoCommit) {
            _state.update { it.copy(canUndoCommit = false, undoCommitPreview = "") }
        }
    }

    private fun clearNextWordSuggestions() {
        nextWordJob?.cancel()
        if (_state.value.nextWordSuggestions.isNotEmpty()) {
            _state.update { it.copy(nextWordSuggestions = emptyList()) }
        }
    }

    fun dismissNextWordSuggestions() {
        clearNextWordSuggestions()
    }

    fun onNextWordSelected(word: String) {
        if (word.isEmpty()) return
        clearUndo()
        val prev = previousWordForBigram
        if (currentSettings.enableLearning && currentPrivacyState.allowLearning && prev.isNotEmpty()) {
            scope.launch {
                repository.recordBigram(prev, word)
            }
        }
        if (currentPrivacyState.allowNextWordPrediction) {
            previousWordForBigram = word
        } else {
            previousWordForBigram = ""
        }
        currentTarget()?.commitText(word)
        _state.update { it.copy(lastCommittedText = word) }
        refreshNextWordSuggestions(word)
    }

    private fun refreshNextWordSuggestions(previousWord: String) {
        nextWordJob?.cancel()
        if (!currentSettings.nextWordPredictionEnabled ||
            !currentPrivacyState.allowNextWordPrediction ||
            previousWord.isBlank()
        ) {
            _state.update { it.copy(nextWordSuggestions = emptyList()) }
            return
        }
        nextWordJob = scope.launch {
            val suggestions = engine.predictNextWords(previousWord, currentSettings)
            if (_state.value.fullComposingDisplay.isEmpty() && currentPrivacyState.allowNextWordPrediction) {
                _state.update { it.copy(nextWordSuggestions = suggestions) }
            }
        }
    }

    fun undoLastCommit(): Boolean {
        val activeTarget = currentTarget() ?: return false
        val conn = activeTarget.editorConnection
        val beforeText = conn?.getTextBeforeCursor(256)
        val entry = commitUndoCoordinator.consumeIfRestorable(beforeText)
        if (entry == null) {
            _state.update { it.copy(canUndoCommit = false, undoCommitPreview = "") }
            return false
        }
        clearNextWordSuggestions()
        if (conn != null) {
            conn.beginBatchEdit()
            try {
                val ok = conn.deleteSurroundingText(entry.committedText.length, 0)
                if (!ok) {
                    repeat(entry.committedText.length) { activeTarget.deleteBeforeCursor() }
                }
            } finally {
                conn.endBatchEdit()
            }
        } else {
            repeat(entry.committedText.length) { activeTarget.deleteBeforeCursor() }
        }
        _state.update { it.copy(canUndoCommit = false, undoCommitPreview = "") }
        updateComposing(
            reading = entry.reading,
            pending = "",
            rawRomaji = entry.rawRomaji,
            togglePending = false
        )
        return true
    }

    fun onTenKeyCharacter(ch: String) {
        if (ch.isEmpty()) return
        toggleEngine.reset()
        clearUndo()
        val newReading = _state.value.composingReading + ch
        updateComposing(newReading, "", rawRomaji = "", togglePending = false)
    }

    fun onTenKeyInput(
        keyId: String,
        toggleSequence: List<String>,
        flickChar: String,
        isFlick: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (isFlick || currentSettings.tenKeyInputStyle != TenKeyInputStyle.TOGGLE_AND_FLICK) {
            onTenKeyCharacter(flickChar)
            return
        }
        clearUndo()
        val res = toggleEngine.onTap(keyId, toggleSequence, nowMs)
        if (res == null) {
            onTenKeyCharacter(flickChar)
            return
        }
        val curReading = _state.value.composingReading
        val updatedReading = when (res.action) {
            ToggleCommitAction.APPEND -> curReading + res.output
            ToggleCommitAction.REPLACE_LAST ->
                if (curReading.isNotEmpty()) curReading.dropLast(1) + res.output else res.output
        }
        updateComposing(
            reading = updatedReading,
            pending = "",
            rawRomaji = "",
            togglePending = toggleEngine.isActive()
        )
    }

    fun onDakutenCycle() {
        val cur = _state.value.composingReading
        if (cur.isEmpty()) {
            if (_state.value.canUndoCommit) {
                undoLastCommit()
            }
            return
        }
        toggleEngine.reset()
        clearUndo()
        val last = cur.last()
        val cycled = last.cycleKanaModifier()
        if (cycled != last) {
            updateComposing(cur.dropLast(1) + cycled, "", rawRomaji = "", togglePending = false)
        } else {
            _state.update { it.copy(isTogglePending = false) }
        }
    }

    fun onRomajiChar(ch: Char) {
        toggleEngine.reset()
        clearUndo()
        if (_state.value.mode == KeyboardInputMode.QWERTY_ENGLISH) {
            val cur = _state.value
            val beforeCursor = currentTarget()?.editorConnection?.getTextBeforeCursor(32).orEmpty()
            val shouldAutoCap = !cur.isShift &&
                !cur.isCapsLock &&
                !manualShiftOverrideThisWord &&
                EnglishAssistPolicy.shouldAutoCapitalize(
                    textBeforeCursor = beforeCursor,
                    currentComposing = cur.composingReading,
                    isEnglishMode = true,
                    autoCapEnabled = currentSettings.englishAutoCapitalize
                )
            val useUpper = cur.isShift || cur.isCapsLock || shouldAutoCap
            val out = if (useUpper) ch.uppercaseChar() else ch
            val newReading = cur.composingReading + out
            manualShiftOverrideThisWord = false
            if (cur.isShift && !cur.isCapsLock) {
                _state.update { it.copy(isShift = false) }
            }
            updateComposing(newReading, "", rawRomaji = "", togglePending = false)
            return
        }

        val step = RomajiConverter.processChar(_state.value.pendingRomaji, ch)
        val newReading = _state.value.composingReading + step.committedKana
        val newRawRomaji = _state.value.rawRomajiInput + ch
        updateComposing(newReading, step.pendingRomaji, rawRomaji = newRawRomaji, togglePending = false)
    }

    fun onQwertyFlickOutput(output: String) {
        if (output.isEmpty()) return
        toggleEngine.reset()
        clearUndo()
        val cur = _state.value
        if (output.length == 1 && output[0] in 'A'..'Z' && cur.mode == KeyboardInputMode.QWERTY_ENGLISH) {
            manualShiftOverrideThisWord = false
            updateComposing(cur.composingReading + output, "", rawRomaji = "", togglePending = false)
        } else {
            commitDirectText(output)
        }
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
        val out = digit.toString()
        if (_state.value.qwertySubMode == QwertySubMode.LETTERS) {
            onRomajiChar(digit)
        } else if (shouldComposeDirectDigit(out)) {
            appendDirectDigit(out)
        } else {
            commitDirectText(out)
        }
    }

    fun onQwertySymbolChar(symbol: String) {
        commitDirectText(symbol)
    }

    fun toggleShift() {
        _state.update { cur ->
            when {
                cur.isCapsLock -> {
                    manualShiftOverrideThisWord = true
                    cur.copy(isShift = false, isCapsLock = false)
                }
                cur.isShift -> {
                    manualShiftOverrideThisWord = false
                    cur.copy(isShift = true, isCapsLock = true)
                }
                else -> {
                    manualShiftOverrideThisWord = false
                    cur.copy(isShift = true, isCapsLock = false)
                }
            }
        }
    }

    fun onBackspace() {
        toggleEngine.reset()
        clearCommitUndoOnly()
        val cur = _state.value
        val nextRaw = if (cur.rawRomajiInput.isNotEmpty()) cur.rawRomajiInput.dropLast(1) else ""
        if (cur.pendingRomaji.isNotEmpty()) {
            updateComposing(cur.composingReading, cur.pendingRomaji.dropLast(1), rawRomaji = nextRaw, togglePending = false)
        } else if (cur.composingReading.isNotEmpty()) {
            updateComposing(cur.composingReading.dropLast(1), "", rawRomaji = nextRaw, togglePending = false)
        } else {
            currentTarget()?.deleteBeforeCursor()
        }
    }

    fun onDeleteGesture(
        stage: DeleteKeyFlickStage,
        onNormalHaptic: () -> Unit,
        onStrongHaptic: () -> Unit
    ) {
        clearCommitUndoOnly()
        clearNextWordSuggestions()
        val cur = _state.value
        val activeTarget = currentTarget()
        val composing = cur.fullComposingDisplay
        val outcome = backspaceCoordinator.execute(
            stage = stage,
            hasComposingText = composing.isNotEmpty(),
            composingCharCount = composing.length,
            connection = activeTarget?.editorConnection,
            allowLeft = currentSettings.deleteKeyFlickLeft,
            allowUp = currentSettings.deleteKeyFlickUp,
            allowDown = currentSettings.deleteKeyFlickDown,
            recordUndo = currentPrivacyState.allowDeleteUndoBuffer
        )

        if (outcome.clearComposingRequested) {
            clearComposing()
        } else if (outcome.stepBackspaceComposingRequested) {
            onBackspace()
        } else if (outcome.fallbackSingleDeleteRequested) {
            activeTarget?.deleteBeforeCursor()
        }

        when (outcome.hapticType) {
            DeleteHapticType.NONE -> Unit
            DeleteHapticType.NORMAL -> onNormalHaptic()
            DeleteHapticType.STRONG -> onStrongHaptic()
        }

        outcome.noticeMessage?.let { msg ->
            activeTarget?.showNotice(msg)
        }
        _state.update { it.copy(canUndoDelete = fullDeleteController.hasUndoEntry()) }
    }

    fun undoLastDelete(
        onNormalHaptic: () -> Unit = {},
        onStrongHaptic: () -> Unit = {}
    ) {
        onDeleteGesture(
            stage = DeleteKeyFlickStage.SHORT_DOWN,
            onNormalHaptic = onNormalHaptic,
            onStrongHaptic = onStrongHaptic
        )
    }

    fun onSpaceOrConvert() {
        clearUndo()
        val cur = _state.value
        if (cur.fullComposingDisplay.isEmpty()) {
            val space = spaceCharacter()
            currentTarget()?.commitText(space)
            _state.update { it.copy(lastCommittedText = space) }
            return
        }
        val cands = cur.candidates
        if (cands.isEmpty()) {
            if (cur.isSegmentAdjusted) {
                commitActiveSegmentRaw(cur, appendSpace = false)
            } else {
                commitComposingRaw()
            }
        } else {
            val nextIdx = if (!cur.isConverting) 0 else (cur.selectedCandidateIndex + 1) % cands.size
            val selected = cands[nextIdx]
            val remaining = if (selected.type == CANDIDATE_TYPE_PARTIAL &&
                cur.conversionSegmentLength == null &&
                selected.effectiveLength in 1 until cur.activeConversionReading.length
            ) {
                cur.activeConversionReading.substring(selected.effectiveLength) + cur.remainingConversionReading
            } else {
                cur.remainingConversionReading
            }
            val preview = selected.commitText + remaining + cur.pendingRomaji
            currentTarget()?.setComposingText(preview)
            _state.update {
                it.copy(
                    selectedCandidateIndex = nextIdx,
                    isConverting = true,
                    katakanaOverride = ComposingKatakanaOverride.NONE
                )
            }
        }
    }

    fun onConvertComposingToKatakana() {
        clearUndo()
        toggleEngine.reset()
        val cur = _state.value
        if (cur.mode == KeyboardInputMode.QWERTY_ENGLISH || cur.composingReading.isEmpty()) return

        val nextOverride = resolveNextKatakanaOverride(
            current = cur.katakanaOverride,
            switchMode = currentSettings.kanaKatakanaSwitchMode
        )
        val active = cur.activeConversionReading
        val remaining = cur.remainingConversionReading
        val converted = when (nextOverride) {
            ComposingKatakanaOverride.FULL_WIDTH -> active.hiraganaToKatakana()
            ComposingKatakanaOverride.HALF_WIDTH -> active.hiraganaToHalfWidthKatakana()
            ComposingKatakanaOverride.NONE -> active
        }
        val expectedType = when (nextOverride) {
            ComposingKatakanaOverride.FULL_WIDTH -> CANDIDATE_TYPE_KATAKANA
            ComposingKatakanaOverride.HALF_WIDTH -> CANDIDATE_TYPE_HALF_WIDTH_KATAKANA
            ComposingKatakanaOverride.NONE -> CANDIDATE_TYPE_KANA_LITERAL
        }

        val existingIdx = cur.candidates.indexOfFirst {
            it.commitText == converted && it.type == expectedType
        }.takeIf { it >= 0 } ?: cur.candidates.indexOfFirst {
            it.commitText == converted
        }

        val updatedCandidates: List<Candidate>
        val selectedIdx: Int
        if (existingIdx >= 0) {
            updatedCandidates = cur.candidates
            selectedIdx = existingIdx
        } else {
            val injected = Candidate(
                string = converted,
                type = expectedType,
                length = active.length.coerceAtMost(255).toUByte(),
                score = 200,
                yomi = active,
                fullLength = active.length
            )
            updatedCandidates = listOf(injected) + cur.candidates
            selectedIdx = 0
        }

        currentTarget()?.setComposingText(converted + remaining + cur.pendingRomaji)
        _state.update {
            it.copy(
                katakanaOverride = nextOverride,
                candidates = updatedCandidates,
                selectedCandidateIndex = selectedIdx,
                isConverting = true
            )
        }
    }

    fun onQwertySpace() {
        clearUndo()
        val cur = _state.value
        if (cur.fullComposingDisplay.isNotEmpty()) {
            commitActiveSegmentOrSelection(cur, appendSpace = true)
            lastEnglishSpaceTapMs = System.currentTimeMillis()
            return
        }
        val nowMs = System.currentTimeMillis()
        val conn = currentTarget()?.editorConnection
        val before = conn?.getTextBeforeCursor(8).orEmpty()
        if (conn != null && EnglishAssistPolicy.shouldConvertDoubleSpaceToPeriod(
                textBeforeCursor = before,
                isEnglishMode = cur.mode == KeyboardInputMode.QWERTY_ENGLISH,
                isComposingEmpty = true,
                doubleSpaceEnabled = currentSettings.englishDoubleSpacePeriod,
                nowMs = nowMs,
                lastSpaceTapMs = lastEnglishSpaceTapMs
            )
        ) {
            conn.beginBatchEdit()
            try {
                if (conn.deleteSurroundingText(1, 0)) {
                    conn.commitText(". ", 1)
                    _state.update { it.copy(lastCommittedText = ". ") }
                    lastEnglishSpaceTapMs = 0L
                    return
                }
            } finally {
                conn.endBatchEdit()
            }
        }
        lastEnglishSpaceTapMs = nowMs
        val space = spaceCharacter()
        currentTarget()?.commitText(space)
        _state.update { it.copy(lastCommittedText = space) }
    }

    fun onQwertyConvert() {
        clearUndo()
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            onSpaceOrConvert()
        }
    }

    fun onEnter() {
        clearUndo()
        val cur = _state.value
        if (cur.fullComposingDisplay.isNotEmpty()) {
            commitActiveSegmentOrSelection(cur, appendSpace = false)
        } else {
            previousWordForBigram = ""
            currentTarget()?.sendEnter()
        }
    }

    fun onCandidateSelected(candidate: Candidate) {
        commitCandidateInternal(candidate, appendSpace = false)
    }

    fun deleteLearnedCandidate(candidate: Candidate) {
        val cur = _state.value
        val activeReading = cur.activeConversionReading
        val learnedReading = candidate.yomi?.takeIf { it.isNotBlank() } ?: activeReading
        if (learnedReading.isBlank()) return
        scope.launch {
            val deleted = repository.deleteLearnedSelection(learnedReading, candidate.commitText)
            if (deleted) {
                target?.showNotice("「${candidate.string}」の学習を削除しました")
            }
            if (activeReading.isNotEmpty()) {
                val refreshed = engine.convert(
                    input = activeReading,
                    settings = currentSettings,
                    isEnglishMode = cur.mode == KeyboardInputMode.QWERTY_ENGLISH,
                    previousWord = previousWordForBigram
                )
                _state.update { latest ->
                    if (latest.activeConversionReading == activeReading) {
                        latest.copy(
                            candidates = refreshed,
                            selectedCandidateIndex = 0,
                            isConverting = false
                        )
                    } else {
                        latest
                    }
                }
            }
        }
    }

    fun pinCandidateToTop(candidate: Candidate) {
        val cur = _state.value
        val activeReading = cur.activeConversionReading
        if (activeReading.isBlank()) return
        val currentList = cur.candidates
            .filter { it.type != CANDIDATE_TYPE_PARTIAL }
            .map { it.string }
            .distinct()
        val reordered = listOf(candidate.string) + currentList.filter { it != candidate.string }
        scope.launch {
            repository.saveCandidateOrder(activeReading, CandidateOrderScope.EXACT_INPUT, reordered)
            target?.showNotice("「${candidate.string}」を候補の先頭に固定しました")
            val refreshed = engine.convert(
                input = activeReading,
                settings = currentSettings,
                isEnglishMode = cur.mode == KeyboardInputMode.QWERTY_ENGLISH,
                previousWord = previousWordForBigram
            )
            _state.update { latest ->
                if (latest.activeConversionReading == activeReading) {
                    latest.copy(
                        candidates = refreshed,
                        selectedCandidateIndex = 0,
                        isConverting = false
                    )
                } else {
                    latest
                }
            }
        }
    }

    private fun commitActiveSegmentOrSelection(cur: KeyboardUiState, appendSpace: Boolean) {
        val chosen = LiveConversionPolicy.resolveCandidateForCommit(
            candidates = cur.candidates,
            selectedCandidateIndex = cur.selectedCandidateIndex,
            isManuallyConverting = cur.isConverting,
            liveConversionEnabled = currentSettings.liveConversionEnabled,
            isEnglishMode = cur.mode == KeyboardInputMode.QWERTY_ENGLISH,
            isSegmentAdjusted = cur.isSegmentAdjusted
        )
        if (chosen != null) {
            commitCandidateInternal(chosen, appendSpace = appendSpace)
        } else if (cur.isSegmentAdjusted) {
            commitActiveSegmentRaw(cur, appendSpace = appendSpace)
        } else {
            commitComposingRaw()
            if (appendSpace) {
                val space = spaceCharacter()
                currentTarget()?.commitText(space)
                _state.update { it.copy(lastCommittedText = space) }
            }
        }
    }

    private fun commitActiveSegmentRaw(cur: KeyboardUiState, appendSpace: Boolean) {
        convertJob?.cancel()
        val active = cur.activeConversionReading
        val remaining = cur.remainingConversionReading
        val pending = cur.pendingRomaji
        val space = if (appendSpace) spaceCharacter() else ""
        if (active.isNotEmpty()) {
            currentTarget()?.commitText(active)
        }
        if (appendSpace) {
            currentTarget()?.commitText(space)
        }
        if (remaining.isNotEmpty() || pending.isNotEmpty()) {
            _state.update { it.copy(lastCommittedText = if (appendSpace) space else active) }
            updateComposing(remaining, pending)
        } else {
            _state.update {
                it.copy(
                    composingReading = "",
                    pendingRomaji = "",
                    conversionSegmentLength = null,
                    katakanaOverride = ComposingKatakanaOverride.NONE,
                    candidates = emptyList(),
                    selectedCandidateIndex = 0,
                    isConverting = false,
                    isCandidateExpanded = false,
                    lastCommittedText = if (appendSpace) space else active
                )
            }
        }
    }

    private fun commitCandidateInternal(candidate: Candidate, appendSpace: Boolean) {
        convertJob?.cancel()
        toggleEngine.reset()
        clearUndo()
        val cur = _state.value
        val activeReading = cur.activeConversionReading
        val baseRemaining = cur.remainingConversionReading
        val isPartial = candidate.type == CANDIDATE_TYPE_PARTIAL &&
            cur.conversionSegmentLength == null &&
            candidate.effectiveLength in 1 until activeReading.length
        val remainingReading = if (isPartial) {
            activeReading.substring(candidate.effectiveLength) + baseRemaining
        } else {
            baseRemaining
        }
        val learnedReading = if (isPartial) {
            candidate.yomi?.takeIf { it.isNotBlank() } ?: activeReading.take(candidate.effectiveLength)
        } else {
            activeReading
        }
        val pending = cur.pendingRomaji
        val commit = candidate.commitText
        val space = if (appendSpace) spaceCharacter() else ""
        currentTarget()?.commitText(commit)
        if (appendSpace) {
            currentTarget()?.commitText(space)
        }
        val lastText = if (appendSpace) space else commit
        val rawForUndo = if (cur.mode == KeyboardInputMode.QWERTY_ROMAJI) cur.rawRomajiInput else ""
        if (currentPrivacyState.allowCommitUndoBuffer &&
            !appendSpace && remainingReading.isEmpty() && pending.isEmpty() &&
            learnedReading.isNotEmpty() && commit.isNotEmpty()
        ) {
            commitUndoCoordinator.recordCommit(
                reading = learnedReading,
                committedText = commit,
                rawRomaji = rawForUndo
            )
        }
        val canUndoCommitNow = commitUndoCoordinator.hasPendingEntry()
        val undoPreviewNow = commitUndoCoordinator.peekEntry()?.committedText.orEmpty()

        if (remainingReading.isNotEmpty() || pending.isNotEmpty()) {
            _state.update {
                it.copy(
                    lastCommittedText = lastText,
                    canUndoCommit = canUndoCommitNow,
                    undoCommitPreview = undoPreviewNow
                )
            }
            updateComposing(remainingReading, pending, rawRomaji = "", togglePending = false)
        } else {
            _state.update {
                it.copy(
                    composingReading = "",
                    pendingRomaji = "",
                    rawRomajiInput = "",
                    isTogglePending = false,
                    conversionSegmentLength = null,
                    katakanaOverride = ComposingKatakanaOverride.NONE,
                    candidates = emptyList(),
                    selectedCandidateIndex = 0,
                    isConverting = false,
                    isCandidateExpanded = false,
                    lastCommittedText = lastText,
                    canUndoCommit = canUndoCommitNow,
                    undoCommitPreview = undoPreviewNow
                )
            }
        }
        if (candidate.type == CANDIDATE_TYPE_USER_TEMPLATE && commit.isNotEmpty()) {
            val tplReading = candidate.yomi?.takeIf { it.isNotBlank() } ?: learnedReading
            if (tplReading.isNotEmpty()) {
                scope.launch {
                    repository.markTemplateUsedByContent(tplReading, commit)
                }
            }
        }
        val isPureDigitDateTime = (candidate.type == CANDIDATE_TYPE_DATE || candidate.type == CANDIDATE_TYPE_TIME) &&
            KanaReadingDateTimeConverter.isPureDigitString(learnedReading)
        if (currentSettings.enableLearning &&
            currentPrivacyState.allowLearning &&
            !isPureDigitDateTime &&
            learnedReading.isNotEmpty() &&
            commit.isNotEmpty()
        ) {
            val prevWord = previousWordForBigram
            scope.launch {
                repository.recordLearnedSelection(learnedReading, commit)
                if (prevWord.isNotEmpty()) {
                    repository.recordBigram(prevWord, commit)
                }
            }
        }
        if (commit.isNotEmpty() && currentPrivacyState.allowNextWordPrediction) {
            previousWordForBigram = commit
            if (remainingReading.isEmpty() && pending.isEmpty() && !appendSpace) {
                refreshNextWordSuggestions(commit)
            } else {
                clearNextWordSuggestions()
            }
        } else {
            previousWordForBigram = ""
            clearNextWordSuggestions()
        }
    }

    fun commitDirectText(text: String) {
        if (text.isEmpty()) return
        clearUndo()
        clearNextWordSuggestions()
        commitComposingRaw()
        currentTarget()?.commitText(text)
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
        clearUndo()
        scope.launch {
            val full = repository.readClipboardText(item)
            commitDirectText(full)
        }
    }

    fun commitTemplateItem(template: UserTemplateEntity) {
        if (template.content.isEmpty()) return
        commitDirectText(template.content)
        scope.launch {
            repository.markTemplateUsed(template.id)
        }
    }

    fun toggleClipboardPin(item: ClipboardHistoryItem) {
        scope.launch {
            repository.toggleClipboardPin(item)
            refreshDrawers()
            target?.showNotice(if (item.isPinned) "ピン止めを解除しました" else "ピン止め固定しました")
        }
    }

    fun deleteClipboardItem(item: ClipboardHistoryItem) {
        scope.launch {
            repository.deleteClipboardItem(item)
            target?.showNotice("履歴から削除しました")
        }
    }

    fun addClipboardText(text: String) {
        if (text.isBlank()) return
        scope.launch {
            repository.addClipboardText(text)
            target?.showNotice("クリップボードから履歴に追加しました")
        }
    }

    fun registerQuickSnippet(
        category: QuickSnippetCategory,
        content: String,
        customLabel: String = "",
        customReading: String = ""
    ): Boolean {
        val registration = QuickSnippetSpec.buildRegistration(
            category = category,
            content = content,
            customLabel = customLabel,
            customReading = customReading
        ) ?: return false
        scope.launch {
            repository.addTemplate(
                reading = registration.reading,
                content = registration.content,
                label = registration.label
            )
            target?.showNotice("「${registration.label}」を定型文に登録しました")
        }
        return true
    }

    fun registerSnippetFromClipboardItem(
        category: QuickSnippetCategory,
        item: ClipboardHistoryItem,
        customLabel: String = ""
    ) {
        scope.launch {
            val fullText = repository.readClipboardText(item)
            registerQuickSnippet(
                category = category,
                content = fullText,
                customLabel = customLabel
            )
        }
    }

    fun deleteUserTemplate(id: Long) {
        scope.launch {
            repository.deleteTemplate(id)
            target?.showNotice("定型文を削除しました")
        }
    }

    fun startSnippetDraft(
        category: QuickSnippetCategory,
        initialText: String = "",
        customLabel: String = ""
    ) {
        clearComposing()
        _state.update {
            it.copy(
                isSymbolDrawerOpen = false,
                isCandidateExpanded = false,
                snippetDraft = SnippetDraftState(
                    isActive = true,
                    category = category,
                    text = initialText,
                    customLabel = customLabel
                )
            )
        }
    }

    fun updateSnippetDraftCategory(category: QuickSnippetCategory) {
        _state.update { cur ->
            if (!cur.snippetDraft.isActive) cur
            else cur.copy(snippetDraft = cur.snippetDraft.copy(category = category))
        }
    }

    fun saveSnippetDraft() {
        val cur = _state.value
        if (!cur.snippetDraft.isActive) return
        if (cur.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        val draft = _state.value.snippetDraft
        val saved = registerQuickSnippet(
            category = draft.category,
            content = draft.text,
            customLabel = draft.customLabel
        )
        if (saved) {
            _state.update {
                it.copy(
                    snippetDraft = SnippetDraftState(),
                    isSymbolDrawerOpen = true,
                    activeDrawerTab = DrawerTab.TEMPLATES
                )
            }
        } else {
            target?.showNotice("登録する文字を入力してください")
        }
    }

    fun cancelSnippetDraft() {
        if (!_state.value.snippetDraft.isActive) return
        clearComposing()
        _state.update {
            it.copy(
                snippetDraft = SnippetDraftState(),
                isSymbolDrawerOpen = true,
                activeDrawerTab = DrawerTab.TEMPLATES
            )
        }
    }

    fun clearSnippetDraftForHide() {
        if (!_state.value.snippetDraft.isActive) return
        clearComposing()
        _state.update { it.copy(snippetDraft = SnippetDraftState()) }
    }

    fun toggleEditSelectionMode() {
        _state.update { it.copy(isEditSelectionMode = !it.isEditSelectionMode) }
    }

    fun onEditMoveCursor(
        deltaHorizontal: Int = 0,
        deltaLines: Int = 0,
        toStart: Boolean = false,
        toEnd: Boolean = false
    ) {
        clearUndo()
        clearNextWordSuggestions()
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        val activeTarget = currentTarget() ?: return
        val conn = activeTarget.editorConnection
        val handled = conn?.stepCursor(
            deltaHorizontal = deltaHorizontal,
            deltaLines = deltaLines,
            toStart = toStart,
            toEnd = toEnd,
            extendSelection = _state.value.isEditSelectionMode
        ) == true
        if (!handled && deltaHorizontal != 0) {
            activeTarget.moveCursor(deltaHorizontal)
        }
    }

    fun onEditSelectAll() {
        clearUndo()
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        if (currentTarget()?.editorConnection?.performSelectAll() == true) {
            _state.update { it.copy(isEditSelectionMode = true) }
        }
    }

    fun onEditCopy() {
        val ok = currentTarget()?.editorConnection?.performCopy() == true
        _state.update { it.copy(isEditSelectionMode = false) }
        if (ok) {
            target?.showNotice("コピーしました")
        } else {
            target?.showNotice("コピーするテキストを選択してください")
        }
    }

    fun onEditCut() {
        clearUndo()
        val ok = currentTarget()?.editorConnection?.performCut() == true
        _state.update { it.copy(isEditSelectionMode = false) }
        if (ok) {
            target?.showNotice("切り取りました")
        } else {
            target?.showNotice("切り取るテキストを選択してください")
        }
    }

    fun onEditPaste() {
        clearUndo()
        clearNextWordSuggestions()
        if (_state.value.fullComposingDisplay.isNotEmpty()) {
            commitComposingRaw()
        }
        if (currentTarget()?.editorConnection?.performPaste() != true) {
            target?.showNotice("貼り付けできるテキストがありません")
        }
    }

    fun requestVoiceInput() {
        clearCommitUndoOnly()
        clearNextWordSuggestions()
        target?.requestVoiceInput()
    }

    fun openAppSettings() {
        target?.openAppSettings()
    }

    fun moveCursor(delta: Int) {
        clearCommitUndoOnly()
        clearNextWordSuggestions()
        val cur = _state.value
        if (delta > 0 && toggleEngine.advanceCursorSlot()) {
            _state.update { it.copy(isTogglePending = false) }
            return
        }
        toggleEngine.reset()
        if (cur.isTogglePending) {
            _state.update { it.copy(isTogglePending = false) }
        }
        if (cur.fullComposingDisplay.isEmpty()) {
            currentTarget()?.moveCursor(delta)
            return
        }
        if (cur.mode == KeyboardInputMode.QWERTY_ENGLISH) {
            commitComposingRaw()
            currentTarget()?.moveCursor(delta)
            return
        }

        val reading = if (cur.pendingRomaji == "n") cur.composingReading + "ん" else cur.composingReading
        val pending = if (cur.pendingRomaji == "n") "" else cur.pendingRomaji
        if (reading.isEmpty()) {
            commitComposingRaw()
            currentTarget()?.moveCursor(delta)
            return
        }

        val nextSegLen = ConversionSegmentAdjuster.adjust(
            totalLength = reading.length,
            currentSegmentLength = cur.conversionSegmentLength,
            delta = delta
        )
        val readingChanged = reading != cur.composingReading || pending != cur.pendingRomaji
        if (!readingChanged && nextSegLen == cur.conversionSegmentLength) {
            return
        }

        val (activeReading, remainingReading) = ConversionSegmentAdjuster.splitReading(reading, nextSegLen)
        if (readingChanged) {
            currentTarget()?.setComposingText(reading + pending)
        }
        _state.update {
            it.copy(
                composingReading = reading,
                pendingRomaji = pending,
                isTogglePending = false,
                conversionSegmentLength = nextSegLen,
                katakanaOverride = ComposingKatakanaOverride.NONE,
                selectedCandidateIndex = 0
            )
        }

        convertJob?.cancel()
        convertJob = scope.launch {
            val results = engine.convert(
                input = activeReading,
                settings = currentSettings,
                isEnglishMode = false,
                previousWord = previousWordForBigram
            )
            val latest = _state.value
            if (latest.composingReading != reading || latest.conversionSegmentLength != nextSegLen) {
                return@launch
            }
            val preview = if (latest.isConverting && results.isNotEmpty()) {
                results.first().commitText + remainingReading + pending
            } else {
                reading + pending
            }
            currentTarget()?.setComposingText(preview)
            _state.update {
                it.copy(
                    candidates = results,
                    selectedCandidateIndex = 0
                )
            }
        }
    }

    fun clearComposing() {
        convertJob?.cancel()
        toggleEngine.reset()
        _state.update {
            it.copy(
                composingReading = "",
                pendingRomaji = "",
                rawRomajiInput = "",
                isTogglePending = false,
                conversionSegmentLength = null,
                katakanaOverride = ComposingKatakanaOverride.NONE,
                candidates = emptyList(),
                selectedCandidateIndex = 0,
                isConverting = false,
                isCandidateExpanded = false
            )
        }
        currentTarget()?.setComposingText("")
    }

    private fun commitComposingRaw() {
        convertJob?.cancel()
        toggleEngine.reset()
        val cur = _state.value
        val text = if (cur.pendingRomaji == "n") cur.composingReading + "ん" else cur.fullComposingDisplay
        if (text.isNotEmpty()) {
            currentTarget()?.commitText(text)
            _state.update {
                it.copy(
                    composingReading = "",
                    pendingRomaji = "",
                    rawRomajiInput = "",
                    isTogglePending = false,
                    conversionSegmentLength = null,
                    katakanaOverride = ComposingKatakanaOverride.NONE,
                    candidates = emptyList(),
                    selectedCandidateIndex = 0,
                    isConverting = false,
                    isCandidateExpanded = false,
                    lastCommittedText = text
                )
            }
        }
    }

    private fun updateComposing(
        reading: String,
        pending: String,
        rawRomaji: String = _state.value.rawRomajiInput,
        togglePending: Boolean = false
    ) {
        val display = reading + pending
        if (display.isNotEmpty()) {
            clearNextWordSuggestions()
        }
        currentTarget()?.setComposingText(display)
        _state.update {
            it.copy(
                composingReading = reading,
                pendingRomaji = pending,
                rawRomajiInput = rawRomaji,
                isTogglePending = togglePending,
                conversionSegmentLength = null,
                katakanaOverride = ComposingKatakanaOverride.NONE,
                selectedCandidateIndex = 0,
                isConverting = false,
                isCandidateExpanded = false,
                isSystemDictReady = dictStore.isSystemReady
            )
        }
        convertJob?.cancel()
        if (reading.isEmpty()) {
            _state.update { it.copy(candidates = emptyList()) }
            return
        }
        val isEng = _state.value.mode == KeyboardInputMode.QWERTY_ENGLISH
        val romajiForEngine = if (_state.value.mode == KeyboardInputMode.QWERTY_ROMAJI) rawRomaji else ""
        val prevWord = if (!isEng) previousWordForBigram else ""
        convertJob = scope.launch {
            val results = engine.convert(
                input = reading,
                settings = currentSettings,
                isEnglishMode = isEng,
                rawRomajiInput = romajiForEngine,
                previousWord = prevWord
            )
            val latest = _state.value
            if (latest.composingReading != reading || latest.pendingRomaji != pending || latest.conversionSegmentLength != null) {
                return@launch
            }
            val livePreview = LiveConversionPolicy.resolveComposingPreview(
                reading = reading,
                pendingRomaji = pending,
                candidates = results,
                liveConversionEnabled = currentSettings.liveConversionEnabled,
                isEnglishMode = isEng,
                isSegmentAdjusted = latest.isSegmentAdjusted,
                isManuallyConverting = latest.isConverting,
                selectedCandidateIndex = latest.selectedCandidateIndex
            )
            if (livePreview != display) {
                currentTarget()?.setComposingText(livePreview)
            }
            _state.update { it.copy(candidates = results) }
        }
    }

    companion object {
        fun resolveNextKatakanaOverride(
            current: ComposingKatakanaOverride,
            switchMode: KanaKatakanaSwitchMode
        ): ComposingKatakanaOverride = when (switchMode) {
            KanaKatakanaSwitchMode.CYCLE_FULL_HALF -> when (current) {
                ComposingKatakanaOverride.NONE -> ComposingKatakanaOverride.FULL_WIDTH
                ComposingKatakanaOverride.FULL_WIDTH -> ComposingKatakanaOverride.HALF_WIDTH
                ComposingKatakanaOverride.HALF_WIDTH -> ComposingKatakanaOverride.NONE
            }
            KanaKatakanaSwitchMode.FULL_WIDTH -> when (current) {
                ComposingKatakanaOverride.FULL_WIDTH -> ComposingKatakanaOverride.NONE
                ComposingKatakanaOverride.NONE,
                ComposingKatakanaOverride.HALF_WIDTH -> ComposingKatakanaOverride.FULL_WIDTH
            }
            KanaKatakanaSwitchMode.HALF_WIDTH -> when (current) {
                ComposingKatakanaOverride.HALF_WIDTH -> ComposingKatakanaOverride.NONE
                ComposingKatakanaOverride.NONE,
                ComposingKatakanaOverride.FULL_WIDTH -> ComposingKatakanaOverride.HALF_WIDTH
            }
        }

        fun katakanaSwitchActionLabel(
            current: ComposingKatakanaOverride,
            switchMode: KanaKatakanaSwitchMode
        ): String = when (resolveNextKatakanaOverride(current, switchMode)) {
            ComposingKatakanaOverride.FULL_WIDTH -> "カナ"
            ComposingKatakanaOverride.HALF_WIDTH -> "ｶﾅ"
            ComposingKatakanaOverride.NONE -> "ひら"
        }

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
