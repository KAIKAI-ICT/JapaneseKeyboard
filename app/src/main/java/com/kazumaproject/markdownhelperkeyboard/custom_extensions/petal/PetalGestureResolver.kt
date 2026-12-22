package com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class PetalZone {
    CENTER,
    PETAL_LEFT,
    PETAL_UP_LEFT,
    PETAL_UP,
    PETAL_UP_RIGHT,
    PETAL_RIGHT,
    MODIFIER_SECTOR
}

data class PetalStageLayout(
    val center: String,
    val left: String,
    val upLeft: String,
    val up: String,
    val upRight: String,
    val right: String
) {
    fun charFor(zone: PetalZone): String? = when (zone) {
        PetalZone.CENTER -> center
        PetalZone.PETAL_LEFT -> left
        PetalZone.PETAL_UP_LEFT -> upLeft
        PetalZone.PETAL_UP -> up
        PetalZone.PETAL_UP_RIGHT -> upRight
        PetalZone.PETAL_RIGHT -> right
        PetalZone.MODIFIER_SECTOR -> null
    }

    fun petalForIndex(index: Int): String = when (index.coerceIn(0, 4)) {
        0 -> left
        1 -> upLeft
        2 -> up
        3 -> upRight
        else -> right
    }
}

data class PetalKeySpec(
    val id: String,
    val label: String,
    val stages: List<PetalStageLayout>,
    val subHint: String = "",
    val digitHint: String = "",
    val rightToCenterChar: String? = null
) {
    init {
        require(stages.isNotEmpty()) { "PetalKeySpec must have at least one stage" }
    }

    val stageCount: Int get() = stages.size
    val supportsModifierCycle: Boolean get() = stages.size > 1

    fun layoutForStage(stageIndex: Int): PetalStageLayout =
        stages[stageIndex.coerceIn(0, stages.lastIndex)]

    fun charFor(stageIndex: Int, zone: PetalZone): String? =
        layoutForStage(stageIndex).charFor(zone)

    /**
     * Character shown in and committed by [PetalZone.CENTER].
     * On stage 0, returns [rightToCenterChar] when returning from [PetalZone.PETAL_RIGHT] if defined,
     * otherwise the key's base center character.
     * Once a modifier stage (>= 1) is active, returns the next stage's character
     * for [selectedVowelIndex] (e.g. 下→真ん中 = ぱ, 上下→真ん中 / 下上→真ん中 = ぷ).
     */
    fun centerCharFor(stageIndex: Int, selectedVowelIndex: Int): String {
        if (stageIndex == 0 && selectedVowelIndex == PetalGestureResolver.RIGHT_VOWEL_INDEX && !rightToCenterChar.isNullOrEmpty()) {
            return rightToCenterChar
        }
        if (stageIndex == 0 || !supportsModifierCycle) {
            return layoutForStage(0).center
        }
        val nextStage = (stageIndex + 1) % stageCount
        return layoutForStage(nextStage).petalForIndex(selectedVowelIndex)
    }

    fun modifierPreviewChar(stageIndex: Int, selectedVowelIndex: Int): String? {
        if (!supportsModifierCycle) return null
        val targetStage = if (stageIndex == 0) 1 else stageIndex
        return layoutForStage(targetStage).petalForIndex(selectedVowelIndex)
    }
}

