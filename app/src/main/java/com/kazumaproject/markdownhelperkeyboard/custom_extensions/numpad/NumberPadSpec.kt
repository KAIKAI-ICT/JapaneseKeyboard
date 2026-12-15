package com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad

enum class NumberPadFlickDirection {
    CENTER,
    LEFT,
    UP,
    RIGHT,
    DOWN
}

data class NumberPadKeySpec(
    val id: String,
    val label: String,
    val center: String,
    val left: String = "",
    val up: String = "",
    val right: String = "",
    val down: String = "",
    val subHint: String = ""
) {
    fun rawFor(dir: NumberPadFlickDirection): String = when (dir) {
        NumberPadFlickDirection.CENTER -> center
        NumberPadFlickDirection.LEFT -> left.ifEmpty { center }
        NumberPadFlickDirection.UP -> up.ifEmpty { center }
        NumberPadFlickDirection.RIGHT -> right.ifEmpty { center }
        NumberPadFlickDirection.DOWN -> down.ifEmpty { center }
    }
}

object NumberPadLayout {

    val ROWS: List<List<NumberPadKeySpec>> = listOf(
        listOf(
            NumberPadKeySpec("1", "1", "1", "(", "/", ")", "~", "( / )"),
            NumberPadKeySpec("2", "2", "2", "@", "_", "#", "&", "@ _ #"),
            NumberPadKeySpec("3", "3", "3", "+", "*", "=", "%", "+ * =")
        ),
        listOf(
            NumberPadKeySpec("4", "4", "4", "[", "$", "]", "¥", "[ ¥ ]"),
            NumberPadKeySpec("5", "5", "5", ";", ":", "'", "\"", "; : \""),
            NumberPadKeySpec("6", "6", "6", "<", "^", ">", "|", "< ^ >")
        ),
        listOf(
            NumberPadKeySpec("7", "7", "7", "{", "?", "}", "!", "{ ? }"),
            NumberPadKeySpec("8", "8", "8", "「", "・", "」", "…", "「・」"),
            NumberPadKeySpec("9", "9", "9", "【", "〒", "】", "※", "【〒】")
        ),
        listOf(
            NumberPadKeySpec("dot", ".", ".", ",", "。", "、", "…", ", 。 、"),
            NumberPadKeySpec("0", "0", "0", "00", "：", "/", "±", "00 : /"),
            NumberPadKeySpec("minus", "-", "-", "+", "×", "÷", "ー", "+ × ÷")
        )
    )

    /**
     * Converts ASCII digits ('0'..'9') to full-width Japanese digits ('０'..'９')
     * when [fullWidthDigits] is true. Auxiliary symbols are preserved as-is.
     */
    fun formatOutput(raw: String, fullWidthDigits: Boolean): String {
        if (!fullWidthDigits || raw.isEmpty()) return raw
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') {
                sb.append((ch.code - '0'.code + '０'.code).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
