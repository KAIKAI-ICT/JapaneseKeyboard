package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConversionSegmentAdjusterTest {

    @Test
    fun adjustShrinksAndExpandsWithinSafeBounds() {
        val total = 6
        // Start at full length (null) -> left shrinks to 5
        var seg = ConversionSegmentAdjuster.adjust(total, null, -1)
        assertEquals(5, seg)

        // Shrink down to minimum 1
        repeat(10) {
            seg = ConversionSegmentAdjuster.adjust(total, seg, -1)
        }
        assertEquals(1, seg)

        // Expand step by step up to totalLength (returns null at full length)
        seg = ConversionSegmentAdjuster.adjust(total, seg, 1)
        assertEquals(2, seg)
        seg = ConversionSegmentAdjuster.adjust(total, 5, 1)
        assertNull(seg)
        seg = ConversionSegmentAdjuster.adjust(total, null, 1)
        assertNull(seg)
    }

    @Test
    fun singleCharacterOrEmptyReadingAlwaysRemainsFull() {
        assertNull(ConversionSegmentAdjuster.adjust(1, null, -1))
        assertNull(ConversionSegmentAdjuster.adjust(1, null, 1))
        assertNull(ConversionSegmentAdjuster.adjust(0, null, -1))
    }

    @Test
    fun splitReadingSeparatesActiveTargetAndRemainingSuffix() {
        assertEquals("きょう" to "はいいてんき", ConversionSegmentAdjuster.splitReading("きょうはいいてんき", 3))
        assertEquals("きょうはいいてんき" to "", ConversionSegmentAdjuster.splitReading("きょうはいいてんき", null))
        assertEquals("き" to "ょうはいいてんき", ConversionSegmentAdjuster.splitReading("きょうはいいてんき", 0))
        assertEquals("" to "", ConversionSegmentAdjuster.splitReading("", 2))
    }
}
