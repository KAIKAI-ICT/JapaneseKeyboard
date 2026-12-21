package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullDeleteControllerTest {

    private fun buildNonRepeatingText(length: Int, seed: String = "T"): String {
        val sb = StringBuilder(length)
        var index = 0
        while (sb.length < length) {
            sb.append(seed)
            sb.append(index.toString(36).padStart(4, '0'))
            sb.append(':')
            index++
        }
        return sb.substring(0, length)
    }

    private fun buildNonRepeatingJapaneseText(length: Int, label: String): String {
        val sb = StringBuilder(length)
        var index = 0
        while (sb.length < length) {
            sb.append(label)
            sb.append(index)
            sb.append('節')
            index++
        }
        return sb.substring(0, length)
    }

    private class FakeEditorConnection(
        initialText: String,
        initialCursor: Int = initialText.length,
        var failAfterCalls: Int = Int.MAX_VALUE,
        var maxDeletePerCall: Int = Int.MAX_VALUE,
        var exposeDocLength: Boolean = true,
        var exposeCursorPosition: Boolean = true,
        var maxBeforeCursorChars: Int = Int.MAX_VALUE,
        var maxAfterCursorChars: Int = Int.MAX_VALUE,
        var maxReportedDocLength: Int = Int.MAX_VALUE,
        var protectedPrefixLength: Int = 0,
        var ignoreDeleteReturnTrue: Boolean = false
    ) : EditorTextConnection {
        var text: String = initialText
        var cursor: Int = initialCursor.coerceIn(0, initialText.length)
        var batchDepth: Int = 0
        var maxBatchDepthSeen: Int = 0
        var deleteCallCount: Int = 0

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
            deleteCallCount++
            if (ignoreDeleteReturnTrue) return true
            if (deleteCallCount > failAfterCalls) return false

            val minAllowedStart = protectedPrefixLength.coerceIn(0, text.length)
            val maxDeletableBefore = (cursor - minAllowedStart).coerceAtLeast(0)
            val actualBefore = minOf(beforeLength, maxDeletePerCall, maxDeletableBefore)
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

        override fun getCursorPosition(): Int? =
            if (exposeCursorPosition) cursor else null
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
    fun chunkedFullDeleteBeforeAndAfterAcrossNewlines() {
        val beforePart = "1234567890\n" + buildNonRepeatingJapaneseText(25, "前") + "\nend"
        val afterPart = "\nnext" + buildNonRepeatingText(24, "N") + "!tail"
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
        val full = "0123456789abcdefghijABCDEFGHIJ!@#$%^&*()" // 40 unique chars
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
        val initial = "abcdefghijklmnop012345678"
        val conn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            failAfterCalls = 2,
            maxDeletePerCall = 6
        )
        val controller = FullDeleteController(chunkSize = 10, maxChunks = 10)

        val res = controller.deleteAllBefore(conn)
        // First chunk requested 10 chars from end ("p012345678"), editor only deleted 6 chars ("345678") and returned false
        assertTrue(res.stalled)
        assertEquals("345678", res.deletedText)
        assertEquals("abcdefghijklmnop012", conn.text)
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
    fun deleteBeforeCursorUsesCursorDeltaWhenTextBeforeCursorCapsAt1000() {
        val full = buildNonRepeatingText(2500, "B")
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = full.length,
            exposeDocLength = false,
            exposeCursorPosition = true,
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
    fun deleteBeforeAndAfterUseTextChangeWhenCursorPositionUnavailableAndCappedAt1000() {
        val before = buildNonRepeatingText(2500, "L")
        val after = buildNonRepeatingText(2500, "R")
        val full = before + after
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = before.length,
            exposeDocLength = false,
            exposeCursorPosition = false,
            maxBeforeCursorChars = 1000,
            maxAfterCursorChars = 1000
        )
        val controller = FullDeleteController(chunkSize = 2000, maxChunks = 50)

        val beforeRes = controller.deleteAllBefore(conn)
        assertFalse(beforeRes.stalled)
        assertEquals(before, beforeRes.deletedText)
        assertEquals(after, conn.text)
        assertEquals(0, conn.cursor)

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(before.length, conn.cursor)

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
    fun deleteWorksWhenExtractedTextLengthIsPartialButCursorPositionIsAccurate() {
        val before = buildNonRepeatingJapaneseText(2250, "前")
        val after = buildNonRepeatingJapaneseText(2250, "後")
        val full = before + after
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = before.length,
            exposeDocLength = true,
            exposeCursorPosition = true,
            maxReportedDocLength = 500
        )
        val controller = FullDeleteController(chunkSize = 1000, maxChunks = 20)

        val beforeRes = controller.deleteAllBefore(conn)
        assertFalse(beforeRes.stalled)
        assertEquals(before, beforeRes.deletedText)
        assertEquals(after, conn.text)
        assertEquals(0, conn.cursor)

        controller.undoLastDelete(conn)
        assertEquals(full, conn.text)
        assertEquals(before.length, conn.cursor)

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
    fun shortDeleteWithPartialExtractedTextRecordsExactUndo() {
        val initial = buildNonRepeatingText(600, "P") + " hello"
        val conn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeDocLength = true,
            exposeCursorPosition = true,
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

        val afterInitial = "world " + buildNonRepeatingText(600, "Q")
        val afterConn = FakeEditorConnection(
            initialText = afterInitial,
            initialCursor = 0,
            exposeDocLength = true,
            exposeCursorPosition = true,
            maxReportedDocLength = 500
        )
        val resAfter = controller.deleteShortAfter(afterConn)
        assertFalse(resAfter.stalled)
        assertEquals("world", resAfter.deletedText)
        assertTrue(controller.hasUndoEntry())

        controller.undoLastDelete(afterConn)
        assertEquals(afterInitial, afterConn.text)
        assertEquals(0, afterConn.cursor)
    }

    @Test
    fun editorReturningTrueWithoutDeletingStopsImmediatelyForBeforeWithCursorPosition() {
        val initial = "読み取り専用テキスト"
        val conn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeCursorPosition = true,
            ignoreDeleteReturnTrue = true
        )
        val controller = FullDeleteController(chunkSize = 5, maxChunks = 50)

        val allRes = controller.deleteAllBefore(conn)
        assertEquals(1, conn.deleteCallCount)
        assertTrue(allRes.stalled)
        assertEquals("", allRes.deletedText)
        assertFalse(allRes.shouldStrongVibrate)
        assertFalse(controller.hasUndoEntry())
        assertEquals(initial, conn.text)

        conn.deleteCallCount = 0
        val shortRes = controller.deleteShortBefore(conn)
        assertEquals(1, conn.deleteCallCount)
        assertTrue(shortRes.stalled)
        assertEquals("", shortRes.deletedText)
        assertFalse(controller.hasUndoEntry())
    }

    @Test
    fun editorReturningTrueWithoutDeletingRecordsOnlyOnceWithoutCursorPositionOrAfterCursor() {
        val initial = "固定の文章ABCDEF"
        val beforeConn = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeCursorPosition = false,
            ignoreDeleteReturnTrue = true
        )
        val beforeController = FullDeleteController(chunkSize = 5, maxChunks = 50)

        val beforeRes = beforeController.deleteAllBefore(beforeConn)
        assertEquals(1, beforeConn.deleteCallCount)
        assertTrue(beforeRes.stalled)
        assertEquals("BCDEF", beforeRes.deletedText)
        assertTrue(beforeController.hasUndoEntry())
        // Undo inserts only 1 chunk (5 chars), never 50x
        val undoBefore = beforeController.undoLastDelete(beforeConn)
        assertEquals("BCDEF", undoBefore?.text)

        val afterConn = FakeEditorConnection(
            initialText = initial,
            initialCursor = 0,
            exposeCursorPosition = true,
            ignoreDeleteReturnTrue = true
        )
        val afterController = FullDeleteController(chunkSize = 5, maxChunks = 50)

        val afterRes = afterController.deleteAllAfter(afterConn)
        assertEquals(1, afterConn.deleteCallCount)
        assertTrue(afterRes.stalled)
        assertEquals("固定の文章", afterRes.deletedText)
        assertTrue(afterController.hasUndoEntry())
        val undoAfter = afterController.undoLastDelete(afterConn)
        assertEquals("固定の文章", undoAfter?.text)
    }

    @Test
    fun fixedLeadingPrefixCannotBeDeletedWithAndWithoutCursorPosition() {
        val prefix = "FIXED:"
        val body = buildNonRepeatingText(1200, "M")
        val initial = prefix + body

        // Case 1: cursor position available
        val connWithPos = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeCursorPosition = true,
            maxBeforeCursorChars = 1000,
            protectedPrefixLength = prefix.length
        )
        val ctrlWithPos = FullDeleteController(chunkSize = 1000, maxChunks = 20)
        val resWithPos = ctrlWithPos.deleteAllBefore(connWithPos)
        assertTrue(resWithPos.stalled)
        assertEquals(body, resWithPos.deletedText)
        assertEquals(prefix, connWithPos.text)
        assertEquals(prefix.length, connWithPos.cursor)

        ctrlWithPos.undoLastDelete(connWithPos)
        assertEquals(initial, connWithPos.text)
        assertEquals(initial.length, connWithPos.cursor)

        // Calling again when only fixed prefix remains records nothing and aborts on first attempt
        connWithPos.text = prefix
        connWithPos.cursor = prefix.length
        connWithPos.deleteCallCount = 0
        val emptyRes = ctrlWithPos.deleteAllBefore(connWithPos)
        assertEquals(1, connWithPos.deleteCallCount)
        assertTrue(emptyRes.stalled)
        assertEquals("", emptyRes.deletedText)
        assertFalse(ctrlWithPos.hasUndoEntry())

        // Case 2: cursor position unavailable (fallback to surrounding text diff)
        val connNoPos = FakeEditorConnection(
            initialText = initial,
            initialCursor = initial.length,
            exposeCursorPosition = false,
            maxBeforeCursorChars = 1000,
            protectedPrefixLength = prefix.length
        )
        val ctrlNoPos = FullDeleteController(chunkSize = 1000, maxChunks = 20)
        val resNoPos = ctrlNoPos.deleteAllBefore(connNoPos)
        assertTrue(resNoPos.stalled)
        assertEquals(body, resNoPos.deletedText)
        assertEquals(prefix, connNoPos.text)
        assertEquals(prefix.length, connNoPos.cursor)

        ctrlNoPos.undoLastDelete(connNoPos)
        assertEquals(initial, connNoPos.text)
        assertEquals(initial.length, connNoPos.cursor)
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

    @Test
    fun deleteAllAfterAndUndoWithTripleNewlinesAroundChunkBoundary() {
        val before = "HEAD:"
        val after = buildNonRepeatingText(1997, "A") + "\n\n\n" + "\n\n\n" + buildNonRepeatingText(500, "Z")
        val full = before + after
        val conn = FakeEditorConnection(
            initialText = full,
            initialCursor = before.length,
            exposeCursorPosition = false
        )
        val controller = FullDeleteController()

        val res = controller.deleteAllAfter(conn)
        assertFalse(res.stalled)
        assertFalse(res.truncatedByLimit)
        assertEquals(after, res.deletedText)
        assertEquals(before, conn.text)
        assertEquals(before.length, conn.cursor)
        assertTrue(res.shouldStrongVibrate)
        assertTrue(controller.hasUndoEntry())

        val undo = controller.undoLastDelete(conn)
        assertNotNull(undo)
        assertEquals(after, undo?.text)
        assertEquals(full, conn.text)
        assertEquals(before.length, conn.cursor)
    }
}
