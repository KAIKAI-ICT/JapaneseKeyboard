package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateDisplaySpecTest {

    @Test
    fun barHeightMatchesSingleOrTwoRowSetting() {
        assertEquals(48f, CandidateDisplaySpec.barHeightDp(twoRowEnabled = false))
        assertEquals(86f, CandidateDisplaySpec.barHeightDp(twoRowEnabled = true))
    }

    @Test
    fun expandedPanelHeightMatchesBarPlusSpacerPlusFourKeyRows() {
        assertEquals(
            48f + 4f + (52f * 4f + 15f),
            CandidateDisplaySpec.expandedPanelHeightDp(keyHeightDp = 52f, twoRowEnabled = false)
        )
        assertEquals(
            86f + 4f + (60f * 4f + 15f),
            CandidateDisplaySpec.expandedPanelHeightDp(keyHeightDp = 60f, twoRowEnabled = true)
        )
    }

    @Test
    fun verticalDragThresholdsExpandAndCollapsePredictably() {
        assertFalse(
            CandidateDisplaySpec.shouldExpandOnDrag(
                cumulativeDragY = 18f,
                thresholdPx = 22f,
                hasCandidatesOrComposing = true,
                isAlreadyExpanded = false
            )
        )
        assertTrue(
            CandidateDisplaySpec.shouldExpandOnDrag(
                cumulativeDragY = 24f,
                thresholdPx = 22f,
                hasCandidatesOrComposing = true,
                isAlreadyExpanded = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldExpandOnDrag(
                cumulativeDragY = 40f,
                thresholdPx = 22f,
                hasCandidatesOrComposing = false,
                isAlreadyExpanded = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldExpandOnDrag(
                cumulativeDragY = 40f,
                thresholdPx = 22f,
                hasCandidatesOrComposing = true,
                isAlreadyExpanded = true
            )
        )

        assertTrue(
            CandidateDisplaySpec.shouldCollapseOnDrag(
                cumulativeDragY = -25f,
                thresholdPx = 22f,
                isExpanded = true
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldCollapseOnDrag(
                cumulativeDragY = -10f,
                thresholdPx = 22f,
                isExpanded = true
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldCollapseOnDrag(
                cumulativeDragY = -40f,
                thresholdPx = 22f,
                isExpanded = false
            )
        )
    }

    @Test
    fun gridSpanScalesByCodePointLength() {
        assertEquals(1, CandidateDisplaySpec.gridSpanForText("今日", columns = 4))
        assertEquals(1, CandidateDisplaySpec.gridSpanForText("😀👍", columns = 4))
        assertEquals(2, CandidateDisplaySpec.gridSpanForText("おはようございます".take(6), columns = 4))
        assertEquals(4, CandidateDisplaySpec.gridSpanForText("2026年12月15日(火)", columns = 4))
    }

    @Test
    fun rightSwipeTailJumpHonorsStartPositionAndThreshold() {
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                unconsumedRightPx = 20f,
                thresholdPx = 28f,
                isAtStart = true,
                candidateCount = 10,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                unconsumedRightPx = 40f,
                thresholdPx = 28f,
                isAtStart = false,
                candidateCount = 10,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                unconsumedRightPx = 40f,
                thresholdPx = 28f,
                isAtStart = true,
                candidateCount = 1,
                alreadyTriggered = false
            )
        )
        assertTrue(
            CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                unconsumedRightPx = 30f,
                thresholdPx = 28f,
                isAtStart = true,
                candidateCount = 5,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                unconsumedRightPx = 30f,
                thresholdPx = 28f,
                isAtStart = true,
                candidateCount = 5,
                alreadyTriggered = true
            )
        )
    }

    @Test
    fun rightFlingTailJumpHonorsVelocityAndStartPosition() {
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                velocityX = 200f,
                minVelocityPx = 320f,
                isAtStart = true,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                velocityX = 500f,
                minVelocityPx = 320f,
                isAtStart = false,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                velocityX = 500f,
                minVelocityPx = 320f,
                isAtStart = true,
                candidateCount = 1,
                alreadyTriggered = false
            )
        )
        assertTrue(
            CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                velocityX = 360f,
                minVelocityPx = 320f,
                isAtStart = true,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                velocityX = 500f,
                minVelocityPx = 320f,
                isAtStart = true,
                candidateCount = 8,
                alreadyTriggered = true
            )
        )
    }

    @Test
    fun leftSwipeHeadJumpHonorsEndPositionAndThreshold() {
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                unconsumedLeftPx = -18f,
                thresholdPx = 24f,
                isAtEnd = true,
                candidateCount = 10,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                unconsumedLeftPx = -40f,
                thresholdPx = 24f,
                isAtEnd = false,
                candidateCount = 10,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                unconsumedLeftPx = -40f,
                thresholdPx = 24f,
                isAtEnd = true,
                candidateCount = 1,
                alreadyTriggered = false
            )
        )
        assertTrue(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                unconsumedLeftPx = -26f,
                thresholdPx = 24f,
                isAtEnd = true,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                unconsumedLeftPx = -26f,
                thresholdPx = 24f,
                isAtEnd = true,
                candidateCount = 8,
                alreadyTriggered = true
            )
        )
    }

    @Test
    fun leftFlingHeadJumpHonorsVelocityAndEndPosition() {
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftFling(
                velocityX = -200f,
                minVelocityPx = 320f,
                isAtEnd = true,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftFling(
                velocityX = -500f,
                minVelocityPx = 320f,
                isAtEnd = false,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertTrue(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftFling(
                velocityX = -360f,
                minVelocityPx = 320f,
                isAtEnd = true,
                candidateCount = 8,
                alreadyTriggered = false
            )
        )
        assertFalse(
            CandidateDisplaySpec.shouldJumpToHeadOnLeftFling(
                velocityX = -500f,
                minVelocityPx = 320f,
                isAtEnd = true,
                candidateCount = 8,
                alreadyTriggered = true
            )
        )
    }
}
