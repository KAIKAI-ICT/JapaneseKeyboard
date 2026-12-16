package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

enum class QwertyFlickUpMode(val label: String) {
    DIGIT_AND_SYMBOL("数字・記号"),
    UPPERCASE("大文字 (ABC)"),
    OFF("オフ")
}

/**
 * Pure Kotlin mapping for KazumaProject-style QWERTY flick-up characters:
 * flicking UP on a letter key inputs a top-row digit (q..p -> 1..0) or punctuation/symbol
 * (a..l, z..m), or switches cleanly to the uppercase character when configured.
 */
object QwertyFlickSpec {

    private val FLICK_UP_DIGIT_SYMBOLS: Map<Char, String> = mapOf(
        // Row 1: 1..0
        'q' to "1", 'w' to "2", 'e' to "3", 'r' to "4", 't' to "5",
        'y' to "6", 'u' to "7", 'i' to "8", 'o' to "9", 'p' to "0",
        // Row 2: @ # $ _ & - + ( )
        'a' to "@", 's' to "#", 'd' to "$", 'f' to "_", 'g' to "&",
        'h' to "-", 'j' to "+", 'k' to "(", 'l' to ")",
        // Row 3: * " ' : ; ! ?
        'z' to "*", 'x' to "\"", 'c' to "'", 'v' to ":", 'b' to ";",
        'n' to "!", 'm' to "?"
    )

    fun flickUpOutputFor(
        baseChar: Char,
        mode: QwertyFlickUpMode
    ): String? {
        val lower = baseChar.lowercaseChar()
        return when (mode) {
            QwertyFlickUpMode.OFF -> null
            QwertyFlickUpMode.UPPERCASE ->
                if (lower in 'a'..'z') lower.uppercaseChar().toString() else null
            QwertyFlickUpMode.DIGIT_AND_SYMBOL -> FLICK_UP_DIGIT_SYMBOLS[lower]
        }
    }

    fun cornerHintFor(
        baseChar: Char,
        mode: QwertyFlickUpMode
    ): String? = when (mode) {
        QwertyFlickUpMode.DIGIT_AND_SYMBOL -> FLICK_UP_DIGIT_SYMBOLS[baseChar.lowercaseChar()]
        QwertyFlickUpMode.UPPERCASE, QwertyFlickUpMode.OFF -> null
    }
}
