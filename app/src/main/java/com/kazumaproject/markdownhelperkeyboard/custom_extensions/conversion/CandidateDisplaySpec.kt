package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

/**
 * Pure Kotlin layout and gesture policy for the conversion candidate strip (1-row / 2-row)
 * and the down-flick expanded candidate panel over the keyboard area.
 */
object CandidateDisplaySpec {

    const val SINGLE_ROW_BAR_HEIGHT_DP = 48f
    const val TWO_ROW_BAR_HEIGHT_DP = 86f
    const val EXPAND_FLICK_THRESHOLD_DP = 22f
    const val COLLAPSE_FLICK_THRESHOLD_DP = 22f
    const val TAIL_JUMP_SWIPE_THRESHOLD_DP = 24f
    const val TAIL_JUMP_FLING_VELOCITY_DP = 320f
    const val EXPANDED_GRID_COLUMNS = 4

    fun barHeightDp(twoRowEnabled: Boolean): Float =
        if (twoRowEnabled) TWO_ROW_BAR_HEIGHT_DP else SINGLE_ROW_BAR_HEIGHT_DP

    fun expandedPanelHeightDp(keyHeightDp: Float, twoRowEnabled: Boolean): Float {
        val keyboardGridHeight = (keyHeightDp.coerceIn(40f, 68f) * 4f) + 15f
        return barHeightDp(twoRowEnabled) + 4f + keyboardGridHeight
    }

    fun shouldExpandOnDrag(
        cumulativeDragY: Float,
        thresholdPx: Float,
        hasCandidatesOrComposing: Boolean,
        isAlreadyExpanded: Boolean
    ): Boolean {
        if (isAlreadyExpanded || !hasCandidatesOrComposing) return false
        return cumulativeDragY >= thresholdPx.coerceAtLeast(1f)
    }

    fun shouldCollapseOnDrag(
        cumulativeDragY: Float,
        thresholdPx: Float,
        isExpanded: Boolean
    ): Boolean {
        if (!isExpanded) return false
        return cumulativeDragY <= -thresholdPx.coerceAtLeast(1f)
    }

    fun shouldJumpToTailOnRightSwipe(
        unconsumedRightPx: Float,
        thresholdPx: Float,
        isAtStart: Boolean,
        candidateCount: Int,
        alreadyTriggered: Boolean
    ): Boolean {
        if (alreadyTriggered || !isAtStart || candidateCount <= 1) return false
        return unconsumedRightPx >= thresholdPx.coerceAtLeast(1f)
    }

    fun shouldJumpToTailOnRightFling(
        velocityX: Float,
        minVelocityPx: Float,
        isAtStart: Boolean,
        candidateCount: Int,
        alreadyTriggered: Boolean
    ): Boolean {
        if (alreadyTriggered || !isAtStart || candidateCount <= 1) return false
        return velocityX >= minVelocityPx.coerceAtLeast(1f)
    }

    fun shouldJumpToHeadOnLeftSwipe(
        unconsumedLeftPx: Float,
        thresholdPx: Float,
        isAtEnd: Boolean,
        candidateCount: Int,
        alreadyTriggered: Boolean
    ): Boolean {
        if (alreadyTriggered || !isAtEnd || candidateCount <= 1) return false
        return unconsumedLeftPx <= -thresholdPx.coerceAtLeast(1f)
    }

    fun shouldJumpToHeadOnLeftFling(
        velocityX: Float,
        minVelocityPx: Float,
        isAtEnd: Boolean,
        candidateCount: Int,
        alreadyTriggered: Boolean
    ): Boolean {
        if (alreadyTriggered || !isAtEnd || candidateCount <= 1) return false
        return velocityX <= -minVelocityPx.coerceAtLeast(1f)
    }

    /**
     * Computes the adaptive column span inside a fixed-column expanded candidate grid so
     * short words pack densely while long phrases, dates, or formulas do not clip.
     */
    fun gridSpanForText(text: String, columns: Int = EXPANDED_GRID_COLUMNS): Int {
        val safeCols = columns.coerceAtLeast(1)
        val cpCount = text.codePointCount(0, text.length)
        return when {
            cpCount <= 4 -> 1
            cpCount <= 9 -> 2.coerceAtMost(safeCols)
            else -> safeCols
        }
    }
}
