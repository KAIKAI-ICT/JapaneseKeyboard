package com.kazumaproject.markdownhelperkeyboard.custom_extensions.position

enum class KeyboardHorizontalAlignment(val label: String) {
    LEFT("左寄せ"),
    CENTER("中央"),
    RIGHT("右寄せ")
}

enum class OneHandedMode(val label: String, val shortLabel: String) {
    OFF("標準", "標準"),
    RIGHT("右手モード", "右手"),
    LEFT("左手モード", "左手");

    fun nextCycled(): OneHandedMode = when (this) {
        OFF -> RIGHT
        RIGHT -> LEFT
        LEFT -> OFF
    }

    fun flipped(): OneHandedMode = when (this) {
        RIGHT -> LEFT
        LEFT -> RIGHT
        OFF -> RIGHT
    }
}

data class KeyboardPositionInsets(
    val startDp: Float,
    val endDp: Float,
    val bottomDp: Float
)

data class ResolvedKeyboardPosition(
    val outerInsets: KeyboardPositionInsets,
    val oneHandedMode: OneHandedMode,
    val gutterWidthDp: Float
) {
    val isOneHanded: Boolean get() = oneHandedMode != OneHandedMode.OFF
}

/**
 * Pure Kotlin layout position, one-handed mode, and gesture-clearance margin resolver
 * shared between the system IME service and the in-app typing sandbox.
 */
object KeyboardPositionSpec {
    const val MIN_BOTTOM_OFFSET_DP = 0f
    const val MAX_BOTTOM_OFFSET_DP = 80f
    const val DEFAULT_BOTTOM_OFFSET_DP = 16f

    const val MIN_SIDE_MARGIN_DP = 0f
    const val MAX_SIDE_MARGIN_DP = 40f
    const val DEFAULT_SIDE_MARGIN_DP = 0f

    const val ONE_HANDED_GUTTER_DP = 52f

    fun clampBottomOffsetDp(value: Float): Float =
        if (value.isNaN()) DEFAULT_BOTTOM_OFFSET_DP
        else value.coerceIn(MIN_BOTTOM_OFFSET_DP, MAX_BOTTOM_OFFSET_DP)

    fun clampSideMarginDp(value: Float): Float =
        if (value.isNaN()) DEFAULT_SIDE_MARGIN_DP
        else value.coerceIn(MIN_SIDE_MARGIN_DP, MAX_SIDE_MARGIN_DP)

    fun resolveInsets(
        bottomOffsetDp: Float,
        sideMarginDp: Float,
        alignment: KeyboardHorizontalAlignment
    ): KeyboardPositionInsets {
        val bottom = clampBottomOffsetDp(bottomOffsetDp)
        val side = clampSideMarginDp(sideMarginDp)
        return when (alignment) {
            KeyboardHorizontalAlignment.LEFT -> KeyboardPositionInsets(
                startDp = 0f,
                endDp = side,
                bottomDp = bottom
            )
            KeyboardHorizontalAlignment.CENTER -> KeyboardPositionInsets(
                startDp = side / 2f,
                endDp = side / 2f,
                bottomDp = bottom
            )
            KeyboardHorizontalAlignment.RIGHT -> KeyboardPositionInsets(
                startDp = side,
                endDp = 0f,
                bottomDp = bottom
            )
        }
    }

    fun resolveWithOneHanded(
        bottomOffsetDp: Float,
        sideMarginDp: Float,
        alignment: KeyboardHorizontalAlignment,
        oneHandedMode: OneHandedMode
    ): ResolvedKeyboardPosition {
        val base = resolveInsets(bottomOffsetDp, sideMarginDp, alignment)
        return when (oneHandedMode) {
            OneHandedMode.OFF -> ResolvedKeyboardPosition(
                outerInsets = base,
                oneHandedMode = OneHandedMode.OFF,
                gutterWidthDp = 0f
            )
            OneHandedMode.LEFT -> ResolvedKeyboardPosition(
                outerInsets = KeyboardPositionInsets(
                    startDp = base.startDp,
                    endDp = (base.endDp).coerceAtLeast(0f),
                    bottomDp = base.bottomDp
                ),
                oneHandedMode = OneHandedMode.LEFT,
                gutterWidthDp = ONE_HANDED_GUTTER_DP
            )
            OneHandedMode.RIGHT -> ResolvedKeyboardPosition(
                outerInsets = KeyboardPositionInsets(
                    startDp = (base.startDp).coerceAtLeast(0f),
                    endDp = base.endDp,
                    bottomDp = base.bottomDp
                ),
                oneHandedMode = OneHandedMode.RIGHT,
                gutterWidthDp = ONE_HANDED_GUTTER_DP
            )
        }
    }
}
