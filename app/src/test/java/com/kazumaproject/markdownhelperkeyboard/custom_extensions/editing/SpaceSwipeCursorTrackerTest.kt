package com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpaceSwipeCursorTrackerTest {

    @Test
    fun emitsDiscreteStepsAndReversesCleanlyWithoutTriggeringTap() {
        val tracker = SpaceSwipeCursorTracker(stepThresholdPx = 20f, activationThresholdPx = 24f)
        tracker.onDown()

        assertEquals(0, tracker.onMove(dx = 12f, dy = 2f, enabled = true, composingEmpty = true))
        assertFalse(tracker.isActive)

        assertEquals(1, tracker.onMove(dx = 26f, dy = 2f, enabled = true, composingEmpty = true))
        assertTrue(tracker.isActive)

        assertEquals(1, tracker.onMove(dx = 48f, dy = 2f, enabled = true, composingEmpty = true))
        // Reverse direction by moving left more than one step (from 46 -> 22 => -24px)
        assertEquals(-1, tracker.onMove(dx = 22f, dy = 2f, enabled = true, composingEmpty = true))
        assertEquals(-1, tracker.onMove(dx = 0f, dy = 2f, enabled = true, composingEmpty = true))

        assertTrue(tracker.onUp())
        assertFalse(tracker.isActive)
    }

    @Test
    fun doesNotActivateWhenComposingNonEmptyOrVerticalDrag() {
        val tracker = SpaceSwipeCursorTracker(stepThresholdPx = 20f, activationThresholdPx = 24f)
        tracker.onDown()
        assertEquals(0, tracker.onMove(dx = 40f, dy = 0f, enabled = true, composingEmpty = false))
        assertFalse(tracker.isActive)

        tracker.onDown()
        assertEquals(0, tracker.onMove(dx = 26f, dy = 35f, enabled = true, composingEmpty = true))
        assertFalse(tracker.isActive)
        assertFalse(tracker.onUp())
    }
}
