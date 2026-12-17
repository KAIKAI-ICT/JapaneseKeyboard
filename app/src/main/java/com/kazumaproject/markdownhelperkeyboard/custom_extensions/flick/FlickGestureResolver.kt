package com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class FlickDirection { CENTER, LEFT, UP, RIGHT, DOWN }

/**
 * Pure Kotlin stateful flick gesture resolver with radial distance thresholds,
 * radial exit hysteresis (prevents center bounce-back during release curl),
 * and angular boundary hysteresis (prevents jitter across 45° diagonals).
 */
class FlickGestureResolver(
    private val enterRadiusPx: Float,
    private val exitRadiusPx: Float = (enterRadiusPx * 0.70f).coerceAtLeast(1f),
    private val angleHysteresisDeg: Float = 8f
) {
    private var currentDirection: FlickDirection = FlickDirection.CENTER

    fun reset() {
        currentDirection = FlickDirection.CENTER
    }

    fun onDown(): FlickDirection {
        reset()
        return currentDirection
    }

    fun onMove(dx: Float, dy: Float): FlickDirection {
        val distance = hypot(dx, dy)
        if (currentDirection == FlickDirection.CENTER) {
            if (distance < enterRadiusPx) {
                return FlickDirection.CENTER
            }
            val angleDeg = normalizeAngleDeg(atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI)
            currentDirection = classifyAngleDeg(angleDeg)
            return currentDirection
        }

        if (distance <= exitRadiusPx) {
            currentDirection = FlickDirection.CENTER
            return FlickDirection.CENTER
        }

        val angleDeg = normalizeAngleDeg(atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI)
        val rawDir = classifyAngleDeg(angleDeg)
        if (rawDir == currentDirection) {
            return currentDirection
        }

        val angularGap = angularDistanceToSectorDeg(angleDeg, currentDirection)
        if (angularGap >= angleHysteresisDeg) {
            currentDirection = rawDir
        }
        return currentDirection
    }

    fun onUp(dx: Float, dy: Float): FlickDirection {
        val resolved = onMove(dx, dy)
        reset()
        return resolved
    }

    companion object {
        fun effectiveEnterRadiusPx(flickSensitivityDp: Float, density: Float): Float =
            (flickSensitivityDp * 0.75f).coerceIn(14f, 40f) * density

        fun normalizeAngleDeg(deg: Double): Float {
            var m = (deg % 360.0).toFloat()
            if (m < 0f) m += 360f
            return if (m >= 360f) 0f else m
        }

        fun classifyAngleDeg(angleDeg: Float): FlickDirection {
            val a = normalizeAngleDeg(angleDeg.toDouble())
            return when {
                a >= 45f && a < 135f -> FlickDirection.DOWN
                a >= 135f && a < 225f -> FlickDirection.LEFT
                a >= 225f && a < 315f -> FlickDirection.UP
                else -> FlickDirection.RIGHT
            }
        }

        fun angularDistanceToSectorDeg(angleDeg: Float, direction: FlickDirection): Float {
            val a = normalizeAngleDeg(angleDeg.toDouble())
            return when (direction) {
                FlickDirection.CENTER -> 0f
                FlickDirection.DOWN -> intervalDistance(a, 45f, 135f)
                FlickDirection.LEFT -> intervalDistance(a, 135f, 225f)
                FlickDirection.UP -> intervalDistance(a, 225f, 315f)
                FlickDirection.RIGHT -> minOf(
                    intervalDistance(a, 315f, 360f),
                    intervalDistance(a, 0f, 45f)
                )
            }
        }

        private fun intervalDistance(angle: Float, start: Float, end: Float): Float {
            if (angle in start..end) return 0f
            return minOf(shortestCircleDiff(angle, start), shortestCircleDiff(angle, end))
        }

        private fun shortestCircleDiff(a: Float, b: Float): Float {
            val diff = abs(a - b) % 360f
            return if (diff > 180f) 360f - diff else diff
        }
    }
}

/**
 * Dedicated upward-flick state machine for QWERTY keys supporting symbol/number upper flicks
 * with wider upward cone tolerance and radial exit hysteresis.
 */
class QwertyUpFlickResolver(
    private val enterRadiusPx: Float,
    private val exitRadiusPx: Float = (enterRadiusPx * 0.70f).coerceAtLeast(1f)
) {
    private var isActive: Boolean = false

    fun reset() {
        isActive = false
    }

    fun onDown(): Boolean {
        reset()
        return false
    }

    fun onMove(dx: Float, dy: Float): Boolean {
        val distance = hypot(dx, dy)
        val angleDeg = FlickGestureResolver.normalizeAngleDeg(
            atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI
        )
        isActive = if (!isActive) {
            dy < 0f && distance >= enterRadiusPx && angleDeg in UP_ENTER_MIN_DEG..UP_ENTER_MAX_DEG
        } else {
            dy < 0f && distance > exitRadiusPx && angleDeg in UP_EXIT_MIN_DEG..UP_EXIT_MAX_DEG
        }
        return isActive
    }

    fun onUp(dx: Float, dy: Float): Boolean {
        val triggered = onMove(dx, dy)
        reset()
        return triggered
    }

    companion object {
        const val UP_ENTER_MIN_DEG = 215f
        const val UP_ENTER_MAX_DEG = 325f
        const val UP_EXIT_MIN_DEG = 207f
        const val UP_EXIT_MAX_DEG = 333f
    }
}
