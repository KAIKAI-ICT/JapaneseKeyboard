package com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class FlickGestureResolverTest {

    private fun pointAt(radius: Float, angleDeg: Float): Pair<Float, Float> {
        val rad = angleDeg * PI / 180.0
        return (radius * cos(rad)).toFloat() to (radius * sin(rad)).toFloat()
    }

    @Test
    fun cardinalAndRadialThresholdsResolveWithoutDiagonalPenalty() {
        // 30dp default sensitivity -> 22.5dp effective radius
        val radius = FlickGestureResolver.effectiveEnterRadiusPx(flickSensitivityDp = 30f, density = 1f)
        assertEquals(22.5f, radius, 0.01f)

        val resolver = FlickGestureResolver(enterRadiusPx = radius)
        resolver.onDown()
        assertEquals(FlickDirection.CENTER, resolver.onUp(15f, -15f)) // distance ~21.2 < 22.5

        // Diagonal/cardinal flick at distance 24 (< old 30dp square threshold) triggers cleanly
        val cases = listOf(
            180f to FlickDirection.LEFT,
            270f to FlickDirection.UP,
            0f to FlickDirection.RIGHT,
            90f to FlickDirection.DOWN,
            215f to FlickDirection.LEFT,
            235f to FlickDirection.UP,
            325f to FlickDirection.RIGHT,
            55f to FlickDirection.DOWN
        )
        for ((deg, expected) in cases) {
            resolver.onDown()
            val (dx, dy) = pointAt(24f, deg)
            assertEquals("Failed for angle=$deg", expected, resolver.onUp(dx, dy))
        }
    }

    @Test
    fun radialAndAngularHysteresisPreventFlickLiftBounceAndJitter() {
        val resolver = FlickGestureResolver(
            enterRadiusPx = 22.5f,
            exitRadiusPx = 15.75f,
            angleHysteresisDeg = 8f
        )

        resolver.onDown()
        // Enter LEFT
        assertEquals(FlickDirection.LEFT, resolver.onMove(-26f, 0f))
        // Slight lift curl back inside enterRadius (22.5) but still outside exitRadius (15.75) stays LEFT
        assertEquals(FlickDirection.LEFT, resolver.onMove(-17f, 0f))
        // Intentional swipe all the way back to center returns CENTER
        assertEquals(FlickDirection.CENTER, resolver.onMove(-10f, 0f))

        // Enter UP (270°) then jitter across 225° boundary to 220° (5° past, < 8° hysteresis) -> stays UP
        resolver.onDown()
        val (upX, upY) = pointAt(30f, 270f)
        assertEquals(FlickDirection.UP, resolver.onMove(upX, upY))
        val (jitX, jitY) = pointAt(30f, 220f)
        assertEquals(FlickDirection.UP, resolver.onMove(jitX, jitY))
        // Deliberate move to 215° (10° past 225°) -> switches to LEFT
        val (leftX, leftY) = pointAt(30f, 215f)
        assertEquals(FlickDirection.LEFT, resolver.onUp(leftX, leftY))
    }

    @Test
    fun qwertyUpFlickResolverAcceptsNaturalUpwardAnglesAndHoldsOnSlightCurl() {
        val resolver = QwertyUpFlickResolver(enterRadiusPx = 22.5f, exitRadiusPx = 15.75f)
        resolver.onDown()
        assertFalse(resolver.onMove(0f, -20f))

        // Natural slightly-diagonal upward flick (230°, distance 24) activates
        val (ux, uy) = pointAt(24f, 230f)
        assertTrue(resolver.onMove(ux, uy))
        // Slight lift curl back to 17f holds active
        val (cx, cy) = pointAt(17f, 230f)
        assertTrue(resolver.onMove(cx, cy))
        // Return inside exitRadius cancels
        assertFalse(resolver.onUp(0f, -8f))
    }
}
