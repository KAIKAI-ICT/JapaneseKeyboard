package com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchRolloverResolverTest {

    @Test
    fun newKeyDownCommitsOnlyHeldCharacterKeysAndLeavesActionKeysAlone() {
        val active = listOf(
            TouchRolloverResolver.PointerEntry(pointerId = 1L, isCharacterKey = true),
            TouchRolloverResolver.PointerEntry(pointerId = 2L, isCharacterKey = false),
            TouchRolloverResolver.PointerEntry(pointerId = 3L, isCharacterKey = true)
        )

        // Touching another key (whether char or delete/space) rolls over only character keys
        val toCommit = TouchRolloverResolver.pointerIdsToCommitOnNewKeyDown(
            activePointers = active,
            newHitKeyPresent = true
        )
        assertEquals(listOf(1L, 3L), toCommit)
    }

    @Test
    fun actionKeyHeldAloneIsNeverRolledOver() {
        val active = listOf(
            TouchRolloverResolver.PointerEntry(pointerId = 10L, isCharacterKey = false)
        )

        val toCommit = TouchRolloverResolver.pointerIdsToCommitOnNewKeyDown(
            activePointers = active,
            newHitKeyPresent = true
        )
        assertTrue(toCommit.isEmpty())
    }

    @Test
    fun touchingEmptyGapDoesNotTriggerRollover() {
        val active = listOf(
            TouchRolloverResolver.PointerEntry(pointerId = 1L, isCharacterKey = true)
        )

        val toCommit = TouchRolloverResolver.pointerIdsToCommitOnNewKeyDown(
            activePointers = active,
            newHitKeyPresent = false
        )
        assertTrue(toCommit.isEmpty())
    }
}
