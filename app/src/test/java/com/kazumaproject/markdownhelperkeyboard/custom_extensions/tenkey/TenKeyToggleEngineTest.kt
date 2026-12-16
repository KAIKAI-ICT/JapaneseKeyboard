package com.kazumaproject.markdownhelperkeyboard.custom_extensions.tenkey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TenKeyToggleEngineTest {

    @Test
    fun repeatedTapsWithinTimeoutCycleAndWrapAround() {
        val engine = TenKeyToggleEngine(timeoutMs = 950L)
        val aRow = TenKeyToggleEngine.buildCycleSequence("あ", "い", "う", "え", "お")

        val t1 = engine.onTap("key_a", aRow, nowMs = 1000L)!!
        assertEquals(ToggleCommitAction.APPEND, t1.action)
        assertEquals("あ", t1.output)

        val t2 = engine.onTap("key_a", aRow, nowMs = 1300L)!!
        assertEquals(ToggleCommitAction.REPLACE_LAST, t2.action)
        assertEquals("い", t2.output)

        val t3 = engine.onTap("key_a", aRow, nowMs = 1600L)!!
        assertEquals(ToggleCommitAction.REPLACE_LAST, t3.action)
        assertEquals("う", t3.output)

        val t4 = engine.onTap("key_a", aRow, nowMs = 1900L)!!
        assertEquals("え", t4.output)

        val t5 = engine.onTap("key_a", aRow, nowMs = 2200L)!!
        assertEquals("お", t5.output)

        val t6 = engine.onTap("key_a", aRow, nowMs = 2500L)!!
        assertEquals(ToggleCommitAction.REPLACE_LAST, t6.action)
        assertEquals("あ", t6.output)
    }

    @Test
    fun differentKeyOrTimeoutStartsFreshAppend() {
        val engine = TenKeyToggleEngine(timeoutMs = 900L)
        val aRow = listOf("あ", "い", "う", "え", "お")
        val kaRow = listOf("か", "き", "く", "け", "こ")

        engine.onTap("key_a", aRow, nowMs = 1000L)
        val ka = engine.onTap("key_ka", kaRow, nowMs = 1200L)!!
        assertEquals(ToggleCommitAction.APPEND, ka.action)
        assertEquals("か", ka.output)

        // Timeout elapsed -> appends instead of replacing
        val timedOut = engine.onTap("key_ka", kaRow, nowMs = 2500L)!!
        assertEquals(ToggleCommitAction.APPEND, timedOut.action)
        assertEquals("か", timedOut.output)
    }

    @Test
    fun advanceCursorSlotCommitsPendingToggleSoSameKeyAppendsAgain() {
        val engine = TenKeyToggleEngine(timeoutMs = 950L)
        val aRow = listOf("あ", "い", "う", "え", "お")

        engine.onTap("key_a", aRow, nowMs = 1000L)
        assertTrue(engine.advanceCursorSlot())
        assertFalse(engine.advanceCursorSlot())

        val secondA = engine.onTap("key_a", aRow, nowMs = 1200L)!!
        assertEquals(ToggleCommitAction.APPEND, secondA.action)
        assertEquals("あ", secondA.output)
    }
}
