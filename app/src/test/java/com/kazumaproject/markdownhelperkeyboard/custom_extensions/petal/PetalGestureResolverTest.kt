package com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class PetalGestureResolverTest {

    private fun pointAt(radius: Float, angleDeg: Float): Pair<Float, Float> {
        val rad = angleDeg * PI / 180.0
        return (radius * cos(rad)).toFloat() to (radius * sin(rad)).toFloat()
    }

    @Test
    fun fiveUpperPetalDirectionsAndCenterResolveCleanly() {
        val aKey = PetalKeyMaps.findById("a")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f)

        // Center tap
        resolver.onDown()
        assertEquals("あ", resolver.onUp(0f, 0f, aKey))

        // Left (180°), Up-Left (225°), Up (270°), Up-Right (315°), Right (0°)
        val cases = listOf(
            180f to "あ",
            225f to "い",
            270f to "う",
            315f to "え",
            0f to "お"
        )
        for ((deg, expected) in cases) {
            resolver.onDown()
            val (dx, dy) = pointAt(50f, deg)
            assertEquals("Failed for angle $deg", expected, resolver.onUp(dx, dy, aKey))
        }

        // Exact boundary angles inside each petal sector
        assertEquals(PetalZone.MODIFIER_SECTOR, PetalGestureResolver.classifyAngleDeg(20f))
        assertEquals(PetalZone.MODIFIER_SECTOR, PetalGestureResolver.classifyAngleDeg(160f))
        assertEquals(PetalZone.PETAL_LEFT, PetalGestureResolver.classifyAngleDeg(161f))
        assertEquals(PetalZone.PETAL_LEFT, PetalGestureResolver.classifyAngleDeg(204f))
        assertEquals(PetalZone.PETAL_UP_LEFT, PetalGestureResolver.classifyAngleDeg(205f))
        assertEquals(PetalZone.PETAL_UP_LEFT, PetalGestureResolver.classifyAngleDeg(248f))
        assertEquals(PetalZone.PETAL_UP, PetalGestureResolver.classifyAngleDeg(249f))
        assertEquals(PetalZone.PETAL_UP, PetalGestureResolver.classifyAngleDeg(292f))
        assertEquals(PetalZone.PETAL_UP_RIGHT, PetalGestureResolver.classifyAngleDeg(293f))
        assertEquals(PetalZone.PETAL_UP_RIGHT, PetalGestureResolver.classifyAngleDeg(336f))
        assertEquals(PetalZone.PETAL_RIGHT, PetalGestureResolver.classifyAngleDeg(337f))
        assertEquals(PetalZone.PETAL_RIGHT, PetalGestureResolver.classifyAngleDeg(19f))
    }

    @Test
    fun taRowModifierOnceThenCenterProducesSmallTsuAndPetalsProduceDakuten() {
        val taKey = PetalKeyMaps.findById("ta")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f, radialHysteresisPx = 4f)

        // Down -> Bottom modifier sector -> back to Center -> Release => "っ"
        resolver.onDown()
        val enterMod = resolver.onMove(0f, 36f, taKey)
        assertTrue(enterMod.stageChanged)
        assertEquals(1, enterMod.state.stageIndex)
        assertEquals(PetalZone.MODIFIER_SECTOR, enterMod.state.activeZone)

        val backCenter = resolver.onMove(0f, 0f, taKey)
        assertFalse(backCenter.stageChanged)
        assertEquals(1, backCenter.state.stageIndex)
        assertEquals(PetalZone.CENTER, backCenter.state.activeZone)

        assertEquals("っ", resolver.onUp(0f, 0f, taKey))

        // Down -> Bottom modifier sector -> Up-Right petal => "で"
        resolver.onDown()
        resolver.onMove(0f, 36f, taKey)
        val (dx, dy) = pointAt(50f, 315f)
        assertEquals("で", resolver.onUp(dx, dy, taKey))
    }

    @Test
    fun haRowDoubleToggleSingleStrokeProducesPoAndCyclesBackToSeion() {
        val haKey = PetalKeyMaps.findById("ha")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f, radialHysteresisPx = 4f)

        resolver.onDown()

        // 1st entry into bottom modifier sector -> stage 1 (濁音)
        val step1 = resolver.onMove(0f, 36f, haKey)
        assertTrue(step1.stageChanged)
        assertEquals(1, step1.state.stageIndex)
        assertEquals("ば", haKey.charFor(step1.state.stageIndex, PetalZone.PETAL_LEFT))
        assertEquals("ぼ", haKey.charFor(step1.state.stageIndex, PetalZone.PETAL_RIGHT))

        // Return toward center (distance <= 20f) -> re-arms modifier sector
        val step2 = resolver.onMove(0f, 10f, haKey)
        assertFalse(step2.stageChanged)
        assertEquals(PetalZone.CENTER, step2.state.activeZone)
        assertEquals(1, step2.state.stageIndex)

        // 2nd entry into bottom modifier sector -> stage 2 (半濁音)
        val step3 = resolver.onMove(0f, 36f, haKey)
        assertTrue(step3.stageChanged)
        assertEquals(2, step3.state.stageIndex)
        assertEquals("ぱ", haKey.charFor(step3.state.stageIndex, PetalZone.PETAL_LEFT))
        assertEquals("ぽ", haKey.charFor(step3.state.stageIndex, PetalZone.PETAL_RIGHT))

        // Move to right petal (0°) and lift -> commits "ぽ"
        val (rx, ry) = pointAt(50f, 0f)
        assertEquals("ぽ", resolver.onUp(rx, ry, haKey))

        // Verify 3rd toggle wraps back to stage 0 (清音)
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey) // stage 1
        resolver.onMove(0f, 10f, haKey)
        resolver.onMove(0f, 36f, haKey) // stage 2
        resolver.onMove(0f, 10f, haKey)
        val wrap = resolver.onMove(0f, 36f, haKey) // stage 0
        assertTrue(wrap.stageChanged)
        assertEquals(0, wrap.state.stageIndex)
        assertEquals("ほ", resolver.onUp(rx, ry, haKey))
    }

    @Test
    fun smallKanaAndUnmodifiedRowsBehavePerSpecification() {
        val resolver = PetalGestureResolver(centerRadiusPx = 24f)

        // や row: 清音 -> 小書き
        val yaKey = PetalKeyMaps.findById("ya")!!
        resolver.onDown()
        resolver.onMove(0f, 36f, yaKey)
        assertEquals("ゅ", resolver.onUp(0f, -50f, yaKey))

        // わ row: 清音 -> 小書き
        val waKey = PetalKeyMaps.findById("wa")!!
        resolver.onDown()
        resolver.onMove(0f, 36f, waKey)
        assertEquals("ゎ", resolver.onUp(0f, 0f, waKey))

        // な row: no modifier cycle (stageChanged = false, stays stage 0)
        val naKey = PetalKeyMaps.findById("na")!!
        resolver.onDown()
        val naMod = resolver.onMove(0f, 36f, naKey)
        assertFalse(naMod.stageChanged)
        assertEquals(0, naMod.state.stageIndex)
        assertEquals("ぬ", resolver.onUp(0f, -50f, naKey))
    }

    @Test
    fun releasingInsideModifierSectorCancelsInput() {
        val haKey = PetalKeyMaps.findById("ha")!!
        val naKey = PetalKeyMaps.findById("na")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f)

        resolver.onDown()
        resolver.onMove(0f, 40f, haKey)
        assertNull(resolver.onUp(0f, 40f, haKey))

        // Even on non-modifiable key, releasing in bottom modifier sector cancels
        resolver.onDown()
        assertNull(resolver.onUp(0f, 40f, naKey))
    }

    @Test
    fun radialAndAngularBoundaryHysteresisPreventBounce() {
        val haKey = PetalKeyMaps.findById("ha")!!
        val resolver = PetalGestureResolver(
            centerRadiusPx = 24f,
            radialHysteresisPx = 4f, // exit center threshold = 20f
            angleHysteresisDeg = 6f
        )

        resolver.onDown()
        // Just inside center dead zone
        val insideDead = resolver.onMove(0f, 23f, haKey)
        assertEquals(PetalZone.CENTER, insideDead.state.activeZone)
        assertFalse(insideDead.stageChanged)

        // Cross 24f -> enters MODIFIER_SECTOR once
        val entered = resolver.onMove(0f, 25f, haKey)
        assertEquals(PetalZone.MODIFIER_SECTOR, entered.state.activeZone)
        assertTrue(entered.stageChanged)
        assertEquals(1, entered.state.stageIndex)

        // Jitter back to 22f (above 20f exit radius) -> stays in MODIFIER_SECTOR, does NOT re-trigger
        val jitterBack = resolver.onMove(0f, 22f, haKey)
        assertEquals(PetalZone.MODIFIER_SECTOR, jitterBack.state.activeZone)
        assertFalse(jitterBack.stageChanged)
        assertEquals(1, jitterBack.state.stageIndex)

        // Jitter across 24f again while still locked -> does NOT increment to stage 2
        val jitterForward = resolver.onMove(0f, 26f, haKey)
        assertEquals(PetalZone.MODIFIER_SECTOR, jitterForward.state.activeZone)
        assertFalse(jitterForward.stageChanged)
        assertEquals(1, jitterForward.state.stageIndex)

        // Angular jitter from MODIFIER_SECTOR (160°) to 164° (< 6° hysteresis) -> stays in MODIFIER_SECTOR
        val (ax1, ay1) = pointAt(40f, 164f)
        val angleJitter = resolver.onMove(ax1, ay1, haKey)
        assertEquals(PetalZone.MODIFIER_SECTOR, angleJitter.state.activeZone)

        // Angular cross to 167° (>= 6° past 160°) -> transitions to PETAL_LEFT
        val (ax2, ay2) = pointAt(40f, 167f)
        val angleCross = resolver.onMove(ax2, ay2, haKey)
        assertEquals(PetalZone.PETAL_LEFT, angleCross.state.activeZone)

        // Angular jitter back across 160° -> e.g. 247° vs 248° boundary between UP and UP_LEFT
        val (upX, upY) = pointAt(40f, 270f)
        assertEquals(PetalZone.PETAL_UP, resolver.onMove(upX, upY, haKey).state.activeZone)
        val (edgeX, edgeY) = pointAt(40f, 244f) // 4° past 248° (< 6°)
        assertEquals(PetalZone.PETAL_UP, resolver.onMove(edgeX, edgeY, haKey).state.activeZone)
        val (crossX, crossY) = pointAt(40f, 241f) // 7° past 248° (>= 6°)
        assertEquals(PetalZone.PETAL_UP_LEFT, resolver.onMove(crossX, crossY, haKey).state.activeZone)
    }
}
