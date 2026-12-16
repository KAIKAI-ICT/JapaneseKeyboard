package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

/**
 * Pure Kotlin helper for pre-confirmation Japanese conversion segment length adjustment
 * via cursor left/right keys.
 *
 * `segmentLength == null` represents converting the entire composing reading (`totalLength`).
 * Pressing left (`delta < 0`) shrinks the prefix target down to `1`, while pressing right
 * (`delta > 0`) expands it back up to `totalLength` (normalized to `null`).
 */
object ConversionSegmentAdjuster {

    fun adjust(
        totalLength: Int,
        currentSegmentLength: Int?,
        delta: Int
    ): Int? {
        if (totalLength <= 1) return null
        val current = (currentSegmentLength ?: totalLength).coerceIn(1, totalLength)
        val next = when {
            delta < 0 -> (current - 1).coerceAtLeast(1)
            delta > 0 -> (current + 1).coerceAtMost(totalLength)
            else -> current
        }
        return if (next >= totalLength) null else next
    }

    fun splitReading(reading: String, segmentLength: Int?): Pair<String, String> {
        if (reading.isEmpty()) return "" to ""
        val len = (segmentLength ?: reading.length).coerceIn(1, reading.length)
        return reading.substring(0, len) to reading.substring(len)
    }
}
