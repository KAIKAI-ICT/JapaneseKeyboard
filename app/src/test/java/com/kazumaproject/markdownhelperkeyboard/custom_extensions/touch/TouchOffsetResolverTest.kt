package com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyTwoStageDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TouchOffsetResolverTest {

    // 3x3 padded grid inside 310x310 surface (5px outer padding + 5px gaps)
    private fun paddedGridKeys(): List<KeyHitBounds<String>> = listOf(
        KeyHitBounds("あ", 5f, 5f, 100f, 100f),
        KeyHitBounds("か", 105f, 5f, 200f, 100f),
        KeyHitBounds("さ_del", 205f, 5f, 305f, 100f),
        KeyHitBounds("た", 5f, 105f, 100f, 200f),
        KeyHitBounds("な", 105f, 105f, 200f, 200f),
        KeyHitBounds("は", 205f, 105f, 305f, 200f),
        KeyHitBounds("ま", 5f, 205f, 100f, 305f),
        KeyHitBounds("や", 105f, 205f, 200f, 305f),
        KeyHitBounds("ら_enter", 205f, 205f, 305f, 305f)
    )

    // Contiguous 2x2 grid inside 200x200 surface
    private fun contiguousGridKeys(): List<KeyHitBounds<String>> = listOf(
        KeyHitBounds("A", 0f, 0f, 100f, 100f),
        KeyHitBounds("B", 100f, 0f, 200f, 100f),
        KeyHitBounds("C", 0f, 100f, 100f, 200f),
        KeyHitBounds("D", 100f, 100f, 200f, 200f)
    )

    @Test
    fun zeroDpOffsetMatchesExactKeyAndHalfOpenBoundaries() {
        val keys = contiguousGridKeys()
        assertEquals("A", TouchOffsetResolver.resolveKeyHit(50f, 50f, 0f, 0f, 200f, 200f, keys))
        assertEquals("B", TouchOffsetResolver.resolveKeyHit(100f, 50f, 0f, 0f, 200f, 200f, keys))
        assertEquals("C", TouchOffsetResolver.resolveKeyHit(50f, 100f, 0f, 0f, 200f, 200f, keys))
        assertEquals("D", TouchOffsetResolver.resolveKeyHit(100f, 100f, 0f, 0f, 200f, 200f, keys))
    }

    @Test
    fun xAndYOffsetsShiftBoundaryHitsToAdjacentKeys() {
        val keys = paddedGridKeys()
        val density = 3f

        // Tap inside right edge of "あ" (x=96), +4dp (= +12px) -> x=108 -> hits "か"
        val offsetPlusX = TouchOffsetResolver.dpToPx(4f, density)
        assertEquals(
            "か",
            TouchOffsetResolver.resolveKeyHit(96f, 50f, offsetPlusX, 0f, 310f, 310f, keys)
        )

        // Tap inside left edge of "か" (x=109), -4dp (= -12px) -> x=97 -> hits "あ"
        val offsetMinusX = TouchOffsetResolver.dpToPx(-4f, density)
        assertEquals(
            "あ",
            TouchOffsetResolver.resolveKeyHit(109f, 50f, offsetMinusX, 0f, 310f, 310f, keys)
        )

        // Tap inside bottom edge of "か" (y=96), +4dp (= +12px) -> y=108 -> hits "な"
        val offsetPlusY = TouchOffsetResolver.dpToPx(4f, density)
        assertEquals(
            "な",
            TouchOffsetResolver.resolveKeyHit(150f, 96f, 0f, offsetPlusY, 310f, 310f, keys)
        )

        // Tap inside top edge of "な" (y=109), -4dp (= -12px) -> y=97 -> hits "か"
        val offsetMinusY = TouchOffsetResolver.dpToPx(-4f, density)
        assertEquals(
            "か",
            TouchOffsetResolver.resolveKeyHit(150f, 109f, 0f, offsetMinusY, 310f, 310f, keys)
        )

        // Combined diagonal X+Y offset crosses from "あ" (96, 96) to "な" (108, 108)
        assertEquals(
            "な",
            TouchOffsetResolver.resolveKeyHit(96f, 96f, offsetPlusX, offsetPlusY, 310f, 310f, keys)
        )
    }

    @Test
    fun allFourEdgesClampWithinSurfaceAndProtectEdgeKeys() {
        val keys = paddedGridKeys()
        val maxOffsetPx = TouchOffsetResolver.dpToPx(12f, density = 3f) // 36px

        // Left edge clamp -> 0f -> protects "あ"
        val leftAdjusted = TouchOffsetResolver.adjustHitPoint(10f, 50f, -maxOffsetPx, 0f, 310f, 310f)
        assertEquals(0f, leftAdjusted.x, 0.001f)
        assertEquals("あ", TouchOffsetResolver.resolveKeyHit(10f, 50f, -maxOffsetPx, 0f, 310f, 310f, keys))

        // Right edge clamp -> 310f -> protects "さ_del"
        val rightAdjusted = TouchOffsetResolver.adjustHitPoint(298f, 50f, maxOffsetPx, 0f, 310f, 310f)
        assertEquals(310f, rightAdjusted.x, 0.001f)
        assertEquals("さ_del", TouchOffsetResolver.resolveKeyHit(298f, 50f, maxOffsetPx, 0f, 310f, 310f, keys))

        // Top edge clamp -> 0f -> protects "か"
        val topAdjusted = TouchOffsetResolver.adjustHitPoint(150f, 10f, 0f, -maxOffsetPx, 310f, 310f)
        assertEquals(0f, topAdjusted.y, 0.001f)
        assertEquals("か", TouchOffsetResolver.resolveKeyHit(150f, 10f, 0f, -maxOffsetPx, 310f, 310f, keys))

        // Bottom edge clamp -> 310f -> protects "や"
        val bottomAdjusted = TouchOffsetResolver.adjustHitPoint(150f, 298f, 0f, maxOffsetPx, 310f, 310f)
        assertEquals(310f, bottomAdjusted.y, 0.001f)
        assertEquals("や", TouchOffsetResolver.resolveKeyHit(150f, 298f, 0f, maxOffsetPx, 310f, 310f, keys))

        // Bottom-right corner clamp -> protects "ら_enter"
        assertEquals("ら_enter", TouchOffsetResolver.resolveKeyHit(300f, 300f, maxOffsetPx, maxOffsetPx, 310f, 310f, keys))

        // Empty surface keys returns null safely
        assertNull(TouchOffsetResolver.resolveKeyHit(50f, 50f, 0f, 0f, 310f, 310f, emptyList<KeyHitBounds<String>>()))
    }

    @Test
    fun offsetDpClampingEnforcesRangeAndHandlesNaN() {
        assertEquals(-12f, TouchOffsetResolver.clampOffsetDp(-25f), 0.001f)
        assertEquals(12f, TouchOffsetResolver.clampOffsetDp(18f), 0.001f)
        assertEquals(0f, TouchOffsetResolver.clampOffsetDp(Float.NaN), 0.001f)
        assertEquals(5.5f, TouchOffsetResolver.clampOffsetDp(5.5f), 0.001f)
    }

    @Test
    fun flickDisplacementAndTwoStageDeleteThresholdsAreCompletelyIsolatedFromTouchOffset() {
        val keys = paddedGridKeys()
        val density = 3f
        val offsetXPx = TouchOffsetResolver.dpToPx(12f, density) // +36px
        val offsetYPx = TouchOffsetResolver.dpToPx(-12f, density) // -36px

        // Raw tap at boundary of "か" (195, 25) shifts to "さ_del" because of +36px X offset
        val rawDownX = 195f
        val rawDownY = 25f
        val hitKey = TouchOffsetResolver.resolveKeyHit(rawDownX, rawDownY, offsetXPx, offsetYPx, 310f, 310f, keys)
        assertEquals("さ_del", hitKey)

        // Compare DeleteKeyTwoStageDetector behavior with identical raw drag
        val (shortPx, longPx) = DeleteKeyTwoStageDetector.computeThresholdsPx(
            flickSensitivityDp = 30f,
            extraDp = 48f,
            density = density
        )
        val detector = DeleteKeyTwoStageDetector(exitHysteresisPx = 12f * density)

        // Drag left just past short threshold: delta is computed from rawDown (never offsetXPx/clamping)
        detector.onDown()
        val shortDelta = TouchOffsetResolver.computeFlickDelta(
            rawDownX = rawDownX,
            rawDownY = rawDownY,
            rawCurrentX = rawDownX - (shortPx + 1f),
            rawCurrentY = rawDownY
        )
        assertEquals(-(shortPx + 1f), shortDelta.x, 0.001f)
        assertEquals(0f, shortDelta.y, 0.001f)
        assertEquals(
            DeleteKeyFlickStage.SHORT_LEFT,
            detector.onUp(shortDelta.x, shortDelta.y, shortPx, longPx)
        )

        // Drag left 1px short of long threshold -> still SHORT_LEFT (offset did NOT push it into LONG_LEFT)
        detector.onDown()
        val nearLongDelta = TouchOffsetResolver.computeFlickDelta(
            rawDownX = rawDownX,
            rawDownY = rawDownY,
            rawCurrentX = rawDownX - (longPx - 1f),
            rawCurrentY = rawDownY
        )
        assertEquals(
            DeleteKeyFlickStage.SHORT_LEFT,
            detector.onMove(nearLongDelta.x, nearLongDelta.y, shortPx, longPx).stage
        )

        // Drag left to exact long threshold -> enters LONG_LEFT
        val longDelta = TouchOffsetResolver.computeFlickDelta(
            rawDownX = rawDownX,
            rawDownY = rawDownY,
            rawCurrentX = rawDownX - longPx,
            rawCurrentY = rawDownY
        )
        val moveLong = detector.onMove(longDelta.x, longDelta.y, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, moveLong.stage)
        assertEquals(true, moveLong.enteredLongStage)
        assertEquals(
            DeleteKeyFlickStage.LONG_LEFT,
            detector.onUp(longDelta.x, longDelta.y, shortPx, longPx)
        )
    }
}
