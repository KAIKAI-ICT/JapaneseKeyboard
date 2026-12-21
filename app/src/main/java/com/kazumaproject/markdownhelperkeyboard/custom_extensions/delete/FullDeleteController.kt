package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

enum class DeleteDirection {
    BEFORE_CURSOR,
    AFTER_CURSOR
}

sealed interface EditHistoryEntry {
    data class DeleteCommittedText(
        val text: String,
        val direction: DeleteDirection
    ) : EditHistoryEntry
}

interface EditorTextConnection {
    fun beginBatchEdit()
    fun endBatchEdit()
    fun getTextBeforeCursor(maxChars: Int): String
    fun getTextAfterCursor(maxChars: Int): String
    fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean
    fun commitText(text: String, newCursorPosition: Int)
    fun getDocumentLength(): Int? = null
    fun getCursorPosition(): Int? = null
    fun performSelectAll(): Boolean = false
    fun performCopy(): Boolean = false
    fun performCut(): Boolean = false
    fun performPaste(): Boolean = false
    fun stepCursor(
        deltaHorizontal: Int = 0,
        deltaLines: Int = 0,
        toStart: Boolean = false,
        toEnd: Boolean = false,
        extendSelection: Boolean = false
    ): Boolean = false
}

data class DeleteExecutionResult(
    val deletedText: String,
    val truncatedByLimit: Boolean = false,
    val stalled: Boolean = false,
    val shouldStrongVibrate: Boolean = false
) {
    val deletedCount: Int get() = deletedText.length
    val truncatedOrStalled: Boolean get() = truncatedByLimit || stalled
}

/**
 * Pure Kotlin controller handling:
 * - Short flick left/up word/symbol deletion with exact Undo recording
 * - Long flick left/up chunked full deletion across newlines with stall/limit safety
 * - Down flick Undo restoration preserving exact cursor placement
 */
