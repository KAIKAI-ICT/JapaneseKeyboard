package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackspaceGestureCoordinatorTest {

    private class SimpleConn(var doc: String, var cursor: Int = doc.length) : EditorTextConnection {
        override fun beginBatchEdit() {}
        override fun endBatchEdit() {}
        override fun getTextBeforeCursor(maxChars: Int): String =
            doc.substring((cursor - maxChars).coerceAtLeast(0), cursor)
        override fun getTextAfterCursor(maxChars: Int): String =
            doc.substring(cursor, (cursor + maxChars).coerceAtMost(doc.length))
        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            val s = (cursor - beforeLength).coerceAtLeast(0)
            val e = (cursor + afterLength).coerceAtMost(doc.length)
            doc = doc.substring(0, s) + doc.substring(e)
            cursor = s
            return true
        }
        override fun commitText(text: String, newCursorPosition: Int) {
            doc = doc.substring(0, cursor) + text + doc.substring(cursor)
            if (newCursorPosition > 0) cursor += text.length
        }
        override fun getDocumentLength(): Int = doc.length
        override fun getCursorPosition(): Int = cursor
    }

    @Test
    fun composingBehaviorMatchesSpecificationMatrix() {
        val conn = SimpleConn("確定済み")
        val coordinator = BackspaceGestureCoordinator()

        // Short left while composing -> clears composing only, leaves committed text untouched
        val shortLeft = coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_LEFT,
            hasComposingText = true,
            composingCharCount = 3,
            connection = conn
        )
        assertTrue(shortLeft.clearComposingRequested)
        assertEquals(DeleteHapticType.NORMAL, shortLeft.hapticType)
        assertEquals("確定済み", conn.doc)

        // Long left while composing -> clears composing only with strong haptic, leaves committed text untouched
        val longLeft = coordinator.execute(
            stage = DeleteKeyFlickStage.LONG_LEFT,
            hasComposingText = true,
            composingCharCount = 4,
            connection = conn
        )
        assertTrue(longLeft.clearComposingRequested)
        assertEquals(DeleteHapticType.STRONG, longLeft.hapticType)
        assertEquals("確定済み", conn.doc)

        // Short up & Long up while composing -> completely no-op, NO vibration, NO Undo
        val shortUp = coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_UP,
            hasComposingText = true,
            composingCharCount = 3,
            connection = conn
        )
        assertEquals(DeleteHapticType.NONE, shortUp.hapticType)
        assertFalse(shortUp.clearComposingRequested)
        assertFalse(coordinator.hasUndoEntry())

        val longUp = coordinator.execute(
            stage = DeleteKeyFlickStage.LONG_UP,
            hasComposingText = true,
            composingCharCount = 3,
            connection = conn
        )
        assertEquals(DeleteHapticType.NONE, longUp.hapticType)
        assertFalse(longUp.clearComposingRequested)
        assertFalse(coordinator.hasUndoEntry())
        assertEquals("確定済み", conn.doc)
    }

    @Test
    fun committedFullDeleteUndoAndClearedByNonDeleteInput() {
        val conn = SimpleConn("行1\n行2|後ろ", cursor = 6) // "行1\n行2|" ("|後ろ" stays? wait length of "行1\n行2" is 6)
        // Correct cursor for "行1\n行2": 2 + 1 + 2 = 5
        conn.doc = "行1\n行2後ろ"
        conn.cursor = 5
        val coordinator = BackspaceGestureCoordinator()

        val longLeft = coordinator.execute(
            stage = DeleteKeyFlickStage.LONG_LEFT,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn
        )
        assertEquals(DeleteHapticType.STRONG, longLeft.hapticType)
        assertEquals("後ろ", conn.doc)
        assertEquals(0, conn.cursor)
        assertTrue(coordinator.hasUndoEntry())

        // Down flick restores deleted text
        coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_DOWN,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn
        )
        assertEquals("行1\n行2後ろ", conn.doc)
        assertEquals(5, conn.cursor)

        // Delete again, then simulate non-delete key input clearing Undo history
        coordinator.execute(
            stage = DeleteKeyFlickStage.LONG_UP,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn
        )
        assertEquals("行1\n行2", conn.doc)
        assertTrue(coordinator.hasUndoEntry())

        coordinator.clearUndoHistory()
        assertFalse(coordinator.hasUndoEntry())

        // Down flick after non-delete input does NOT restore
        coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_DOWN,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn
        )
        assertEquals("行1\n行2", conn.doc)
    }

    @Test
    fun recordUndoFalseSuppressesUndoAndOmitsRestoreHint() {
        val conn = SimpleConn("hello world!tail", cursor = 12)
        val coordinator = BackspaceGestureCoordinator(
            fullDeleteController = FullDeleteController(chunkSize = 4, maxChunks = 1)
        )

        val shortLeft = coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_LEFT,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn,
            recordUndo = false
        )
        assertEquals(1, shortLeft.deletedCount)
        assertFalse(coordinator.hasUndoEntry())

        val longLeft = coordinator.execute(
            stage = DeleteKeyFlickStage.LONG_LEFT,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn,
            recordUndo = false
        )
        assertEquals(4, longLeft.deletedCount)
        assertTrue(longLeft.truncatedOrStalled)
        assertFalse(longLeft.noticeMessage.orEmpty().contains("復元可能"))
        assertFalse(coordinator.hasUndoEntry())

        val shortUp = coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_UP,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn,
            recordUndo = false
        )
        assertEquals(4, shortUp.deletedCount)
        assertFalse(coordinator.hasUndoEntry())

        val beforeUndo = conn.doc
        coordinator.execute(
            stage = DeleteKeyFlickStage.SHORT_DOWN,
            hasComposingText = false,
            composingCharCount = 0,
            connection = conn,
            recordUndo = false
        )
        assertEquals(beforeUndo, conn.doc)
    }
}
