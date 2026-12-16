package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode

/**
 * Pure Kotlin policy determining whether the Space key inserts a full-width ideographic space
 * ("　") or a half-width ASCII space (" ") depending on input mode and settings.
 */
object SpaceCharacterPolicy {
    const val HALF_WIDTH_SPACE = " "
    const val FULL_WIDTH_SPACE = "\u3000"

    fun resolveSpaceText(
        mode: KeyboardInputMode,
        isNumberPadActive: Boolean = false,
        numberPadFullWidthDigits: Boolean = false,
        kanaFullWidthSpace: Boolean = true
    ): String {
        if (isNumberPadActive) {
            return if (numberPadFullWidthDigits) FULL_WIDTH_SPACE else HALF_WIDTH_SPACE
        }
        if (!kanaFullWidthSpace) return HALF_WIDTH_SPACE
        return when (mode) {
            KeyboardInputMode.QWERTY_ENGLISH -> HALF_WIDTH_SPACE
            KeyboardInputMode.TENKEY_FLICK,
            KeyboardInputMode.QWERTY_ROMAJI,
            KeyboardInputMode.GOJUON,
            KeyboardInputMode.CUSTOM -> FULL_WIDTH_SPACE
        }
    }
}
