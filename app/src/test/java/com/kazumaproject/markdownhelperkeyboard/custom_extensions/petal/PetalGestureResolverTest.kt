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
    fun digitHintsMatchTenKeyNumbers() {
        val expected = mapOf(
            "a" to "1",
            "ka" to "2",
            "sa" to "3",
            "ta" to "4",
            "na" to "5",
            "ha" to "6",
            "ma" to "7",
            "ya" to "8",
            "ra" to "9",
            "wa" to "0",
            "punct" to ""
        )
        for ((id, digit) in expected) {
            assertEquals("Unexpected digitHint for $id", digit, PetalKeyMaps.findById(id)!!.digitHint)
        }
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
        assertEquals(PetalZone.MODIFIER_SECTOR, PetalGestureResolver.classifyAngleDeg(40f))
        assertEquals(PetalZone.MODIFIER_SECTOR, PetalGestureResolver.classifyAngleDeg(140f))
        assertEquals(PetalZone.PETAL_LEFT, PetalGestureResolver.classifyAngleDeg(141f))
        assertEquals(PetalZone.PETAL_LEFT, PetalGestureResolver.classifyAngleDeg(204f))
        assertEquals(PetalZone.PETAL_UP_LEFT, PetalGestureResolver.classifyAngleDeg(205f))
        assertEquals(PetalZone.PETAL_UP_LEFT, PetalGestureResolver.classifyAngleDeg(248f))
        assertEquals(PetalZone.PETAL_UP, PetalGestureResolver.classifyAngleDeg(249f))
        assertEquals(PetalZone.PETAL_UP, PetalGestureResolver.classifyAngleDeg(292f))
        assertEquals(PetalZone.PETAL_UP_RIGHT, PetalGestureResolver.classifyAngleDeg(293f))
        assertEquals(PetalZone.PETAL_UP_RIGHT, PetalGestureResolver.classifyAngleDeg(336f))
        assertEquals(PetalZone.PETAL_RIGHT, PetalGestureResolver.classifyAngleDeg(337f))
        assertEquals(PetalZone.PETAL_RIGHT, PetalGestureResolver.classifyAngleDeg(39f))
    }

    @Test
    fun taRowDownFlickProducesDaAndCenterProducesSmallTsuForTsuVowel() {
        val taKey = PetalKeyMaps.findById("ta")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f, radialHysteresisPx = 4f)

        // Straight Down flick + Release => "だ" (default vowel 0 = left)
        resolver.onDown()
        val enterMod1 = resolver.onMove(0f, 36f, taKey)
        assertTrue(enterMod1.stageChanged)
        assertEquals(1, enterMod1.state.stageIndex)
        assertEquals(0, enterMod1.state.selectedVowelIndex)
        assertEquals(PetalZone.MODIFIER_SECTOR, enterMod1.state.activeZone)
        assertEquals("だ", resolver.onUp(0f, 36f, taKey))

        // Up (つ) -> Down => "づ"
        resolver.onDown()
        resolver.onMove(0f, -50f, taKey)
        assertEquals("づ", resolver.onUp(0f, 36f, taKey))

        // Up (つ) -> Down -> Center => "っ"
        resolver.onDown()
        resolver.onMove(0f, -50f, taKey)
        resolver.onMove(0f, 36f, taKey)
        assertEquals("っ", resolver.onUp(0f, 0f, taKey))

        // Down -> Up (づ) -> Center => "っ"
        resolver.onDown()
        resolver.onMove(0f, 36f, taKey)
        resolver.onMove(0f, -50f, taKey)
        assertEquals("っ", resolver.onUp(0f, 0f, taKey))

        // Down -> Up -> Down + Release => "っ"
        resolver.onDown()
        resolver.onMove(0f, 36f, taKey)
        resolver.onMove(0f, -50f, taKey)
        val enterMod2 = resolver.onMove(0f, 36f, taKey)
        assertTrue(enterMod2.stageChanged)
        assertEquals(2, enterMod2.state.stageIndex)
        assertEquals("っ", resolver.onUp(0f, 36f, taKey))

        // Down -> Up-Right petal => "で"
        resolver.onDown()
        resolver.onMove(0f, 36f, taKey)
        val (dx, dy) = pointAt(50f, 315f)
        assertEquals("で", resolver.onUp(dx, dy, taKey))
    }

    @Test
    fun haRowSupportsDownBaDownCenterPaUpDownBuAndCenterPuPaths() {
        val haKey = PetalKeyMaps.findById("ha")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f, radialHysteresisPx = 4f)

        // 下 -> ば (default vowel 0 = left)
        resolver.onDown()
        val down1 = resolver.onMove(0f, 36f, haKey)
        assertTrue(down1.stageChanged)
        assertEquals(1, down1.state.stageIndex)
        assertEquals("ぱ", haKey.centerCharFor(down1.state.stageIndex, down1.state.selectedVowelIndex))
        assertEquals("ば", resolver.onUp(0f, 36f, haKey))

        // した真ん中 (Down -> Center) -> ぱ
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey)
        assertEquals("ぱ", resolver.onUp(0f, 0f, haKey))

        // 上下 (Up -> Down) -> ぶ
        resolver.onDown()
        resolver.onMove(0f, -50f, haKey)
        assertEquals("ぶ", resolver.onUp(0f, 36f, haKey))

        // 上下真ん中 (Up -> Down -> Center) -> ぷ
        resolver.onDown()
        resolver.onMove(0f, -50f, haKey)
        resolver.onMove(0f, 36f, haKey)
        assertEquals("ぷ", resolver.onUp(0f, 0f, haKey))

        // 下上真ん中 (Down -> Up -> Center) -> ぷ (also verify preview while on Up: petal=ぶ, center=ぷ)
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey)
        val atUp = resolver.onMove(0f, -50f, haKey)
        assertFalse(atUp.stageChanged)
        assertEquals(PetalZone.PETAL_UP, atUp.state.activeZone)
        assertEquals(1, atUp.state.stageIndex)
        assertEquals("ぶ", haKey.charFor(atUp.state.stageIndex, atUp.state.activeZone))
        assertEquals("ぷ", haKey.centerCharFor(atUp.state.stageIndex, atUp.state.selectedVowelIndex))
        assertEquals("ぷ", resolver.onUp(0f, 0f, haKey))

        // 下上 (Down -> Up) -> ぶ
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey)
        assertEquals("ぶ", resolver.onUp(0f, -50f, haKey))

        // Down -> Up -> Down -> ぷ (2nd modifier entry preserves selected vowel 2)
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey)
        resolver.onMove(0f, -50f, haKey)
        val down2 = resolver.onMove(0f, 36f, haKey)
        assertTrue(down2.stageChanged)
        assertEquals(2, down2.state.stageIndex)
        assertEquals("ぷ", resolver.onUp(0f, 36f, haKey))

        // Move to right petal (0°) from stage 2 and lift -> commits "ぽ"
        resolver.onDown()
        resolver.onMove(0f, 36f, haKey)
        resolver.onMove(0f, 10f, haKey)
        resolver.onMove(0f, 36f, haKey)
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

        // あ row: Down -> "ぁ", Down -> Center -> "ゔ"(U+3094), Up -> Down -> Center -> "ゔ", Down -> Up -> Down -> "ゔ"
        val aKey = PetalKeyMaps.findById("a")!!
        resolver.onDown()
        val aDown = resolver.onMove(0f, 36f, aKey)
        assertEquals("\u3094", aKey.centerCharFor(aDown.state.stageIndex, aDown.state.selectedVowelIndex))
        assertEquals("ぁ", resolver.onUp(0f, 36f, aKey))

        resolver.onDown()
        resolver.onMove(0f, 36f, aKey)
        assertEquals("\u3094", resolver.onUp(0f, 0f, aKey))

        resolver.onDown()
        resolver.onMove(0f, -50f, aKey)
        resolver.onMove(0f, 36f, aKey)
        assertEquals("\u3094", resolver.onUp(0f, 0f, aKey))

        resolver.onDown()
        resolver.onMove(0f, 36f, aKey)
        resolver.onMove(0f, -50f, aKey)
        assertEquals("\u3094", resolver.onUp(0f, 36f, aKey))
        assertEquals('\u3094', aKey.layoutForStage(2).center[0])
        assertEquals('\u3094', aKey.layoutForStage(2).left[0])
        assertEquals('\u3094', aKey.layoutForStage(2).up[0])

        // た row: Down -> "だ", Down -> Center -> "っ"
        val taKey = PetalKeyMaps.findById("ta")!!
        resolver.onDown()
        val taDown = resolver.onMove(0f, 36f, taKey)
        assertEquals("っ", taKey.centerCharFor(taDown.state.stageIndex, taDown.state.selectedVowelIndex))
        assertEquals("っ", resolver.onUp(0f, 0f, taKey))

        // や row: 清音 -> 小書き
        val yaKey = PetalKeyMaps.findById("ya")!!
        resolver.onDown()
        resolver.onMove(0f, 36f, yaKey)
        assertEquals("ゅ", resolver.onUp(0f, -50f, yaKey))
        resolver.onDown()
        assertEquals("ゃ", resolver.onUp(0f, 36f, yaKey))

        // わ row: 清音 -> 小書き、右上 = "〜"、右 = "ー"
        val waKey = PetalKeyMaps.findById("wa")!!
        resolver.onDown()
        assertEquals("ゎ", resolver.onUp(0f, 36f, waKey))
        val (waUrX, waUrY) = pointAt(50f, 315f)
        resolver.onDown()
        assertEquals("〜", resolver.onUp(waUrX, waUrY, waKey))
        val (waRX, waRY) = pointAt(50f, 0f)
        resolver.onDown()
        assertEquals("ー", resolver.onUp(waRX, waRY, waKey))

        // な row: no modifier cycle (stageChanged = false, stays stage 0)
        val naKey = PetalKeyMaps.findById("na")!!
        resolver.onDown()
        val naMod = resolver.onMove(0f, 36f, naKey)
        assertFalse(naMod.stageChanged)
        assertEquals(0, naMod.state.stageIndex)
        assertEquals("ぬ", resolver.onUp(0f, -50f, naKey))
    }

    @Test
    fun releasingInsideModifierSectorCancelsOnlyForUnmodifiableKeys() {
        val kaKey = PetalKeyMaps.findById("ka")!!
        val naKey = PetalKeyMaps.findById("na")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f)

        // Modifiable key commits its voiced form when released in modifier sector
        resolver.onDown()
        resolver.onMove(0f, 40f, kaKey)
        assertEquals("が", resolver.onUp(0f, 40f, kaKey))

        // Non-modifiable key still cancels when released in bottom modifier sector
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

        // Angular jitter from MODIFIER_SECTOR (140°) to 144° (< 6° hysteresis) -> stays in MODIFIER_SECTOR
        val (ax1, ay1) = pointAt(40f, 144f)
        val angleJitter = resolver.onMove(ax1, ay1, haKey)
        assertEquals(PetalZone.MODIFIER_SECTOR, angleJitter.state.activeZone)

        // Angular cross to 147° (>= 6° past 140°) -> transitions to PETAL_LEFT
        val (ax2, ay2) = pointAt(40f, 147f)
        val angleCross = resolver.onMove(ax2, ay2, haKey)
        assertEquals(PetalZone.PETAL_LEFT, angleCross.state.activeZone)

        // Return to MODIFIER_SECTOR and verify right boundary (40°) hysteresis
        val (downX, downY) = pointAt(40f, 90f)
        assertEquals(PetalZone.MODIFIER_SECTOR, resolver.onMove(downX, downY, haKey).state.activeZone)
        val (rx1, ry1) = pointAt(40f, 36f) // 4° past 40° (< 6°) -> stays in MODIFIER_SECTOR
        assertEquals(PetalZone.MODIFIER_SECTOR, resolver.onMove(rx1, ry1, haKey).state.activeZone)
        val (rx2, ry2) = pointAt(40f, 33f) // 7° past 40° (>= 6°) -> transitions to PETAL_RIGHT
        assertEquals(PetalZone.PETAL_RIGHT, resolver.onMove(rx2, ry2, haKey).state.activeZone)

        // Angular jitter back across 248° boundary between UP and UP_LEFT
        val (upX, upY) = pointAt(40f, 270f)
        assertEquals(PetalZone.PETAL_UP, resolver.onMove(upX, upY, haKey).state.activeZone)
        val (edgeX, edgeY) = pointAt(40f, 244f) // 4° past 248° (< 6°)
        assertEquals(PetalZone.PETAL_UP, resolver.onMove(edgeX, edgeY, haKey).state.activeZone)
        val (crossX, crossY) = pointAt(40f, 241f) // 7° past 248° (>= 6°)
        assertEquals(PetalZone.PETAL_UP_LEFT, resolver.onMove(crossX, crossY, haKey).state.activeZone)
    }

    @Test
    fun punctKeyRightThenCenterOutputsEllipsis() {
        val punctKey = PetalKeyMaps.findById("punct")!!
        val resolver = PetalGestureResolver(centerRadiusPx = 24f)

        assertEquals("…", punctKey.rightToCenterChar)
        assertNull(PetalKeyMaps.findById("a")!!.rightToCenterChar)

        // Tap center directly -> "、"
        resolver.onDown()
        assertEquals("、", resolver.onUp(0f, 0f, punctKey))

        // Right -> release commits "・", while center preview displays "…"
        resolver.onDown()
        val (rx, ry) = pointAt(50f, 0f)
        val atRight = resolver.onMove(rx, ry, punctKey)
        assertEquals(PetalZone.PETAL_RIGHT, atRight.state.activeZone)
        assertEquals("・", punctKey.charFor(atRight.state.stageIndex, atRight.state.activeZone))
        assertEquals("…", punctKey.centerCharFor(atRight.state.stageIndex, atRight.state.selectedVowelIndex))
        assertEquals("・", resolver.onUp(rx, ry, punctKey))

        // Right -> Center -> release commits "…"
        resolver.onDown()
        resolver.onMove(rx, ry, punctKey)
        val backCenter = resolver.onMove(0f, 0f, punctKey)
        assertEquals(PetalZone.CENTER, backCenter.state.activeZone)
        assertEquals("…", punctKey.centerCharFor(backCenter.state.stageIndex, backCenter.state.selectedVowelIndex))
        assertEquals("…", resolver.onUp(0f, 0f, punctKey))

        // Right -> Up -> Center commits "、" (switched away from right)
        resolver.onDown()
        resolver.onMove(rx, ry, punctKey)
        resolver.onMove(0f, -50f, punctKey)
        assertEquals("、", resolver.onUp(0f, 0f, punctKey))

        // Right -> Bottom (cancel) -> Center commits "、"
        resolver.onDown()
        resolver.onMove(rx, ry, punctKey)
        resolver.onMove(0f, 50f, punctKey)
        assertEquals("、", resolver.onUp(0f, 0f, punctKey))

        // Bottom sector [40°, 140°] cancels
        listOf(40f, 55f, 90f, 125f, 140f).forEach { deg ->
            resolver.onDown()
            val (dx, dy) = pointAt(50f, deg)
            assertEquals(PetalZone.MODIFIER_SECTOR, resolver.onMove(dx, dy, punctKey).state.activeZone)
            assertNull("Expected cancel at $deg°", resolver.onUp(dx, dy, punctKey))
        }

        // Shallow angles below horizontal now resolve to right ("・") and left ("、")
        val (lowRX, lowRY) = pointAt(50f, 30f)
        resolver.onDown()
        assertEquals("・", resolver.onUp(lowRX, lowRY, punctKey))
        val (lowLX, lowLY) = pointAt(50f, 150f)
        resolver.onDown()
        assertEquals("、", resolver.onUp(lowLX, lowLY, punctKey))

        // Upper petals remain unchanged
        val upperCases = listOf(180f to "、", 225f to "。", 270f to "？", 315f to "！", 0f to "・")
        for ((deg, expected) in upperCases) {
            resolver.onDown()
            val (dx, dy) = pointAt(50f, deg)
            assertEquals("Unexpected char at $deg°", expected, resolver.onUp(dx, dy, punctKey))
        }
    }

    @Test
    fun downToRightAndLeftEasilyProduceYoZoBoAndWa() {
        val resolver = PetalGestureResolver(centerRadiusPx = 24f, radialHysteresisPx = 4f, angleHysteresisDeg = 6f)
        val (downX, downY) = pointAt(45f, 90f)
        val (lowerRightX, lowerRightY) = pointAt(50f, 25f) // below horizontal, past 40° - 6° = 34°
        val (lowerRightEdgeX, lowerRightEdgeY) = pointAt(50f, 30f)
        val (lowerLeftX, lowerLeftY) = pointAt(50f, 155f) // below horizontal, past 140° + 6° = 146°

        // や: 下→右(25°, 30°) = ょ
        val yaKey = PetalKeyMaps.findById("ya")!!
        resolver.onDown()
        resolver.onMove(downX, downY, yaKey)
        assertEquals("ょ", resolver.onUp(lowerRightX, lowerRightY, yaKey))

        resolver.onDown()
        resolver.onMove(downX, downY, yaKey)
        assertEquals("ょ", resolver.onUp(lowerRightEdgeX, lowerRightEdgeY, yaKey))

        // さ: 下→右(25°) = ぞ
        val saKey = PetalKeyMaps.findById("sa")!!
        resolver.onDown()
        resolver.onMove(downX, downY, saKey)
        assertEquals("ぞ", resolver.onUp(lowerRightX, lowerRightY, saKey))

        // は: 下→右(25°) = ぼ
        val haKey = PetalKeyMaps.findById("ha")!!
        resolver.onDown()
        resolver.onMove(downX, downY, haKey)
        assertEquals("ぼ", resolver.onUp(lowerRightX, lowerRightY, haKey))

        // わ: 下→左(155°) = ゎ
        val waKey = PetalKeyMaps.findById("wa")!!
        resolver.onDown()
        resolver.onMove(downX, downY, waKey)
        assertEquals("ゎ", resolver.onUp(lowerLeftX, lowerLeftY, waKey))
    }

    @Test
    fun overlayVisibilityWaitsFor120msOrCenterExitAndStaysVisibleUntilRelease() {
        assertEquals(120L, PetalOverlayVisibilityController.SHOW_DELAY_MS)
        val controller = PetalOverlayVisibilityController()

        // Quick tap: pressed immediately, overlay stays hidden until release
        val tapToken = controller.onDown()
        assertTrue(controller.isPressed)
        assertFalse(controller.isOverlayVisible)
        assertFalse(controller.onMove(PetalZone.CENTER))
        controller.onReleaseOrCancel()
        assertFalse(controller.isPressed)
        assertFalse(controller.isOverlayVisible)
        // Stale timer firing after release must not reveal overlay
        assertFalse(controller.onDelayElapsed(tapToken))
        assertFalse(controller.isOverlayVisible)

        // Hold >= 120ms: overlay shows on timer and remains visible even on center
        val holdToken = controller.onDown()
        assertFalse(controller.onDelayElapsed(tapToken)) // old token ignored
        assertTrue(controller.onDelayElapsed(holdToken))
        assertTrue(controller.isOverlayVisible)
        assertTrue(controller.onMove(PetalZone.CENTER))
        controller.onReleaseOrCancel()
        assertFalse(controller.isOverlayVisible)

        // Immediate slide out of center before 120ms: overlay shows immediately and stays visible on return
        controller.onDown()
        assertFalse(controller.isOverlayVisible)
        assertTrue(controller.onMove(PetalZone.PETAL_RIGHT))
        assertTrue(controller.isOverlayVisible)
        assertTrue(controller.onMove(PetalZone.CENTER))
        assertTrue(controller.isOverlayVisible)
        controller.onReleaseOrCancel()
        assertFalse(controller.isOverlayVisible)
    }

    @Test
    fun overlayTopClampPreventsClippingAtKeyboardTopEdge() {
        val radiusDp = PetalOverlayLayoutSpec.outerRadiusDp
        assertEquals(168f * 0.46f, radiusDp, 0.001f)

        // Single-row candidate bar (48dp) + 4dp spacer + half of 52dp key (26dp) = 78dp > 77.28dp -> no shift needed
        assertEquals(0f, PetalOverlayLayoutSpec.computeTopClampShiftDp(centerFromKeyboardTopDp = 78f), 0.001f)

        // Two-row candidate bar (86dp) + 4dp + 26dp = 116dp -> no shift needed
        assertEquals(0f, PetalOverlayLayoutSpec.computeTopClampShiftDp(centerFromKeyboardTopDp = 116f), 0.001f)

        // Minimum key height (40dp): 48 + 4 + 20 = 72dp < 77.28dp -> shifts down by exact deficit (5.28dp)
        val shiftMin = PetalOverlayLayoutSpec.computeTopClampShiftDp(centerFromKeyboardTopDp = 72f)
        assertEquals(radiusDp - 72f, shiftMin, 0.001f)
        assertTrue(72f + shiftMin - radiusDp >= 0f)
    }
}
