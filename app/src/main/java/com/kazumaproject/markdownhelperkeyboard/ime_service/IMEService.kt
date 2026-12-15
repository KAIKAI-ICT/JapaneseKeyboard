package com.kazumaproject.markdownhelperkeyboard.ime_service

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.kazumaproject.markdownhelperkeyboard.SumireApplication
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.EditorTextConnection
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.keyboard.ImeTarget
import com.kazumaproject.markdownhelperkeyboard.keyboard.KeyboardController
import com.kazumaproject.markdownhelperkeyboard.keyboard.SumireKeyboardPanel
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class IMEService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var controller: KeyboardController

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
            val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            sendDownUpKeyEvents(keyCode)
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
            get() = currentInputConnection?.let { AndroidInputConnectionAdapter(it) }

        override fun showNotice(message: String) {
            Toast.makeText(this@IMEService, message, Toast.LENGTH_SHORT).show()
        }
    }

    private class AndroidInputConnectionAdapter(
        private val ic: InputConnection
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
            persistNumberPadFullWidth = app.preferences::updateNumberPadFullWidthDigits
        )
        controller.attachTarget(imeTarget)

        serviceScope.launch {
            app.preferences.settingsFlow.collect { settings ->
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
        val app = application as SumireApplication
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@IMEService)
            setViewTreeViewModelStoreOwner(this@IMEService)
            setViewTreeSavedStateRegistryOwner(this@IMEService)
            setContent {
                val uiState by controller.state.collectAsState()
                val settings by app.preferences.settingsFlow.collectAsState(initial = SumireSettings())
                SumireAppTheme {
                    SumireKeyboardPanel(
                        state = uiState,
                        settings = settings,
                        controller = controller
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        controller.clearComposing()
        controller.applyEditorInputType(info?.inputType ?: 0, restarting)
        controller.refreshDrawers()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        controller.clearComposing()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }
}
