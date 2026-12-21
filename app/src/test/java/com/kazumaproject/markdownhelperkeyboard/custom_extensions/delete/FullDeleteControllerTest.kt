package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullDeleteControllerTest {

    private class FakeEditorConnection(
        initialText: String,
        initialCursor: Int = initialText.length,
        var failAfterCalls: Int = Int.MAX_VALUE,
        var maxDeletePerCall: Int = Int.MAX_VALUE,
        var exposeDocLength: Boolean = true,
        var maxBeforeCursorChars: Int = Int.MAX_VALUE,
        var maxAfterCursorChars: Int = Int.MAX_VALUE,
        var maxReportedDocLength: Int = Int.MAX_VALUE
    ) : EditorTextConnection {
        var text: String = initialText
        var cursor: Int = initialCursor.coerceIn(0, initialText.length)
        var batchDepth: Int = 0
        var maxBatchDepthSeen: Int = 0
        private var deleteCalls = 0

        override fun beginBatchEdit() {
            batchDepth++
            if (batchDepth > maxBatchDepthSeen) maxBatchDepthSeen = batchDepth
        }

        override fun endBatchEdit() {
            batchDepth--
        }

        override fun getTextBeforeCursor(maxChars: Int): String {
            val effectiveMax = minOf(maxChars, maxBeforeCursorChars)
            val from = (cursor - effectiveMax).coerceAtLeast(0)
            return text.substring(from, cursor)
        }

        override fun getTextAfterCursor(maxChars: Int): String {
            val effectiveMax = minOf(maxChars, maxAfterCursorChars)
            val to = (cursor + effectiveMax).coerceAtMost(text.length)
            return text.substring(cursor, to)
        }

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            deleteCalls++
            if (deleteCalls > failAfterCalls) return false

            val actualBefore = minOf(beforeLength, maxDeletePerCall, cursor)
            val actualAfter = minOf(afterLength, maxDeletePerCall, text.length - cursor)
            val beforeStart = cursor - actualBefore
            val afterEnd = cursor + actualAfter
            text = text.substring(0, beforeStart) + text.substring(afterEnd)
            cursor = beforeStart
            return (beforeLength <= maxDeletePerCall && afterLength <= maxDeletePerCall)
        }

        override fun commitText(text: String, newCursorPosition: Int) {
            this.text = this.text.substring(0, cursor) + text + this.text.substring(cursor)
            if (newCursorPosition > 0) {
                cursor += text.length
            }
        }

        override fun getDocumentLength(): Int? =
            if (exposeDocLength) minOf(text.length, maxReportedDocLength) else null
    }

    @Test
    fun shortDeleteBeforeAndAfterRespectWordAndSymbolBoundariesWithUndo() {
        val conn = FakeEditorConnection("hello world!今日は", initialCursor = 12) // "hello world!|今日は"
        val controller = FullDeleteController()

        // Short left deletes single punctuation '!'
        val res1 = controller.deleteShortBefore(conn)
        assertEquals("!", res1.deletedText)
        assertFalse(res1.shouldStrongVibrate)
        assertEquals("hello world今日は", conn.text)
        assertEquals(11, conn.cursor)

        // Short left deletes contiguous word "world"
        val res2 = controller.deleteShortBefore(conn)
        assertEquals("world", res2.deletedText)
        assertEquals("hello 今日は", conn.text)
        assertEquals(6, conn.cursor)

        // Short up deletes contiguous word "今日は" after cursor
        val res3 = controller.deleteShortAfter(conn)
        assertEquals("今日は", res3.deletedText)
        assertFalse(res3.shouldStrongVibrate)
        assertEquals("hello ", conn.text)
        assertEquals(6, conn.cursor)

        // Undo 3 -> restores "今日は" AFTER cursor while keeping cursor at 6
        controller.undoLastDelete(conn)
        assertEquals("hello 今日は", conn.text)
        assertEquals(6, conn.cursor)

        // Undo 2 -> restores "world" BEFORE cursor, moving cursor to 11
        controller.undoLastDelete(conn)
        assertEquals("hello world今日は", conn.text)
        assertEquals(11, conn.cursor)

        // Undo 1 -> restores "!" BEFORE cursor, moving cursor to 12
        controller.undoLastDelete(conn)
        assertEquals("hello world!今日は", conn.text)
        assertEquals(12, conn.cursor)
    }

    @Test
    fun chunkedFullDeleteBeforeAndAfterAcrossNewlinesAndRepeatedChars() {
        val beforePart = "1234567890\n" + "あ".repeat(25) + "\nend"
        val afterPart = "\nnext" + "b".repeat(24) + "!tail"
        val conn = FakeEditorConnection(beforePart + afterPart, initialCursor = beforePart.length)
        val controller = FullDeleteController(chunkSize = 10, maxChunks = 20)

        val beforeRes = controller.deleteAllBefore(conn)
        assertEquals(beforePart, beforeRes.deletedText)
        assertTrue(beforeRes.shouldStrongVibrate)
        assertFalse(beforeRes.truncatedOrStalled)
        assertEquals(afterPart, conn.text)
        assertEquals(0, conn.cursor)
        assertEquals(0, conn.batchDepth)

        // Undo before-cursor deletion restores text and places cursor at end of restored part
        val undoBefore = controller.undoLastDelete(conn)
        assertNotNull(undoBefore)
        assertEquals(beforePart + afterPart, conn.text)
        assertEquals(beforePart.length, conn.cursor)

        // Full delete after cursor
        val afterRes = controller.deleteAllAfter(conn)
        assertEquals(afterPart, afterRes.deletedText)
        assertTrue(afterRes.shouldStrongVibrate)
        assertFalse(afterRes.truncatedOrStalled)
        assertEquals(beforePart, conn.text)
        assertEquals(beforePart.length, conn.cursor)

        // Undo after-cursor deletion restores text while keeping cursor before restored text
        val undoAfter = controller.undoLastDelete(conn)
        assertNotNull(undoAfter)
        assertEquals(beforePart + afterPart, conn.text)
        assertEquals(beforePart.length, conn.cursor)
    }

    @Test
    fun limitReachedRestoresExactDeletedSliceOnUndo() {
        val full = "0123456789abcdefghijABCDEFGHIJzzzzzzzzzz" // 40 chars
        val conn = FakeEditorConnection(full, initialCursor = full.length)
        val controller = FullDeleteController(chunkSize = 10, maxChunks = 3) // max 30 chars

        val res = controller.deleteAllBefore(conn)
        assertEquals(30, res.deletedCount)
        assertTrue(res.truncatedByLimit)
        assertTrue(res.shouldStrongVibrate)
        assertEquals("0123456789", conn.text)

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(full.length, conn.cursor)
    }

    @Test
    fun editorStallAndPartialDeleteMaintainsStrictUndoConsistency() {
        // Editor stops deleting after 1 chunk and even on partial chunk only deletes 4 of 10 chars
        val initial = "AAAAABBBBBCCCCCDDDDD12345"
        val conn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            failAfterCalls = 2,
            maxDeletePerCall = 6
        )
        val controller = FullDeleteController(chunkSize = 10, maxChunks = 10)

        val res = controller.deleteAllBefore(conn)
        // First chunk requested 10 chars from end ("DDDDD12345"), editor only deleted 6 chars ("D12345") and returned false
        assertTrue(res.stalled)
        assertEquals("D12345", res.deletedText)
        assertEquals("AAAAABBBBBCCCCCDDDD", conn.text)
        assertTrue(res.shouldStrongVibrate)

        // Undo restores the exact 6 chars so text returns bit-for-bit to `initial`
        controller.undoLastDelete(conn)
        assertEquals(initial, conn.text)
        assertEquals(initial.length, conn.cursor)
    }

    @Test
    fun zeroCharactersDeletedNeverTriggersStrongVibrationOrUndoEntry() {
        val conn = FakeEditorConnection("hello", initialCursor = 0)
        val controller = FullDeleteController()

        val resBefore = controller.deleteAllBefore(conn)
        assertEquals(0, resBefore.deletedCount)
        assertFalse(resBefore.shouldStrongVibrate)
        assertFalse(controller.hasUndoEntry())
        assertNull(controller.undoLastDelete(conn))

        val connEnd = FakeEditorConnection("hello", initialCursor = 5)
        val resAfter = controller.deleteAllAfter(connEnd)
        assertEquals(0, resAfter.deletedCount)
        assertFalse(resAfter.shouldStrongVibrate)
        assertFalse(controller.hasUndoEntry())
    }

    @Test
    fun deleteSurroundingTextTrueRecordsRequestedCharsWhenTextBeforeCursorCapsAt1000() {
        val full = "0123456789".repeat(250) // 2500 chars
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = full.length,
            exposeDocLength = false,
            maxBeforeCursorChars = 1000
        )
        val controller = FullDeleteController(chunkSize = 2000, maxChunks = 50)

        val res = controller.deleteAllBefore(conn)
        assertFalse(res.stalled)
        assertFalse(res.truncatedByLimit)
        assertEquals(full, res.deletedText)
        assertEquals("", conn.text)
        assertEquals(0, conn.cursor)
        assertTrue(controller.hasUndoEntry())

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(full.length, conn.cursor)
    }

    @Test
    fun deleteSurroundingTextTrueRecordsRequestedCharsWhenTextAfterCursorCapsAt1000() {
        val prefix = "KEEP:"
        val after = "abcdefghij".repeat(250) // 2500 chars
        val conn = FakeEditorConnection(
            initialText = prefix + after,
            initialCursor = prefix.length,
            exposeDocLength = false,
            maxAfterCursorChars = 1000
        )
        val controller = FullDeleteController(chunkSize = 2000, maxChunks = 50)

        val res = controller.deleteAllAfter(conn)
        assertFalse(res.stalled)
        assertFalse(res.truncatedByLimit)
        assertEquals(after, res.deletedText)
        assertEquals(prefix, conn.text)
        assertEquals(prefix.length, conn.cursor)
        assertTrue(controller.hasUndoEntry())

        controller.undoLastDelete(conn)
        assertEquals(prefix + after, conn.text)
        assertEquals(prefix.length, conn.cursor)
    }

    @Test
    fun deleteSurroundingTextTrueRecordsRequestedCharsWhenExtractedTextReturnsPartialLength() {
        val before = "あいうえお".repeat(450) // 2250 chars
        val after = "かきくけこ".repeat(450) // 2250 chars
        val full = before + after
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = before.length,
            exposeDocLength = true,
            maxReportedDocLength = 500
        )
        val controller = FullDeleteController(chunkSize = 1000, maxChunks = 20)

        // Full delete before cursor: getDocumentLength() stays 500 for first chunks
        val beforeRes = controller.deleteAllBefore(conn)
        assertFalse(beforeRes.stalled)
        assertEquals(before, beforeRes.deletedText)
        assertEquals(after, conn.text)
        assertEquals(0, conn.cursor)

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(before.length, conn.cursor)

        // Full delete after cursor: getDocumentLength() stays 500 for first chunks
        val afterRes = controller.deleteAllAfter(conn)
        assertFalse(afterRes.stalled)
        assertEquals(after, afterRes.deletedText)
        assertEquals(before, conn.text)
        assertEquals(before.length, conn.cursor)

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(before.length, conn.cursor)
    }

    @Test
    fun shortDeleteWithTrueAndPartialExtractedTextStillRecordsUndo() {
        val initial = "x".repeat(600) + " hello"
        val conn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeDocLength = true,
            maxReportedDocLength = 500
        )
        val controller = FullDeleteController()

        val resBefore = controller.deleteShortBefore(conn)
        assertFalse(resBefore.stalled)
        assertEquals("hello", resBefore.deletedText)
        assertTrue(controller.hasUndoEntry())

        controller.undoLastDelete(conn)
        assertEquals(initial, conn.text)
        assertEquals(initial.length, conn.cursor)

        val afterConn = FakeEditorConnection(
            initialText = "world " + "y".repeat(600),
            initialCursor = 0,
            exposeDocLength = true,
            maxReportedDocLength = 500
        )
        val resAfter = controller.deleteShortAfter(afterConn)
        assertFalse(resAfter.stalled)
        assertEquals("world", resAfter.deletedText)
        assertTrue(controller.hasUndoEntry())

        controller.undoLastDelete(afterConn)
        assertEquals("world " + "y".repeat(600), afterConn.text)
        assertEquals(0, afterConn.cursor)
    }

    @Test
    fun recordUndoFalseSuppressesHistoryAcrossAllDeleteOperations() {
        val controller = FullDeleteController()

        val shortBeforeConn = FakeEditorConnection("hello world")
        val r1 = controller.deleteShortBefore(shortBeforeConn, recordUndo = false)
        assertEquals("world", r1.deletedText)
        assertFalse(controller.hasUndoEntry())
        assertNull(controller.undoLastDelete(shortBeforeConn))

        val shortAfterConn = FakeEditorConnection("hello world", initialCursor = 0)
        val r2 = controller.deleteShortAfter(shortAfterConn, recordUndo = false)
        assertEquals("hello", r2.deletedText)
        assertFalse(controller.hasUndoEntry())

        val allBeforeConn = FakeEditorConnection("line1\nline2")
        val r3 = controller.deleteAllBefore(allBeforeConn, recordUndo = false)
        assertEquals("line1\nline2", r3.deletedText)
        assertFalse(controller.hasUndoEntry())

        val allAfterConn = FakeEditorConnection("line1\nline2", initialCursor = 0)
        val r4 = controller.deleteAllAfter(allAfterConn, recordUndo = false)
        assertEquals("line1\nline2", r4.deletedText)
        assertFalse(controller.hasUndoEntry())
    }
}
