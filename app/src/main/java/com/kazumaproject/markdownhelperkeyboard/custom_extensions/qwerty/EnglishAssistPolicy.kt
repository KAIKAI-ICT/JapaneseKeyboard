package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

/**
 * Pure Kotlin policy for English QWERTY smart typing conveniences:
 * - Auto-capitalization at the start of text, after newline, or after ". ", "! ", "? "
 * - Double-space shortcut to commit ". " when rapidly tapping space after a word
 */
object EnglishAssistPolicy {

    const val DOUBLE_SPACE_WINDOW_MS: Long = 450L

    fun shouldAutoCapitalize(
        textBeforeCursor: String,
        currentComposing: String,
        isEnglishMode: Boolean,
        autoCapEnabled: Boolean
    ): Boolean {
        if (!isEnglishMode || !autoCapEnabled || currentComposing.isNotEmpty()) {
            return false
        }
        if (textBeforeCursor.isEmpty()) return true
        if (textBeforeCursor.endsWith("\n")) return true
        val trimmedEnd = textBeforeCursor.trimEnd { it == ' ' }
        if (trimmedEnd.length == textBeforeCursor.length) {
            // No trailing space right after punctuation
            return false
        }
        val lastNonSpace = trimmedEnd.lastOrNull() ?: return true
        return lastNonSpace == '.' || lastNonSpace == '!' || lastNonSpace == '?'
    }

    fun shouldConvertDoubleSpaceToPeriod(
        textBeforeCursor: String,
        isEnglishMode: Boolean,
        isComposingEmpty: Boolean,
        doubleSpaceEnabled: Boolean,
        nowMs: Long,
        lastSpaceTapMs: Long
    ): Boolean {
        if (!isEnglishMode || !isComposingEmpty || !doubleSpaceEnabled) return false
        if (lastSpaceTapMs <= 0L || nowMs - lastSpaceTapMs > DOUBLE_SPACE_WINDOW_MS) return false
        if (textBeforeCursor.length < 2) return false
        if (!textBeforeCursor.endsWith(" ")) return false
        val charBeforeSpace = textBeforeCursor[textBeforeCursor.length - 2]
        return charBeforeSpace.isLetterOrDigit() || charBeforeSpace == ')' || charBeforeSpace == '"' || charBeforeSpace == '\''
    }
}
