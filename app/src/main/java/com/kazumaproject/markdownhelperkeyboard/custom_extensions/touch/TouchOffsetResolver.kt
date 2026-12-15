package com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch

import kotlin.math.hypot
import kotlin.math.max

data class TouchPoint(
    val x: Float,
    val y: Float
)

data class KeyHitBounds<T>(
    val key: T,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun containsHalfOpen(x: Float, y: Float): Boolean =
        x >= left && x < right && y >= top && y < bottom

    fun containsClosed(x: Float, y: Float): Boolean =
        x in left..right && y in top..bottom

    fun distanceTo(x: Float, y: Float): Float {
        val dx = max(0f, max(left - x, x - right))
        val dy = max(0f, max(top - y, y - bottom))
        return hypot(dx, dy)
    }
}

/**
 * Pure Kotlin touch position offset resolver for initial key hit-testing.
 *
 * - Applies configurable (offsetXPx, offsetYPx) ONLY to initial DOWN hit-testing.
 * - Clamps adjusted coordinates within [0f, surfaceWidth] x [0f, surfaceHeight] so edge keys remain reachable.
 * - Computes flick displacement strictly from raw coordinates (never incorporating touch offsets).
 */
object TouchOffsetResolver {
    const val MIN_OFFSET_DP = -12f
    const val MAX_OFFSET_DP = 12f
    const val DEFAULT_OFFSET_DP = 0f

    fun clampOffsetDp(offsetDp: Float): Float =
        if (offsetDp.isNaN()) DEFAULT_OFFSET_DP else offsetDp.coerceIn(MIN_OFFSET_DP, MAX_OFFSET_DP)

    fun dpToPx(dp: Float, density: Float): Float = clampOffsetDp(dp) * density

    fun adjustHitPoint(
        rawX: Float,
        rawY: Float,
        offsetXPx: Float,
        offsetYPx: Float,
        surfaceWidth: Float,
        surfaceHeight: Float
    ): TouchPoint {
        val maxX = surfaceWidth.coerceAtLeast(0f)
        val maxY = surfaceHeight.coerceAtLeast(0f)
        return TouchPoint(
            x = (rawX + offsetXPx).coerceIn(0f, maxX),
            y = (rawY + offsetYPx).coerceIn(0f, maxY)
        )
    }

    /**
     * Returns pure flick delta (current - rawDown) completely isolated from touch offsets and edge clamping.
     */
    fun computeFlickDelta(
        rawDownX: Float,
        rawDownY: Float,
        rawCurrentX: Float,
        rawCurrentY: Float
    ): TouchPoint = TouchPoint(
        x = rawCurrentX - rawDownX,
        y = rawCurrentY - rawDownY
    )

    fun <T> resolveKeyHit(
        rawDownX: Float,
        rawDownY: Float,
        offsetXPx: Float,
        offsetYPx: Float,
        surfaceWidth: Float,
        surfaceHeight: Float,
        keys: List<KeyHitBounds<T>>,
        maxFallbackDistancePx: Float = Float.POSITIVE_INFINITY
    ): T? {
        if (keys.isEmpty()) return null
        val adjusted = adjustHitPoint(
            rawX = rawDownX,
            rawY = rawDownY,
            offsetXPx = offsetXPx,
            offsetYPx = offsetYPx,
            surfaceWidth = surfaceWidth,
            surfaceHeight = surfaceHeight
        )
        for (entry in keys) {
            if (entry.containsHalfOpen(adjusted.x, adjusted.y)) {
                return entry.key
            }
        }
        for (entry in keys) {
            if (entry.containsClosed(adjusted.x, adjusted.y)) {
                return entry.key
            }
        }
        var bestKey: T? = null
        var bestDistance = Float.POSITIVE_INFINITY
        for (entry in keys) {
            val distance = entry.distanceTo(adjusted.x, adjusted.y)
            if (distance < bestDistance) {
                bestDistance = distance
                bestKey = entry.key
            }
        }
        return if (bestDistance <= maxFallbackDistancePx) bestKey else null
    }
}
