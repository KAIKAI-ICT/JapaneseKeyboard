package com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing

import org.junit.Assert.assertEquals
import org.junit.Test

class TextEditingPolicyTest {

    @Test
    fun movesVerticallyPreservingColumnWithinShorterLine() {
        val text = "abcdef\nhi\n123456"
        // Line 0 col 4 -> 'e' (index 4). Line 1 is "hi" (starts at 7, length 2 -> index 9)
        val downToShort = TextEditingPolicy.moveCursorVertical(text, cursor = 4, deltaLines = 1)
        assertEquals(9, downToShort)

        // From line 2 col 4 ("1234|56" -> index 14) up to line 1 -> clamped to index 9
        val upFromThird = TextEditingPolicy.moveCursorVertical(text, cursor = 14, deltaLines = -1)
        assertEquals(9, upFromThird)
    }

    @Test
    fun selectionModeExtendsRangeFromAnchorAndNormalModeCollapses() {
        val text = "Hello Sumire"
        val extended = TextEditingPolicy.applyCursorStep(
            text = text,
            selectionStart = 2,
            selectionEnd = 2,
            anchorIndex = 2,
            selectionMode = true,
            deltaHorizontal = 3
        )
        assertEquals(2, extended.anchor)
        assertEquals(5, extended.cursor)
        assertEquals(2, extended.rangeStart)
        assertEquals(5, extended.rangeEnd)

        val collapsed = TextEditingPolicy.applyCursorStep(
            text = text,
            selectionStart = 2,
            selectionEnd = 5,
            anchorIndex = 2,
            selectionMode = false,
            moveToEnd = true
        )
        assertEquals(text.length, collapsed.anchor)
        assertEquals(text.length, collapsed.cursor)
    }
}
