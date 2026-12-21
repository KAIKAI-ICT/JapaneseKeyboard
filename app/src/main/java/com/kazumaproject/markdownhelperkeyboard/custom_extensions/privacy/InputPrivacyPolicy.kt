package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

/**
 * Pure Kotlin privacy classification for Android EditorInfo inputType and imeOptions.
 * Constants mirror android.text.InputType and android.view.inputmethod.EditorInfo so
 * this policy stays fully unit-testable on the JVM without Android framework stubs.
 */
data class InputPrivacyState(
    val isPasswordField: Boolean = false,
    val isNoPersonalizedLearning: Boolean = false
) {
    val isPrivateInput: Boolean get() = isPasswordField || isNoPersonalizedLearning
    val allowLearning: Boolean get() = !isPrivateInput
    val allowNextWordPrediction: Boolean get() = !isPrivateInput
    val allowAutoClipboardCapture: Boolean get() = !isPrivateInput
    val allowCommitUndoBuffer: Boolean get() = !isPrivateInput
    val allowDeleteUndoBuffer: Boolean get() = !isPrivateInput
}

object InputPrivacyPolicy {
    const val TYPE_MASK_CLASS = 0x0000000F
    const val TYPE_MASK_VARIATION = 0x00000FF0

    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002

    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000E0
    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    const val IME_FLAG_NO_PERSONALIZED_LEARNING = 0x01000000

    fun isPasswordField(inputType: Int): Boolean {
        val inputClass = inputType and TYPE_MASK_CLASS
        val variation = inputType and TYPE_MASK_VARIATION
        return when (inputClass) {
            TYPE_CLASS_TEXT -> variation == TYPE_TEXT_VARIATION_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_WEB_PASSWORD
            TYPE_CLASS_NUMBER -> variation == TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun isNoPersonalizedLearning(imeOptions: Int): Boolean {
        return (imeOptions and IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
    }

    fun evaluate(inputType: Int, imeOptions: Int = 0): InputPrivacyState {
        return InputPrivacyState(
            isPasswordField = isPasswordField(inputType),
            isNoPersonalizedLearning = isNoPersonalizedLearning(imeOptions)
        )
    }

    fun shouldClearUndoOnStartInput(restarting: Boolean, state: InputPrivacyState): Boolean {
        return !restarting || state.isPrivateInput
    }
}
