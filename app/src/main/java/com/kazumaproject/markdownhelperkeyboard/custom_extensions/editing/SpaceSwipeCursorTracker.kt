package com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing

import kotlin.math.abs

/**
 * Pure Kotlin tracker that turns horizontal drags across a spacebar into discrete cursor
 * movement steps when composing text is empty.
 */
class SpaceSwipeCursorTracker(
    stepThresholdPx: Float,
    activationThresholdPx: Float = stepThresholdPx * 1.15f
) {
    private val safeStepPx = stepThresholdPx.coerceAtLeast(1f)
    private val safeActivationPx = activationThresholdPx.coerceAtLeast(safeStepPx)

    var isActive: Boolean = false
        private set

    private var anchorX: Float = 0f

    fun onDown() {
        isActive = false
        anchorX = 0f
    }

    /**
     * Processes a move delta ([dx], [dy]) from pointer-down and returns discrete horizontal
     * cursor steps (`< 0` = left, `> 0` = right, `0` = no step).
     */
    fun onMove(
        dx: Float,
        dy: Float,
        enabled: Boolean,
        composingEmpty: Boolean
    ): Int {
        if (!enabled) return 0

        if (!isActive) {
            if (!composingEmpty) return 0
            if (abs(dx) < safeActivationPx || abs(dx) <= abs(dy) * 1.1f) {
                return 0
            }
            isActive = true
            anchorX = dx
            return if (dx > 0f) 1 else -1
        }

        val diff = dx - anchorX
        val steps = (diff / safeStepPx).toInt()
        if (steps != 0) {
            anchorX += steps * safeStepPx
        }
        return steps
    }

    /**
     * Ends tracking on pointer up. Returns `true` if cursor swipe mode was active
     * (so callers should suppress normal spacebar tap/convert).
     */
    fun onUp(): Boolean {
        val wasActive = isActive
        isActive = false
        anchorX = 0f
        return wasActive
    }

    fun onCancel() {
        isActive = false
        anchorX = 0f
    }
}