class FullDeleteController(
    private val chunkSize: Int = DEFAULT_CHUNK_SIZE,
    private val maxChunks: Int = DEFAULT_MAX_CHUNKS
) {
    private val editHistory = ArrayDeque<EditHistoryEntry>()

    fun hasUndoEntry(): Boolean = editHistory.isNotEmpty()

    fun peekUndoEntry(): EditHistoryEntry? = editHistory.lastOrNull()

    fun clearEditHistory() {
        editHistory.clear()
    }

    fun pushEditHistoryEntry(entry: EditHistoryEntry) {
        if (entry is EditHistoryEntry.DeleteCommittedText && entry.text.isEmpty()) return
        if (editHistory.size >= MAX_UNDO_HISTORY) {
            editHistory.removeFirst()
        }
        editHistory.addLast(entry)
    }

    fun deleteShortBefore(
        conn: EditorTextConnection,
        recordUndo: Boolean = true
    ): DeleteExecutionResult {
        conn.beginBatchEdit()
        try {
            val window = conn.getTextBeforeCursor(WORD_LOOKAHEAD_CHARS)
            if (window.isEmpty()) {
                return DeleteExecutionResult(deletedText = "", shouldStrongVibrate = false)
            }
            val targetLen = computeShortDeleteBeforeLength(window)
            if (targetLen <= 0) {
                return DeleteExecutionResult(deletedText = "", shouldStrongVibrate = false)
            }
            val expected = window.takeLast(targetLen)
            val cursorBefore = conn.getCursorPosition()
            val ok = conn.deleteSurroundingText(targetLen, 0)
            val cursorAfter = if (cursorBefore != null) conn.getCursorPosition() else null

            val verified = resolveActualDeletedBefore(
                conn = conn,
                expected = expected,
                probeBefore = window,
                ok = ok,
                cursorBefore = cursorBefore,
                cursorAfter = cursorAfter
            )
            if (recordUndo && verified.deletedText.isNotEmpty()) {
                pushEditHistoryEntry(
                    EditHistoryEntry.DeleteCommittedText(verified.deletedText, DeleteDirection.BEFORE_CURSOR)
                )
            }
            return DeleteExecutionResult(
                deletedText = verified.deletedText,
                stalled = verified.stalled || !ok,
                shouldStrongVibrate = false
            )
        } finally {
            conn.endBatchEdit()
        }
    }

    fun deleteShortAfter(
        conn: EditorTextConnection,
        recordUndo: Boolean = true
    ): DeleteExecutionResult {
        conn.beginBatchEdit()
        try {
            val window = conn.getTextAfterCursor(WORD_LOOKAHEAD_CHARS)
            if (window.isEmpty()) {
                return DeleteExecutionResult(deletedText = "", shouldStrongVibrate = false)
            }
            val targetLen = computeShortDeleteAfterLength(window)
            if (targetLen <= 0) {
                return DeleteExecutionResult(deletedText = "", shouldStrongVibrate = false)
            }
            val expected = window.take(targetLen)
            val ok = conn.deleteSurroundingText(0, targetLen)

            val verified = resolveActualDeletedAfter(
                conn = conn,
                expected = expected,
                probeAfter = window,
                ok = ok
            )
            if (recordUndo && verified.deletedText.isNotEmpty()) {
                pushEditHistoryEntry(
                    EditHistoryEntry.DeleteCommittedText(verified.deletedText, DeleteDirection.AFTER_CURSOR)
                )
            }
            return DeleteExecutionResult(
                deletedText = verified.deletedText,
                stalled = verified.stalled || !ok,
                shouldStrongVibrate = false
            )
        } finally {
            conn.endBatchEdit()
        }
    }

    fun deleteAllBefore(
        conn: EditorTextConnection,
        recordUndo: Boolean = true
    ): DeleteExecutionResult {
        val deletedChunks = ArrayDeque<String>()
        var stalled = false
        var truncatedByLimit = false

        conn.beginBatchEdit()
        try {
            for (chunkIndex in 0 until maxChunks) {
                val probe = conn.getTextBeforeCursor(chunkSize + 1)
                if (probe.isEmpty()) break

                val chunk = if (probe.length > chunkSize) probe.takeLast(chunkSize) else probe
                val reqLen = chunk.length
                val cursorBefore = conn.getCursorPosition()
                val ok = conn.deleteSurroundingText(reqLen, 0)
                val cursorAfter = if (cursorBefore != null) conn.getCursorPosition() else null

                val verified = resolveActualDeletedBefore(
                    conn = conn,
                    expected = chunk,
                    probeBefore = probe,
                    ok = ok,
                    cursorBefore = cursorBefore,
                    cursorAfter = cursorAfter
                )
                if (verified.deletedText.isNotEmpty()) {
                    deletedChunks.addFirst(verified.deletedText)
                }
                if (!ok || verified.stalled || verified.deletedText.length < reqLen) {
                    stalled = true
                    break
                }
                if (chunkIndex == maxChunks - 1 && conn.getTextBeforeCursor(1).isNotEmpty()) {
                    truncatedByLimit = true
                }
            }
        } finally {
            conn.endBatchEdit()
        }

        val combined = deletedChunks.joinToString(separator = "")
        if (recordUndo && combined.isNotEmpty()) {
            pushEditHistoryEntry(
                EditHistoryEntry.DeleteCommittedText(combined, DeleteDirection.BEFORE_CURSOR)
            )
        }
        return DeleteExecutionResult(
            deletedText = combined,
            truncatedByLimit = truncatedByLimit,
            stalled = stalled,
            shouldStrongVibrate = combined.isNotEmpty()
        )
    }

    fun deleteAllAfter(
        conn: EditorTextConnection,
        recordUndo: Boolean = true
    ): DeleteExecutionResult {
        val deletedChunks = ArrayDeque<String>()
        var stalled = false
        var truncatedByLimit = false

        conn.beginBatchEdit()
        try {
            for (chunkIndex in 0 until maxChunks) {
                val probe = conn.getTextAfterCursor(chunkSize + 1)
                if (probe.isEmpty()) break

                val chunk = if (probe.length > chunkSize) probe.take(chunkSize) else probe
                val reqLen = chunk.length
                val ok = conn.deleteSurroundingText(0, reqLen)

                val verified = resolveActualDeletedAfter(
                    conn = conn,
                    expected = chunk,
                    probeAfter = probe,
                    ok = ok
                )
                if (verified.deletedText.isNotEmpty()) {
                    deletedChunks.addLast(verified.deletedText)
                }
                if (!ok || verified.stalled || verified.deletedText.length < reqLen) {
                    stalled = true
                    break
                }
                if (chunkIndex == maxChunks - 1 && conn.getTextAfterCursor(1).isNotEmpty()) {
                    truncatedByLimit = true
                }
            }
        } finally {
            conn.endBatchEdit()
        }

        val combined = deletedChunks.joinToString(separator = "")
        if (recordUndo && combined.isNotEmpty()) {
            pushEditHistoryEntry(
                EditHistoryEntry.DeleteCommittedText(combined, DeleteDirection.AFTER_CURSOR)
            )
        }
        return DeleteExecutionResult(
            deletedText = combined,
            truncatedByLimit = truncatedByLimit,
            stalled = stalled,
            shouldStrongVibrate = combined.isNotEmpty()
        )
    }

    fun undoLastDelete(conn: EditorTextConnection): EditHistoryEntry.DeleteCommittedText? {
        val entry = editHistory.removeLastOrNull() as? EditHistoryEntry.DeleteCommittedText ?: return null
        if (entry.text.isEmpty()) return null

        conn.beginBatchEdit()
        try {
            val parts = entry.text.chunked(chunkSize)
            when (entry.direction) {
                DeleteDirection.BEFORE_CURSOR -> {
                    for (part in parts) {
                        conn.commitText(part, 1)
                    }
                }
                DeleteDirection.AFTER_CURSOR -> {
                    for (i in parts.indices.reversed()) {
                        conn.commitText(parts[i], 0)
                    }
                }
            }
        } finally {
            conn.endBatchEdit()
        }
        return entry
    }

    private data class VerifiedDelete(
        val deletedText: String,
        val stalled: Boolean
    )

    private fun resolveActualDeletedBefore(
        conn: EditorTextConnection,
        expected: String,
        probeBefore: String,
        ok: Boolean,
        cursorBefore: Int?,
        cursorAfter: Int?
    ): VerifiedDelete {
        val reqLen = expected.length
        if (cursorBefore != null && cursorAfter != null) {
            val actualLen = (cursorBefore - cursorAfter).coerceIn(0, reqLen)
            return VerifiedDelete(
                deletedText = if (actualLen == 0) "" else expected.takeLast(actualLen),
                stalled = actualLen < reqLen
            )
        }

        val remaining = conn.getTextBeforeCursor(probeBefore.length)
        if (remaining == probeBefore) {
            return if (ok) {
                VerifiedDelete(deletedText = expected, stalled = true)
            } else {
                VerifiedDelete(deletedText = "", stalled = true)
            }
        }
        if (remaining.isEmpty()) {
            return VerifiedDelete(deletedText = expected, stalled = false)
        }
        if (probeBefore.startsWith(remaining)) {
            val actualLen = (probeBefore.length - remaining.length).coerceIn(0, reqLen)
            return VerifiedDelete(
                deletedText = if (actualLen == 0) "" else expected.takeLast(actualLen),
                stalled = actualLen < reqLen
            )
        }
        val prefixLen = probeBefore.length - reqLen
        val overlap = computeOverlapSuffixPrefix(remaining, probeBefore)
        val effectiveOverlap = if (prefixLen > 0) {
            overlap.coerceAtLeast(prefixLen)
        } else if (overlap > 1) {
            overlap
        } else {
            0
        }
        val actualLen = (probeBefore.length - effectiveOverlap).coerceIn(0, reqLen)
        return VerifiedDelete(
            deletedText = if (actualLen == 0) "" else expected.takeLast(actualLen),
            stalled = actualLen < reqLen
        )
    }

    private fun resolveActualDeletedAfter(
        conn: EditorTextConnection,
        expected: String,
        probeAfter: String,
        ok: Boolean
    ): VerifiedDelete {
        val reqLen = expected.length
        val remaining = conn.getTextAfterCursor(probeAfter.length)
        if (remaining == probeAfter) {
            return if (ok) {
                VerifiedDelete(deletedText = expected, stalled = true)
            } else {
                VerifiedDelete(deletedText = "", stalled = true)
            }
        }
        if (remaining.isEmpty()) {
            return VerifiedDelete(deletedText = expected, stalled = false)
        }
        if (probeAfter.endsWith(remaining)) {
            val actualLen = (probeAfter.length - remaining.length).coerceIn(0, reqLen)
            return VerifiedDelete(
                deletedText = if (actualLen == 0) "" else expected.take(actualLen),
                stalled = actualLen < reqLen
            )
        }
        val suffixLen = probeAfter.length - reqLen
        val overlap = computeOverlapSuffixPrefix(probeAfter, remaining)
        val effectiveOverlap = if (suffixLen > 0) {
            overlap.coerceAtLeast(suffixLen)
        } else if (overlap > 1) {
            overlap
        } else {
            0
        }
        val actualLen = (probeAfter.length - effectiveOverlap).coerceIn(0, reqLen)
        return VerifiedDelete(
            deletedText = if (actualLen == 0) "" else expected.take(actualLen),
            stalled = actualLen < reqLen
        )
    }

    private fun computeOverlapSuffixPrefix(left: String, right: String): Int {
        val maxOverlap = minOf(left.length, right.length)
        for (len in maxOverlap downTo 1) {
            if (left.regionMatches(left.length - len, right, 0, len)) {
                return len
            }
        }
        return 0
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE = 2000
        const val DEFAULT_MAX_CHUNKS = 50
        private const val WORD_LOOKAHEAD_CHARS = 256
        private const val MAX_UNDO_HISTORY = 50

        fun computeShortDeleteBeforeLength(beforeText: String): Int {
            if (beforeText.isEmpty()) return 0
            var idx = beforeText.length
            val lastCp = Character.codePointBefore(beforeText, idx)
            val lastCount = Character.charCount(lastCp)
            if (!isWordCodePoint(lastCp)) {
                return lastCount
            }
            idx -= lastCount
            while (idx > 0) {
                val prevCp = Character.codePointBefore(beforeText, idx)
                if (!isWordCodePoint(prevCp)) break
                idx -= Character.charCount(prevCp)
            }
            return beforeText.length - idx
        }

        fun computeShortDeleteAfterLength(afterText: String): Int {
            if (afterText.isEmpty()) return 0
            val firstCp = Character.codePointAt(afterText, 0)
            val firstCount = Character.charCount(firstCp)
            if (!isWordCodePoint(firstCp)) {
                return firstCount
            }
            var idx = firstCount
            while (idx < afterText.length) {
                val nextCp = Character.codePointAt(afterText, idx)
                if (!isWordCodePoint(nextCp)) break
                idx += Character.charCount(nextCp)
            }
            return idx
        }

        private fun isWordCodePoint(cp: Int): Boolean {
            if (cp == 'ー'.code || cp == '_'.code) return true
            return Character.isLetterOrDigit(cp)
        }
    }
}
