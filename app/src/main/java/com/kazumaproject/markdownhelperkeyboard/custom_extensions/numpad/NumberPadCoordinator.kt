package com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode

data class NumberPadState(
    val baseMode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    val isNumberPadActive: Boolean = false,
    val fullWidthDigits: Boolean = false
)

/**
 * Pure Kotlin state coordinator for NumberPad activation, previous-layout preservation,
 * composing flush before switching, EditorInfo inputType auto-detection, and digit output formatting.
 */
class NumberPadCoordinator(
    initialMode: KeyboardInputMode = KeyboardInputMode.TENKEY_FLICK,
    initialFullWidth: Boolean = false
) {
    var state: NumberPadState = NumberPadState(
        baseMode = initialMode,
        isNumberPadActive = false,
        fullWidthDigits = initialFullWidth
    )
        private set

    private var lastAutoInputWasNumeric: Boolean = false

    fun syncBaseMode(mode: KeyboardInputMode) {
        state = state.copy(baseMode = mode)
    }

    fun syncFullWidthSetting(fullWidth: Boolean) {
        state = state.copy(fullWidthDigits = fullWidth)
    }

    fun setNumberPadActive(
        active: Boolean,
        hasComposingText: Boolean,
        commitComposing: () -> Unit
    ): NumberPadState {
        if (state.isNumberPadActive == active) return state
        if (hasComposingText) {
            commitComposing()
        }
        state = state.copy(isNumberPadActive = active)
        return state
    }

    fun toggleNumberPad(
        hasComposingText: Boolean,
        commitComposing: () -> Unit
    ): NumberPadState = setNumberPadActive(
        active = !state.isNumberPadActive,
        hasComposingText = hasComposingText,
        commitComposing = commitComposing
    )

    fun returnToPreviousMode(
        hasComposingText: Boolean,
        commitComposing: () -> Unit
    ): KeyboardInputMode {
        setNumberPadActive(
            active = false,
            hasComposingText = hasComposingText,
            commitComposing = commitComposing
        )
        return state.baseMode
    }

    fun toggleFullWidthDigits(): Boolean {
        val next = !state.fullWidthDigits
        state = state.copy(fullWidthDigits = next)
        return next
    }

    /**
     * Evaluates Android EditorInfo.inputType on input view start.
     * Auto-activates NumberPad for numeric/phone/datetime input classes and auto-restores
     * the previous layout when moving to a standard text field.
     */
    fun applyEditorInputType(
        inputType: Int,
        restarting: Boolean,
        hasComposingText: Boolean,
        commitComposing: () -> Unit
    ): NumberPadState {
        val isNumeric = isNumericInputType(inputType)
        if (isNumeric) {
            if (!restarting || !lastAutoInputWasNumeric) {
                setNumberPadActive(true, hasComposingText, commitComposing)
            }
        } else {
            if (!restarting || lastAutoInputWasNumeric) {
                setNumberPadActive(false, hasComposingText, commitComposing)
            }
        }
        lastAutoInputWasNumeric = isNumeric
        return state
    }

    fun resolveKeyOutput(spec: NumberPadKeySpec, dir: NumberPadFlickDirection): String {
        val raw = spec.rawFor(dir)
        return NumberPadLayout.formatOutput(raw, state.fullWidthDigits)
    }

    companion object {
        // Matches android.text.InputType constants for pure-JVM testability
        const val TYPE_MASK_CLASS = 0x0000000f
        const val TYPE_CLASS_TEXT = 0x00000001
        const val TYPE_CLASS_NUMBER = 0x00000002
        const val TYPE_CLASS_PHONE = 0x00000003
        const val TYPE_CLASS_DATETIME = 0x00000004

        fun isNumericInputType(inputType: Int): Boolean {
            val inputClass = inputType and TYPE_MASK_CLASS
            return inputClass == TYPE_CLASS_NUMBER ||
                inputClass == TYPE_CLASS_PHONE ||
                inputClass == TYPE_CLASS_DATETIME
        }
    }
}
