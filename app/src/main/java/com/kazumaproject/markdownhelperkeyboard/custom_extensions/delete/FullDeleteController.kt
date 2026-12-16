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

    fun deleteShortBefore(conn: EditorTextConnection): DeleteExecutionResult {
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
            val docBefore = conn.getDocumentLength()
            val ok = conn.deleteSurroundingText(targetLen, 0)
            val docAfter = conn.getDocumentLength()

            val actualDeleted = resolveActualDeletedBefore(
                conn = conn,
                expected = expected,
                probeBefore = window,
                ok = ok,
                docBefore = docBefore,
                docAfter = docAfter
            )
            if (actualDeleted.isNotEmpty()) {
                pushEditHistoryEntry(
                    EditHistoryEntry.DeleteCommittedText(actualDeleted, DeleteDirection.BEFORE_CURSOR)
                )
            }
            return DeleteExecutionResult(
                deletedText = actualDeleted,
                stalled = actualDeleted.length < targetLen,
                shouldStrongVibrate = false
            )
        } finally {
            conn.endBatchEdit()
        }
    }

    fun deleteShortAfter(conn: EditorTextConnection): DeleteExecutionResult {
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
            val docBefore = conn.getDocumentLength()
            val ok = conn.deleteSurroundingText(0, targetLen)
            val docAfter = conn.getDocumentLength()

            val actualDeleted = resolveActualDeletedAfter(
                conn = conn,
                expected = expected,
                probeBefore = window,
                ok = ok,
                docBefore = docBefore,
                docAfter = docAfter
            )
            if (actualDeleted.isNotEmpty()) {
                pushEditHistoryEntry(
                    EditHistoryEntry.DeleteCommittedText(actualDeleted, DeleteDirection.AFTER_CURSOR)
                )
            }
            return DeleteExecutionResult(
                deletedText = actualDeleted,
                stalled = actualDeleted.length < targetLen,
                shouldStrongVibrate = false
            )
        } finally {
            conn.endBatchEdit()
        }
    }

    fun deleteAllBefore(conn: EditorTextConnection): DeleteExecutionResult {
        val deletedChunks = ArrayDeque<String>()
        var stalled = false
        var truncatedByLimit = false

        conn.beginBatchEdit()
        try {
            for (chunkIndex in 0 until maxChunks) {
                val docBefore = conn.getDocumentLength()
                val probe = conn.getTextBeforeCursor(chunkSize + 1)
                if (probe.isEmpty()) break

                val chunk = if (probe.length > chunkSize) probe.takeLast(chunkSize) else probe
                val reqLen = chunk.length
                val ok = conn.deleteSurroundingText(reqLen, 0)
                val docAfter = conn.getDocumentLength()

                val actualDeleted = resolveActualDeletedBefore(
                    conn = conn,
                    expected = chunk,
                    probeBefore = probe,
                    ok = ok,
                    docBefore = docBefore,
                    docAfter = docAfter
                )
                if (actualDeleted.isNotEmpty()) {
                    deletedChunks.addFirst(actualDeleted)
                }
                if (!ok || actualDeleted.length < reqLen) {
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
        if (combined.isNotEmpty()) {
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

    fun deleteAllAfter(conn: EditorTextConnection): DeleteExecutionResult {
        val deletedChunks = ArrayDeque<String>()
        var stalled = false
        var truncatedByLimit = false

        conn.beginBatchEdit()
        try {
            for (chunkIndex in 0 until maxChunks) {
                val docBefore = conn.getDocumentLength()
                val probe = conn.getTextAfterCursor(chunkSize + 1)
                if (probe.isEmpty()) break

                val chunk = if (probe.length > chunkSize) probe.take(chunkSize) else probe
                val reqLen = chunk.length
                val ok = conn.deleteSurroundingText(0, reqLen)
                val docAfter = conn.getDocumentLength()

                val actualDeleted = resolveActualDeletedAfter(
                    conn = conn,
                    expected = chunk,
                    probeBefore = probe,
                    ok = ok,
                    docBefore = docBefore,
                    docAfter = docAfter
                )
                if (actualDeleted.isNotEmpty()) {
                    deletedChunks.addLast(actualDeleted)
                }
                if (!ok || actualDeleted.length < reqLen) {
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
        if (combined.isNotEmpty()) {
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

    private fun resolveActualDeletedBefore(
        conn: EditorTextConnection,
        expected: String,
        probeBefore: String,
        ok: Boolean,
        docBefore: Int?,
        docAfter: Int?
    ): String {
        val reqLen = expected.length
        if (docBefore != null && docAfter != null) {
            val actualLen = (docBefore - docAfter).coerceIn(0, reqLen)
            return if (actualLen == 0) "" else expected.takeLast(actualLen)
        }
        if (!ok) {
            if (probeBefore.length <= chunkSize) {
                val remaining = conn.getTextBeforeCursor(probeBefore.length + 1)
                val actualLen = (probeBefore.length - remaining.length).coerceIn(0, reqLen)
                return if (actualLen == 0) "" else expected.takeLast(actualLen)
            }
            return ""
        }
        if (probeBefore.length <= chunkSize) {
            val remaining = conn.getTextBeforeCursor(probeBefore.length + 1)
            val actualLen = (probeBefore.length - remaining.length).coerceIn(0, reqLen)
            return if (actualLen == 0) "" else expected.takeLast(actualLen)
        }
        return expected
    }

    private fun resolveActualDeletedAfter(
        conn: EditorTextConnection,
        expected: String,
        probeBefore: String,
        ok: Boolean,
        docBefore: Int?,
        docAfter: Int?
    ): String {
        val reqLen = expected.length
        if (docBefore != null && docAfter != null) {
            val actualLen = (docBefore - docAfter).coerceIn(0, reqLen)
            return if (actualLen == 0) "" else expected.take(actualLen)
        }
        if (!ok) {
            if (probeBefore.length <= chunkSize) {
                val remaining = conn.getTextAfterCursor(probeBefore.length + 1)
                val actualLen = (probeBefore.length - remaining.length).coerceIn(0, reqLen)
                return if (actualLen == 0) "" else expected.take(actualLen)
            }
            return ""
        }
        if (probeBefore.length <= chunkSize) {
            val remaining = conn.getTextAfterCursor(probeBefore.length + 1)
            val actualLen = (probeBefore.length - remaining.length).coerceIn(0, reqLen)
            return if (actualLen == 0) "" else expected.take(actualLen)
        }
        return expected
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
