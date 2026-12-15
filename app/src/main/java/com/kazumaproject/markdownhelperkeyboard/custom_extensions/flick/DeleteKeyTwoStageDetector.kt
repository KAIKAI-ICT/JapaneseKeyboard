package com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick

import kotlin.math.abs
import kotlin.math.hypot

enum class FlickThresholdShape {
    RECTANGULAR,
    RADIAL
}

enum class DeleteKeyFlickStage {
    TAP,
    SHORT_LEFT,
    SHORT_UP,
    SHORT_RIGHT,
    SHORT_DOWN,
    LONG_LEFT,
    LONG_UP,
    NONE;

    val isLongStage: Boolean
        get() = this == LONG_LEFT || this == LONG_UP
}

data class DeleteKeyMoveResult(
    val stage: DeleteKeyFlickStage,
    val enteredLongStage: Boolean
)

/**
 * Pure Kotlin state machine for two-stage delete key flick detection.
 *
 * Invariants:
 * - Short flick threshold comes directly from existing `flickSensitivityDp`.
 * - Long flick threshold is `shortThresholdPx + extraPx`, guaranteeing `short < long` for all sensitivities.
 * - Moving into `LONG_LEFT` or `LONG_UP` fires `enteredLongStage = true` once per entry, with boundary
 *   hysteresis on exit to prevent repeated buzzes near the boundary.
 * - Releasing the finger in `onUp` evaluates ONLY the final coordinates without hysteresis so pulling back
 *   even slightly below `longThresholdPx` cleanly cancels full-delete.
 */
class DeleteKeyTwoStageDetector(
    private val exitHysteresisPx: Float = DEFAULT_EXIT_HYSTERESIS_PX
) {
    private var leftLongLatched: Boolean = false
    private var upLongLatched: Boolean = false

    fun onDown() {
        leftLongLatched = false
        upLongLatched = false
    }

    fun onMove(
        deltaX: Float,
        deltaY: Float,
        shortThresholdPx: Float,
        longThresholdPx: Float,
        thresholdShape: FlickThresholdShape = FlickThresholdShape.RECTANGULAR,
        allowLeft: Boolean = true,
        allowUp: Boolean = true,
        allowDown: Boolean = true
    ): DeleteKeyMoveResult {
        val effShort = shortThresholdPx.coerceAtLeast(1f)
        val effLong = maxOf(longThresholdPx, effShort + 1f)
        val stage = resolveStage(
            deltaX = deltaX,
            deltaY = deltaY,
            shortThresholdPx = effShort,
            longThresholdPx = effLong,
            thresholdShape = thresholdShape,
            allowLeft = allowLeft,
            allowUp = allowUp,
            allowDown = allowDown
        )

        val axisDistance = measureDistance(deltaX, deltaY, thresholdShape)
        val hysteresisThreshold = (effLong - exitHysteresisPx).coerceAtLeast(effShort)

        var enteredLongStage = false
        if (stage == DeleteKeyFlickStage.LONG_LEFT) {
            if (!leftLongLatched) {
                leftLongLatched = true
                enteredLongStage = true
            }
            upLongLatched = false
        } else if (stage == DeleteKeyFlickStage.LONG_UP) {
            if (!upLongLatched) {
                upLongLatched = true
                enteredLongStage = true
            }
            leftLongLatched = false
        } else {
            val isStillInLeftBuffer =
                allowLeft && abs(deltaX) >= abs(deltaY) && deltaX < 0f && axisDistance >= hysteresisThreshold
            if (!isStillInLeftBuffer) {
                leftLongLatched = false
            }
            val isStillInUpBuffer =
                allowUp && abs(deltaY) > abs(deltaX) && deltaY < 0f && axisDistance >= hysteresisThreshold
            if (!isStillInUpBuffer) {
                upLongLatched = false
            }
        }

        return DeleteKeyMoveResult(
            stage = stage,
            enteredLongStage = enteredLongStage
        )
    }

    fun onUp(
        deltaX: Float,
        deltaY: Float,
        shortThresholdPx: Float,
        longThresholdPx: Float,
        thresholdShape: FlickThresholdShape = FlickThresholdShape.RECTANGULAR,
        allowLeft: Boolean = true,
        allowUp: Boolean = true,
        allowDown: Boolean = true
    ): DeleteKeyFlickStage {
        val effShort = shortThresholdPx.coerceAtLeast(1f)
        val effLong = maxOf(longThresholdPx, effShort + 1f)
        val finalStage = resolveStage(
            deltaX = deltaX,
            deltaY = deltaY,
            shortThresholdPx = effShort,
            longThresholdPx = effLong,
            thresholdShape = thresholdShape,
            allowLeft = allowLeft,
            allowUp = allowUp,
            allowDown = allowDown
        )
        leftLongLatched = false
        upLongLatched = false
        return finalStage
    }

    private fun resolveStage(
        deltaX: Float,
        deltaY: Float,
        shortThresholdPx: Float,
        longThresholdPx: Float,
        thresholdShape: FlickThresholdShape,
        allowLeft: Boolean,
        allowUp: Boolean,
        allowDown: Boolean
    ): DeleteKeyFlickStage {
        val absX = abs(deltaX)
        val absY = abs(deltaY)
        val inCenterZone = when (thresholdShape) {
            FlickThresholdShape.RECTANGULAR -> absX < shortThresholdPx && absY < shortThresholdPx
            FlickThresholdShape.RADIAL -> hypot(deltaX, deltaY) < shortThresholdPx
        }
        if (inCenterZone) {
            return DeleteKeyFlickStage.TAP
        }

        val distance = measureDistance(deltaX, deltaY, thresholdShape)
        return if (absX >= absY) {
            if (deltaX < 0f) {
                if (!allowLeft) {
                    DeleteKeyFlickStage.NONE
                } else if (distance >= longThresholdPx) {
                    DeleteKeyFlickStage.LONG_LEFT
                } else {
                    DeleteKeyFlickStage.SHORT_LEFT
                }
            } else {
                DeleteKeyFlickStage.SHORT_RIGHT
            }
        } else {
            if (deltaY < 0f) {
                if (!allowUp) {
                    DeleteKeyFlickStage.NONE
                } else if (distance >= longThresholdPx) {
                    DeleteKeyFlickStage.LONG_UP
                } else {
                    DeleteKeyFlickStage.SHORT_UP
                }
            } else {
                if (!allowDown) {
                    DeleteKeyFlickStage.NONE
                } else {
                    DeleteKeyFlickStage.SHORT_DOWN
                }
            }
        }
    }

    private fun measureDistance(
        deltaX: Float,
        deltaY: Float,
        thresholdShape: FlickThresholdShape
    ): Float = when (thresholdShape) {
        FlickThresholdShape.RECTANGULAR -> maxOf(abs(deltaX), abs(deltaY))
        FlickThresholdShape.RADIAL -> hypot(deltaX, deltaY)
    }

    companion object {
        const val DEFAULT_EXIT_HYSTERESIS_PX = 12f
        const val DEFAULT_EXTRA_DP = 48f

        fun computeThresholdsPx(
            flickSensitivityDp: Float,
            extraDp: Float = DEFAULT_EXTRA_DP,
            density: Float = 1f
        ): Pair<Float, Float> {
            val safeDensity = density.coerceAtLeast(0.5f)
            val shortPx = flickSensitivityDp.coerceAtLeast(1f) * safeDensity
            val longPx = (flickSensitivityDp.coerceAtLeast(1f) + extraDp.coerceAtLeast(1f)) * safeDensity
            return shortPx to longPx
        }
    }
}
