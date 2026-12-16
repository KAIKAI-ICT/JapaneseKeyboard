package com.kazumaproject.markdownhelperkeyboard.custom_extensions.position

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardPositionSpecTest {

    @Test
    fun clampsOutOfRangeAndNaNValuesSafely() {
        assertEquals(0f, KeyboardPositionSpec.clampBottomOffsetDp(-12f), 0.001f)
        assertEquals(80f, KeyboardPositionSpec.clampBottomOffsetDp(120f), 0.001f)
        assertEquals(
            KeyboardPositionSpec.DEFAULT_BOTTOM_OFFSET_DP,
            KeyboardPositionSpec.clampBottomOffsetDp(Float.NaN),
            0.001f
        )

        assertEquals(0f, KeyboardPositionSpec.clampSideMarginDp(-5f), 0.001f)
        assertEquals(40f, KeyboardPositionSpec.clampSideMarginDp(99f), 0.001f)
        assertEquals(
            KeyboardPositionSpec.DEFAULT_SIDE_MARGIN_DP,
            KeyboardPositionSpec.clampSideMarginDp(Float.NaN),
            0.001f
        )
    }

    @Test
    fun resolvesHorizontalAlignmentAndBottomOffsetInsets() {
        val center = KeyboardPositionSpec.resolveInsets(
            bottomOffsetDp = 24f,
            sideMarginDp = 16f,
            alignment = KeyboardHorizontalAlignment.CENTER
        )
        assertEquals(8f, center.startDp, 0.001f)
        assertEquals(8f, center.endDp, 0.001f)
        assertEquals(24f, center.bottomDp, 0.001f)

        val left = KeyboardPositionSpec.resolveInsets(
            bottomOffsetDp = 30f,
            sideMarginDp = 20f,
            alignment = KeyboardHorizontalAlignment.LEFT
        )
        assertEquals(0f, left.startDp, 0.001f)
        assertEquals(20f, left.endDp, 0.001f)
        assertEquals(30f, left.bottomDp, 0.001f)

        val right = KeyboardPositionSpec.resolveInsets(
            bottomOffsetDp = 12f,
            sideMarginDp = 20f,
            alignment = KeyboardHorizontalAlignment.RIGHT
        )
        assertEquals(20f, right.startDp, 0.001f)
        assertEquals(0f, right.endDp, 0.001f)
        assertEquals(12f, right.bottomDp, 0.001f)
    }

    @Test
    fun oneHandedModeCyclesFlipsAndReservesSideGutter() {
        assertEquals(OneHandedMode.RIGHT, OneHandedMode.OFF.nextCycled())
        assertEquals(OneHandedMode.LEFT, OneHandedMode.RIGHT.nextCycled())
        assertEquals(OneHandedMode.OFF, OneHandedMode.LEFT.nextCycled())
        assertEquals(OneHandedMode.LEFT, OneHandedMode.RIGHT.flipped())
        assertEquals(OneHandedMode.RIGHT, OneHandedMode.LEFT.flipped())

        val off = KeyboardPositionSpec.resolveWithOneHanded(16f, 0f, KeyboardHorizontalAlignment.CENTER, OneHandedMode.OFF)
        assertFalse(off.isOneHanded)
        assertEquals(0f, off.gutterWidthDp, 0.001f)

        val right = KeyboardPositionSpec.resolveWithOneHanded(20f, 8f, KeyboardHorizontalAlignment.CENTER, OneHandedMode.RIGHT)
        assertTrue(right.isOneHanded)
        assertEquals(KeyboardPositionSpec.ONE_HANDED_GUTTER_DP, right.gutterWidthDp, 0.001f)
        assertEquals(20f, right.outerInsets.bottomDp, 0.001f)
    }
}
