package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

data class CommitUndoEntry(
    val reading: String,
    val committedText: String,
    val rawRomaji: String = ""
)

/**
 * Pure Kotlin state machine for post-commit "確定取消 / 変換戻す" (KazumaProject Undo Conversion):
 * Right after committing a conversion candidate, allows restoring the committed surface back to
 * its editable composing kana reading only when the editor text before the cursor still ends
 * with that committed surface.
 */
class CommitUndoCoordinator {
    private var lastEntry: CommitUndoEntry? = null

    fun hasPendingEntry(): Boolean = lastEntry != null

    fun peekEntry(): CommitUndoEntry? = lastEntry

    fun recordCommit(
        reading: String,
        committedText: String,
        rawRomaji: String = ""
    ) {
        if (reading.isEmpty() || committedText.isEmpty()) {
            lastEntry = null
            return
        }
        lastEntry = CommitUndoEntry(
            reading = reading,
            committedText = committedText,
            rawRomaji = rawRomaji
        )
    }

    fun clear() {
        lastEntry = null
    }

    fun canRestore(textBeforeCursor: String?): Boolean {
        val entry = lastEntry ?: return false
        return textBeforeCursor == null || textBeforeCursor.endsWith(entry.committedText)
    }

    fun consumeIfRestorable(textBeforeCursor: String?): CommitUndoEntry? {
        val entry = lastEntry ?: return null
        if (textBeforeCursor != null && !textBeforeCursor.endsWith(entry.committedText)) {
            lastEntry = null
            return null
        }
        lastEntry = null
        return entry
    }
}
