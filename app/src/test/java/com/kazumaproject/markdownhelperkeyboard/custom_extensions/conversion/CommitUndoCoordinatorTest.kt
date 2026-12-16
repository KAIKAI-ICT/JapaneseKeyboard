package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommitUndoCoordinatorTest {

    @Test
    fun recordsAndRestoresMatchingTrailingCommittedText() {
        val coord = CommitUndoCoordinator()
        coord.recordCommit(reading = "きょう", committedText = "今日", rawRomaji = "kyou")
        assertTrue(coord.hasPendingEntry())
        assertTrue(coord.canRestore("明日は今日"))
        assertFalse(coord.canRestore("明日は明日"))

        val entry = coord.consumeIfRestorable("明日は今日")
        assertEquals("きょう", entry?.reading)
        assertEquals("今日", entry?.committedText)
        assertEquals("kyou", entry?.rawRomaji)
        assertFalse(coord.hasPendingEntry())
    }

    @Test
    fun mismatchClearsPendingEntryWithoutDeletingForeignText() {
        val coord = CommitUndoCoordinator()
        coord.recordCommit(reading = "すみれ", committedText = "菫")
        assertNull(coord.consumeIfRestorable("別の場所"))
        assertFalse(coord.hasPendingEntry())
    }

    @Test
    fun blankReadingOrCommitIsIgnored() {
        val coord = CommitUndoCoordinator()
        coord.recordCommit("", "今日")
        assertFalse(coord.hasPendingEntry())
        coord.recordCommit("きょう", "")
        assertFalse(coord.hasPendingEntry())
    }
}
