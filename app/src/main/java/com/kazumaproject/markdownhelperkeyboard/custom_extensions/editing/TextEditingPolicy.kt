package com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing

/**
 * Pure Kotlin editing policy for the Cursor & Selection Pad (カーソル・選択・編集ツール)
 * so both Android InputConnection and the Compose TextFieldValue sandbox share identical logic.
 */
object TextEditingPolicy {

    data class SelectionEditResult(
        val anchor: Int,
        val cursor: Int
    ) {
        val rangeStart: Int get() = minOf(anchor, cursor)
        val rangeEnd: Int get() = maxOf(anchor, cursor)
    }

    fun moveCursorVertical(
        text: String,
        cursor: Int,
        deltaLines: Int
    ): Int {
        if (text.isEmpty() || deltaLines == 0) return cursor.coerceIn(0, text.length)
        val safeCursor = cursor.coerceIn(0, text.length)

        // Split into line start offsets
        val lineStarts = mutableListOf(0)
        for (i in text.indices) {
            if (text[i] == '\n') {
                lineStarts.add(i + 1)
            }
        }

        // Locate current line index
        var currentLine = 0
        for (i in lineStarts.indices) {
            if (lineStarts[i] <= safeCursor) {
                currentLine = i
            } else {
                break
            }
        }

        val currentColumn = safeCursor - lineStarts[currentLine]
        val targetLine = (currentLine + deltaLines).coerceIn(0, lineStarts.lastIndex)
        if (targetLine == currentLine) {
            return if (deltaLines < 0) 0 else text.length
        }

        val targetStart = lineStarts[targetLine]
        val targetEnd = if (targetLine < lineStarts.lastIndex) {
            (lineStarts[targetLine + 1] - 1).coerceAtLeast(targetStart)
        } else {
            text.length
        }
        val targetLineLen = (targetEnd - targetStart).coerceAtLeast(0)
        return targetStart + currentColumn.coerceAtMost(targetLineLen)
    }

    fun applyCursorStep(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        anchorIndex: Int,
        selectionMode: Boolean,
        deltaHorizontal: Int = 0,
        deltaLines: Int = 0,
        moveToStart: Boolean = false,
        moveToEnd: Boolean = false
    ): SelectionEditResult {
        val len = text.length
        val currentFocus = if (selectionEnd != anchorIndex) selectionEnd else selectionStart
        val safeFocus = currentFocus.coerceIn(0, len)
        val nextFocus = when {
            moveToStart -> 0
            moveToEnd -> len
            deltaLines != 0 -> moveCursorVertical(text, safeFocus, deltaLines)
            deltaHorizontal != 0 -> (safeFocus + deltaHorizontal).coerceIn(0, len)
            else -> safeFocus
        }
        return if (selectionMode) {
            val safeAnchor = anchorIndex.coerceIn(0, len)
            SelectionEditResult(anchor = safeAnchor, cursor = nextFocus)
        } else {
            SelectionEditResult(anchor = nextFocus, cursor = nextFocus)
        }
    }
}
