package com.kazumaproject.markdownhelperkeyboard.ime_service

import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kazumaproject.markdownhelperkeyboard.MainActivity
import com.kazumaproject.markdownhelperkeyboard.SumireApplication
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.ClipboardCapturePolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.EditorTextConnection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.InputPrivacyPolicy
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.keyboard.ImeTarget
import com.kazumaproject.markdownhelperkeyboard.keyboard.KeyboardController
import com.kazumaproject.markdownhelperkeyboard.keyboard.SumireKeyboardPanel
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireAppTheme
import com.kazumaproject.markdownhelperkeyboard.ui.theme.paletteForPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

class IMEService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var controller: KeyboardController
    private var clipboardManager: ClipboardManager? = null
    private var autoClipboardCaptureEnabled: Boolean = false
    private var isPrivateEditorFocused: Boolean = false
    private var lastCapturedClipboardText: String? = null
    private val latestSettings = MutableStateFlow<SumireSettings?>(null)

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        capturePrimaryClipIfAllowed()
    }

    private val imeTarget = object : ImeTarget {
        override fun setComposingText(text: String) {
            currentInputConnection?.setComposingText(text, 1)
        }

        override fun commitText(text: String) {
            currentInputConnection?.commitText(text, 1)
        }

        override fun deleteBeforeCursor() {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }

        override fun moveCursor(delta: Int) {
            if (delta == 0) return
            val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(abs(delta).coerceAtMost(8)) {
                sendDownUpKeyEvents(keyCode)
            }
        }

        override fun sendEnter() {
            val ic = currentInputConnection ?: return
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                ?: EditorInfo.IME_ACTION_NONE
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }
        }

        override val editorConnection: EditorTextConnection?
            get() = currentInputConnection?.let {
                AndroidInputConnectionAdapter(it, ::sendDownUpKeyEvents) { event ->
                    it.sendKeyEvent(event)
                }
            }

        override fun showNotice(message: String) {
            Toast.makeText(this@IMEService, message, Toast.LENGTH_SHORT).show()
        }

        override fun requestVoiceInput(): Boolean {
            val switched = VoiceInputCoordinator.switchToVoiceInput(this@IMEService)
            if (!switched) {
                showNotice("有効な音声入力が見つかりません（端末設定で音声入力を有効にしてください）")
            }
            return switched
        }

        override fun openAppSettings() {
            val intent = Intent(this@IMEService, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_SETTINGS
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(intent)
            requestHideSelf(0)
        }
    }

    private class AndroidInputConnectionAdapter(
        private val ic: InputConnection,
        private val sendKey: (Int) -> Unit,
        private val sendKeyEvent: (KeyEvent) -> Boolean
    ) : EditorTextConnection {
        override fun beginBatchEdit() {
            ic.beginBatchEdit()
        }

        override fun endBatchEdit() {
            ic.endBatchEdit()
        }

        override fun getTextBeforeCursor(maxChars: Int): String =
            ic.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()

        override fun getTextAfterCursor(maxChars: Int): String =
            ic.getTextAfterCursor(maxChars, 0)?.toString().orEmpty()

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean =
            ic.deleteSurroundingText(beforeLength, afterLength)

        override fun commitText(text: String, newCursorPosition: Int) {
            ic.commitText(text, newCursorPosition)
        }

        override fun getDocumentLength(): Int? =
            runCatching { ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.length }.getOrNull()

        override fun getCursorPosition(): Int? =
            runCatching {
                val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return@runCatching null
                val startOffset = extracted.startOffset
                val selectionStart = extracted.selectionStart
                if (startOffset < 0 || selectionStart < 0) return@runCatching null
                startOffset + selectionStart
            }.getOrNull()

        override fun performSelectAll(): Boolean =
            ic.performContextMenuAction(android.R.id.selectAll)

        override fun performCopy(): Boolean =
            ic.performContextMenuAction(android.R.id.copy)

        override fun performCut(): Boolean =
            ic.performContextMenuAction(android.R.id.cut)

        override fun performPaste(): Boolean =
            ic.performContextMenuAction(android.R.id.paste)

        override fun stepCursor(
            deltaHorizontal: Int,
            deltaLines: Int,
            toStart: Boolean,
            toEnd: Boolean,
            extendSelection: Boolean
        ): Boolean {
            val keyCode = when {
                toStart -> KeyEvent.KEYCODE_MOVE_HOME
                toEnd -> KeyEvent.KEYCODE_MOVE_END
                deltaLines < 0 -> KeyEvent.KEYCODE_DPAD_UP
                deltaLines > 0 -> KeyEvent.KEYCODE_DPAD_DOWN
                deltaHorizontal < 0 -> KeyEvent.KEYCODE_DPAD_LEFT
                deltaHorizontal > 0 -> KeyEvent.KEYCODE_DPAD_RIGHT
                else -> return false
            }
            if (extendSelection) {
                val now = android.os.SystemClock.uptimeMillis()
                sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, 0))
                sendKey(keyCode)
                sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0))
            } else {
                sendKey(keyCode)
            }
            return true
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val app = application as SumireApplication
        controller = KeyboardController(
            scope = serviceScope,
            engine = app.conversionEngine,
            dictStore = app.dictionaryStore,
            repository = app.repository,
            persistRecentSymbols = app.preferences::updateRecentSymbols,
            persistNumberPadFullWidth = app.preferences::updateNumberPadFullWidthDigits,
            persistOneHandedMode = app.preferences::updateOneHandedMode
        )
        controller.attachTarget(imeTarget)

        clipboardManager = (getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager)?.also { cm ->
            cm.addPrimaryClipChangedListener(primaryClipListener)
        }

        serviceScope.launch {
            app.preferences.settingsFlow.collect { settings ->
                latestSettings.value = settings
                autoClipboardCaptureEnabled = settings.autoClipboardCaptureEnabled
                controller.updateSettings(settings)
            }
        }
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@IMEService)
            setViewTreeViewModelStoreOwner(this@IMEService)
            setViewTreeSavedStateRegistryOwner(this@IMEService)
            setContent {
                val uiState by controller.state.collectAsState()
                val settings = latestSettings.collectAsState().value ?: return@setContent
                val palette = paletteForPreset(
                    preset = settings.themePreset,
                    isSystemDark = isSystemInDarkTheme(),
                    customProfile = settings.customThemeProfile
                )
                SumireAppTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.background)
                            .navigationBarsPadding()
                    ) {
                        SumireKeyboardPanel(
                            state = uiState,
                            settings = settings,
                            controller = controller
                        )
                    }
                }
            }
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        val inputType = attribute?.inputType ?: 0
        val imeOptions = attribute?.imeOptions ?: 0
        isPrivateEditorFocused = InputPrivacyPolicy.evaluate(inputType, imeOptions).isPrivateInput
        controller.onStartInput(inputType, restarting, imeOptions)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        moveLifecycleToResumed()
        val inputType = info?.inputType ?: 0
        val imeOptions = info?.imeOptions ?: 0
        isPrivateEditorFocused = InputPrivacyPolicy.evaluate(inputType, imeOptions).isPrivateInput
        controller.clearComposing()
        if (!restarting) {
            controller.resetToDefaultInputState()
        }
        controller.applyEditorInputType(inputType, restarting, imeOptions)
        capturePrimaryClipIfAllowed()
        controller.refreshDrawers()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        isPrivateEditorFocused = false
        controller.clearSnippetDraftForHide()
        controller.clearComposing()
        if (finishingInput) {
            controller.resetToDefaultInputState()
        }
        moveLifecycleToStopped()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(primaryClipListener)
        clipboardManager = null
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED &&
            lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)
        ) {
            moveLifecycleToStopped()
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun moveLifecycleToResumed() {
        val state = lifecycleRegistry.currentState
        if (state == Lifecycle.State.DESTROYED || !state.isAtLeast(Lifecycle.State.CREATED)) return
        if (!state.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    private fun moveLifecycleToStopped() {
        val state = lifecycleRegistry.currentState
        if (state == Lifecycle.State.DESTROYED) return
        if (state.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    private fun capturePrimaryClipIfAllowed() {
        if (!autoClipboardCaptureEnabled || isPrivateEditorFocused) return
        val cm = clipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return
        val isSensitive = ClipboardCapturePolicy.isClipSensitive(clip.description)
        val rawText = runCatching {
            clip.getItemAt(0)?.coerceToText(this)?.toString()
        }.getOrNull()
        val accepted = ClipboardCapturePolicy.evaluateCaptureCandidate(
            text = rawText,
            isSensitive = isSensitive,
            autoCaptureEnabled = autoClipboardCaptureEnabled,
            lastCapturedText = lastCapturedClipboardText
        ) ?: return
        lastCapturedClipboardText = accepted
        val app = application as SumireApplication
        serviceScope.launch {
            app.repository.addClipboardText(accepted)
        }
    }
}