object PetalKeyMaps {
    val ROW_KEYS: List<List<PetalKeySpec>> = listOf(
        listOf(
            PetalKeySpec(
                id = "a",
                label = "あ",
                subHint = "いうえお",
                digitHint = "1",
                stages = listOf(
                    PetalStageLayout("あ", "あ", "い", "う", "え", "お"),
                    PetalStageLayout("ぁ", "ぁ", "ぃ", "ぅ", "ぇ", "ぉ"),
                    PetalStageLayout("ゔ", "ゔ", "ぃ", "ゔ", "ぇ", "ぉ")
                )
            ),
            PetalKeySpec(
                id = "ka",
                label = "か",
                subHint = "きくけこ",
                digitHint = "2",
                stages = listOf(
                    PetalStageLayout("か", "か", "き", "く", "け", "こ"),
                    PetalStageLayout("が", "が", "ぎ", "ぐ", "げ", "ご")
                )
            ),
            PetalKeySpec(
                id = "sa",
                label = "さ",
                subHint = "しすせそ",
                digitHint = "3",
                stages = listOf(
                    PetalStageLayout("さ", "さ", "し", "す", "せ", "そ"),
                    PetalStageLayout("ざ", "ざ", "じ", "ず", "ぜ", "ぞ")
                )
            )
        ),
        listOf(
            PetalKeySpec(
                id = "ta",
                label = "た",
                subHint = "ちつてと",
                digitHint = "4",
                stages = listOf(
                    PetalStageLayout("た", "た", "ち", "つ", "て", "と"),
                    PetalStageLayout("だ", "だ", "ぢ", "づ", "で", "ど"),
                    PetalStageLayout("っ", "っ", "ち", "っ", "て", "と")
                )
            ),
            PetalKeySpec(
                id = "na",
                label = "な",
                subHint = "にぬねの",
                digitHint = "5",
                stages = listOf(
                    PetalStageLayout("な", "な", "に", "ぬ", "ね", "の")
                )
            ),
            PetalKeySpec(
                id = "ha",
                label = "は",
                subHint = "ひふへほ",
                digitHint = "6",
                stages = listOf(
                    PetalStageLayout("は", "は", "ひ", "ふ", "へ", "ほ"),
                    PetalStageLayout("ば", "ば", "び", "ぶ", "べ", "ぼ"),
                    PetalStageLayout("ぱ", "ぱ", "ぴ", "ぷ", "ぺ", "ぽ")
                )
            )
        ),
        listOf(
            PetalKeySpec(
                id = "ma",
                label = "ま",
                subHint = "みむめも",
                digitHint = "7",
                stages = listOf(
                    PetalStageLayout("ま", "ま", "み", "む", "め", "も")
                )
            ),
            PetalKeySpec(
                id = "ya",
                label = "や",
                subHint = "「ゆ」よ",
                digitHint = "8",
                stages = listOf(
                    PetalStageLayout("や", "や", "「", "ゆ", "」", "よ"),
                    PetalStageLayout("ゃ", "ゃ", "「", "ゅ", "」", "ょ")
                )
            ),
            PetalKeySpec(
                id = "ra",
                label = "ら",
                subHint = "りるれろ",
                digitHint = "9",
                stages = listOf(
                    PetalStageLayout("ら", "ら", "り", "る", "れ", "ろ")
                )
            )
        )
    )

    val WA_KEY = PetalKeySpec(
        id = "wa",
        label = "わ",
        subHint = "をんー",
        digitHint = "0",
        stages = listOf(
            PetalStageLayout("わ", "わ", "を", "ん", "〜", "ー"),
            PetalStageLayout("ゎ", "ゎ", "を", "ん", "〜", "ー")
        )
    )

    val PUNCT_KEY = PetalKeySpec(
        id = "punct",
        label = "、。",
        subHint = "。?!…",
        rightToCenterChar = "…",
        stages = listOf(
            PetalStageLayout("、", "、", "。", "？", "！", "・")
        )
    )

    private val ALL_BY_ID: Map<String, PetalKeySpec> =
        (ROW_KEYS.flatten() + WA_KEY + PUNCT_KEY).associateBy { it.id }

    fun findById(id: String): PetalKeySpec? = ALL_BY_ID[id]
}

data class PetalGestureState(
    val activeZone: PetalZone = PetalZone.CENTER,
    val stageIndex: Int = 0,
    val selectedVowelIndex: Int = 0
)

data class PetalMoveResult(
    val state: PetalGestureState,
    val stageChanged: Boolean
)

/**
 * Pure Kotlin state machine for radial single-stroke petal input.
 *
 * Angle convention (screen coordinates: +x right, +y down, normalized to [0, 360)):
 * - MODIFIER_SECTOR: [40°, 140°] (100° bottom fan centered at 90°)
 * - PETAL_LEFT:      (140°, 204°] (64°)
 * - PETAL_UP_LEFT:   (204°, 248°] (44°)
 * - PETAL_UP:        (248°, 292°] (44°, centered at 270°)
 * - PETAL_UP_RIGHT:  (292°, 336°] (44°)
 * - PETAL_RIGHT:     (336°, 360°) U [0°, 40°) (64°)
 */
