package com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteKeyTwoStageDetectorTest {

    @Test
    fun shortFlickAndTapRegression() {
        val detector = DeleteKeyTwoStageDetector(exitHysteresisPx = 12f)
        val shortPx = 60f
        val longPx = 156f

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.TAP, detector.onUp(0f, 0f, shortPx, longPx))

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.TAP, detector.onUp(-(shortPx - 1f), 0f, shortPx, longPx))

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, detector.onUp(-shortPx, 0f, shortPx, longPx))

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.SHORT_UP, detector.onUp(0f, -shortPx, shortPx, longPx))

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.SHORT_DOWN, detector.onUp(0f, shortPx, shortPx, longPx))

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.SHORT_RIGHT, detector.onUp(shortPx, 0f, shortPx, longPx))
    }

    @Test
    fun longFlickBoundaryExactBeforeAndAtThreshold() {
        val detector = DeleteKeyTwoStageDetector(exitHysteresisPx = 12f)
        val shortPx = 60f
        val longPx = 156f

        // Left: 1px before long threshold stays SHORT_LEFT
        detector.onDown()
        val beforeLeft = detector.onMove(-(longPx - 1f), 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, beforeLeft.stage)
        assertFalse(beforeLeft.enteredLongStage)
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, detector.onUp(-(longPx - 1f), 0f, shortPx, longPx))

        // Left: exact long threshold enters LONG_LEFT with single entry pulse
        detector.onDown()
        val atLeft = detector.onMove(-longPx, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, atLeft.stage)
        assertTrue(atLeft.enteredLongStage)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, detector.onUp(-longPx, 0f, shortPx, longPx))

        // Up: 1px before long threshold stays SHORT_UP, at threshold enters LONG_UP
        detector.onDown()
        val beforeUp = detector.onMove(0f, -(longPx - 1f), shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.SHORT_UP, beforeUp.stage)
        assertFalse(beforeUp.enteredLongStage)

        val atUp = detector.onMove(0f, -longPx, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_UP, atUp.stage)
        assertTrue(atUp.enteredLongStage)
        assertEquals(DeleteKeyFlickStage.LONG_UP, detector.onUp(0f, -longPx, shortPx, longPx))
    }

    @Test
    fun boundaryHysteresisAndPullBackCancellationOnUp() {
        val detector = DeleteKeyTwoStageDetector(exitHysteresisPx = 12f)
        val shortPx = 60f
        val longPx = 156f

        detector.onDown()
        val enter1 = detector.onMove(-160f, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, enter1.stage)
        assertTrue(enter1.enteredLongStage)

        // Small jitter slightly below threshold stays latched (no re-buzz when crossing back)
        val smallPull = detector.onMove(-150f, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, smallPull.stage)
        assertFalse(smallPull.enteredLongStage)

        val reenterWithinHysteresis = detector.onMove(-158f, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, reenterWithinHysteresis.stage)
        assertFalse(reenterWithinHysteresis.enteredLongStage)

        // Pull back beyond hysteresis (156 - 12 = 144), latch clears so next entry fires again
        val exitPastHysteresis = detector.onMove(-140f, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, exitPastHysteresis.stage)
        assertFalse(exitPastHysteresis.enteredLongStage)

        val enter2 = detector.onMove(-158f, 0f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.LONG_LEFT, enter2.stage)
        assertTrue(enter2.enteredLongStage)

        // Pull back even 1px below longPx and release -> strictly SHORT_LEFT (no full delete!)
        assertEquals(DeleteKeyFlickStage.SHORT_LEFT, detector.onUp(-(longPx - 1f), 0f, shortPx, longPx))

        // Pull all the way back to center -> TAP
        detector.onDown()
        detector.onMove(0f, -180f, shortPx, longPx)
        assertEquals(DeleteKeyFlickStage.TAP, detector.onUp(0f, -10f, shortPx, longPx))
    }

    @Test
    fun sensitivityAndExtraDpAlwaysMaintainShortLessThanLong() {
        val densities = listOf(1f, 2f, 3f)
        val sensitivities = listOf(18f, 30f, 52f)
        val extras = listOf(24f, 48f, 96f)

        for (d in densities) {
            for (s in sensitivities) {
                for (e in extras) {
                    val (shortPx, longPx) = DeleteKeyTwoStageDetector.computeThresholdsPx(s, e, d)
                    assertTrue("shortPx=$shortPx must be < longPx=$longPx", shortPx < longPx)
                    assertEquals(s * d, shortPx, 0.001f)
                    assertEquals((s + e) * d, longPx, 0.001f)
                }
            }
        }
    }

    @Test
    fun disabledDirectionFlagsPreventShortAndLongActions() {
        val detector = DeleteKeyTwoStageDetector()
        val shortPx = 50f
        val longPx = 120f

        detector.onDown()
        val leftDisabled = detector.onMove(-200f, 0f, shortPx, longPx, allowLeft = false)
        assertEquals(DeleteKeyFlickStage.NONE, leftDisabled.stage)
        assertFalse(leftDisabled.enteredLongStage)
        assertEquals(DeleteKeyFlickStage.NONE, detector.onUp(-200f, 0f, shortPx, longPx, allowLeft = false))

        detector.onDown()
        val upDisabled = detector.onMove(0f, -200f, shortPx, longPx, allowUp = false)
        assertEquals(DeleteKeyFlickStage.NONE, upDisabled.stage)
        assertFalse(upDisabled.enteredLongStage)

        detector.onDown()
        assertEquals(DeleteKeyFlickStage.NONE, detector.onUp(0f, 100f, shortPx, longPx, allowDown = false))
    }
}