class PetalGestureResolver(
    private val centerRadiusPx: Float,
    private val radialHysteresisPx: Float = centerRadiusPx * 0.2f,
    private val angleHysteresisDeg: Float = 6f
) {
    private var currentZone: PetalZone = PetalZone.CENTER
    private var stageIndex: Int = 0
    private var selectedVowelIndex: Int = 0
    private var inModifierSector: Boolean = false

    fun reset() {
        currentZone = PetalZone.CENTER
        stageIndex = 0
        selectedVowelIndex = 0
        inModifierSector = false
    }

    fun onDown(): PetalGestureState {
        reset()
        return PetalGestureState(
            activeZone = currentZone,
            stageIndex = stageIndex,
            selectedVowelIndex = selectedVowelIndex
        )
    }

    fun onMove(deltaX: Float, deltaY: Float, spec: PetalKeySpec): PetalMoveResult {
        val nextZone = resolveNextZone(deltaX, deltaY)
        currentZone = nextZone

        vowelIndexForZone(nextZone)?.let { idx ->
            selectedVowelIndex = idx
        }

        var stageChanged = false
        if (nextZone == PetalZone.MODIFIER_SECTOR) {
            if (!inModifierSector) {
                inModifierSector = true
                if (spec.supportsModifierCycle) {
                    stageIndex = (stageIndex + 1) % spec.stageCount
                    stageChanged = true
                } else {
                    selectedVowelIndex = 0
                }
            }
        } else {
            inModifierSector = false
        }

        return PetalMoveResult(
            state = PetalGestureState(
                activeZone = currentZone,
                stageIndex = stageIndex,
                selectedVowelIndex = selectedVowelIndex
            ),
            stageChanged = stageChanged
        )
    }

    /**
     * Resolves the committed character upon finger release.
     * - [PetalZone.MODIFIER_SECTOR]: commits the active stage's character for [selectedVowelIndex]
     *   (defaults to 0 / left petal, so 下 = ば, 上下 = ぶ), or `null` for non-modifiable keys.
     * - [PetalZone.CENTER]: commits [PetalKeySpec.rightToCenterChar] when returning from right on stage 0,
     *   base center on stage 0 otherwise, or the next stage's character for [selectedVowelIndex]
     *   when a modifier stage is active (e.g. 下真ん中 = ぱ, 下上真ん中 / 上下真ん中 = ぷ).
     * - Upper petals: commits that petal's character in the active stage.
     */
    fun onUp(deltaX: Float, deltaY: Float, spec: PetalKeySpec): String? {
        val result = onMove(deltaX, deltaY, spec)
        val state = result.state
        val committed = when (state.activeZone) {
            PetalZone.MODIFIER_SECTOR -> {
                if (spec.supportsModifierCycle) {
                    spec.layoutForStage(state.stageIndex).petalForIndex(state.selectedVowelIndex)
                } else {
                    null
                }
            }
            PetalZone.CENTER -> spec.centerCharFor(state.stageIndex, state.selectedVowelIndex)
            else -> spec.charFor(state.stageIndex, state.activeZone)
        }
        reset()
        return committed
    }

    private fun vowelIndexForZone(zone: PetalZone): Int? = when (zone) {
        PetalZone.PETAL_LEFT -> 0
        PetalZone.PETAL_UP_LEFT -> 1
        PetalZone.PETAL_UP -> 2
        PetalZone.PETAL_UP_RIGHT -> 3
        PetalZone.PETAL_RIGHT -> RIGHT_VOWEL_INDEX
        PetalZone.CENTER, PetalZone.MODIFIER_SECTOR -> null
    }

    private fun resolveNextZone(deltaX: Float, deltaY: Float): PetalZone {
        val distance = hypot(deltaX, deltaY)
        val exitCenterRadius = (centerRadiusPx - radialHysteresisPx).coerceAtLeast(1f)

        if (currentZone == PetalZone.CENTER) {
            if (distance < centerRadiusPx) {
                return PetalZone.CENTER
            }
        } else {
            if (distance <= exitCenterRadius) {
                return PetalZone.CENTER
            }
        }

        val angleDeg = normalizeAngleDeg(atan2(deltaY.toDouble(), deltaX.toDouble()) * 180.0 / PI)
        val rawZone = classifyAngleDeg(angleDeg)
        if (currentZone == PetalZone.CENTER || rawZone == currentZone) {
            return rawZone
        }

        val angularGap = angularDistanceToZoneDeg(angleDeg, currentZone)
        return if (angularGap < angleHysteresisDeg) currentZone else rawZone
    }

    companion object {
        const val RIGHT_VOWEL_INDEX = 4
        const val MODIFIER_MIN_DEG = 40f
        const val MODIFIER_MAX_DEG = 140f
        const val LEFT_MAX_DEG = 204f
        const val UP_LEFT_MAX_DEG = 248f
        const val UP_MAX_DEG = 292f
        const val UP_RIGHT_MAX_DEG = 336f

        fun defaultCenterRadiusPx(flickSensitivityDp: Float, density: Float): Float =
            (flickSensitivityDp * 0.75f).coerceIn(18f, 36f) * density

        fun normalizeAngleDeg(deg: Double): Float {
            var m = (deg % 360.0).toFloat()
            if (m < 0f) m += 360f
            return if (m >= 360f) 0f else m
        }

        fun classifyAngleDeg(angleDeg: Float): PetalZone {
            val a = normalizeAngleDeg(angleDeg.toDouble())
            return when {
                a in MODIFIER_MIN_DEG..MODIFIER_MAX_DEG -> PetalZone.MODIFIER_SECTOR
                a > MODIFIER_MAX_DEG && a <= LEFT_MAX_DEG -> PetalZone.PETAL_LEFT
                a > LEFT_MAX_DEG && a <= UP_LEFT_MAX_DEG -> PetalZone.PETAL_UP_LEFT
                a > UP_LEFT_MAX_DEG && a <= UP_MAX_DEG -> PetalZone.PETAL_UP
                a > UP_MAX_DEG && a <= UP_RIGHT_MAX_DEG -> PetalZone.PETAL_UP_RIGHT
                else -> PetalZone.PETAL_RIGHT
            }
        }

        fun angularDistanceToZoneDeg(angleDeg: Float, zone: PetalZone): Float {
            val a = normalizeAngleDeg(angleDeg.toDouble())
            return when (zone) {
                PetalZone.CENTER -> 0f
                PetalZone.MODIFIER_SECTOR -> intervalDistance(a, MODIFIER_MIN_DEG, MODIFIER_MAX_DEG)
                PetalZone.PETAL_LEFT -> intervalDistance(a, MODIFIER_MAX_DEG, LEFT_MAX_DEG)
                PetalZone.PETAL_UP_LEFT -> intervalDistance(a, LEFT_MAX_DEG, UP_LEFT_MAX_DEG)
                PetalZone.PETAL_UP -> intervalDistance(a, UP_LEFT_MAX_DEG, UP_MAX_DEG)
                PetalZone.PETAL_UP_RIGHT -> intervalDistance(a, UP_MAX_DEG, UP_RIGHT_MAX_DEG)
                PetalZone.PETAL_RIGHT -> {
                    val distRightUpper = intervalDistance(a, UP_RIGHT_MAX_DEG, 360f)
                    val distRightLower = intervalDistance(a, 0f, MODIFIER_MIN_DEG)
                    minOf(distRightUpper, distRightLower)
                }
            }
        }

        private fun intervalDistance(angle: Float, start: Float, end: Float): Float {
            if (angle in start..end) return 0f
            val dStart = shortestCircleDiff(angle, start)
            val dEnd = shortestCircleDiff(angle, end)
            return minOf(dStart, dEnd)
        }

        private fun shortestCircleDiff(a: Float, b: Float): Float {
            val diff = abs(a - b) % 360f
            return if (diff > 180f) 360f - diff else diff
        }
    }
}

/**
 * Pure Kotlin state tracker for delaying the radial flower overlay until
 * either [SHOW_DELAY_MS] elapses while held or the finger leaves [PetalZone.CENTER].
 * Once shown for a press, it remains visible until release or cancel.
 */
class PetalOverlayVisibilityController {
    var isPressed: Boolean = false
        private set
    var isOverlayVisible: Boolean = false
        private set
    var pressToken: Int = 0
        private set

    fun onDown(): Int {
        isPressed = true
        isOverlayVisible = false
        pressToken += 1
        return pressToken
    }

    fun onDelayElapsed(token: Int): Boolean {
        if (!isPressed || token != pressToken) return false
        isOverlayVisible = true
        return true
    }

    fun onMove(activeZone: PetalZone): Boolean {
        if (!isPressed) return false
        if (activeZone != PetalZone.CENTER) {
            isOverlayVisible = true
        }
        return isOverlayVisible
    }

    fun onReleaseOrCancel() {
        isPressed = false
        isOverlayVisible = false
    }

    companion object {
        const val SHOW_DELAY_MS = 120L
    }
}

/**
 * Shared dimensions and vertical top-edge clamping for the radial petal overlay.
 */
object PetalOverlayLayoutSpec {
    const val OVERLAY_SIZE_DP = 168f
    const val OUTER_RADIUS_RATIO = 0.46f
    const val PETAL_RADIUS_DP = 54f

    val outerRadiusDp: Float
        get() = OVERLAY_SIZE_DP * OUTER_RADIUS_RATIO

    /**
     * Returns the downward vertical shift (in dp) required so the top of the radial
     * overlay circle stays at or below y = 0 (the top edge of the keyboard window).
     */
    fun computeTopClampShiftDp(
        centerFromKeyboardTopDp: Float,
        overlaySizeDp: Float = OVERLAY_SIZE_DP
    ): Float {
        val radiusDp = overlaySizeDp * OUTER_RADIUS_RATIO
        return (radiusDp - centerFromKeyboardTopDp).coerceAtLeast(0f)
    }
}
