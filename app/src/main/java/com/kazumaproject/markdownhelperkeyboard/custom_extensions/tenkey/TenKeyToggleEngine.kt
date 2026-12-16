package com.kazumaproject.markdownhelperkeyboard.custom_extensions.tenkey

/**
 * Outcome of resolving a 12-key tap within [TenKeyToggleEngine].
 */
enum class ToggleCommitAction {
    /** Append [output] as a new composing character. */
    APPEND,

    /** Replace the previous composing character (from the same toggle sequence) with [output]. */
    REPLACE_LAST
}

data class ToggleTapResolution(
    val action: ToggleCommitAction,
    val output: String
)

/**
 * Pure Kotlin state machine for classic Japanese 12-key toggle (multi-tap) input
 * used in [com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle.TOGGLE_AND_FLICK].
 *
 * Designed after the toggle/flick hybrid input in JapaneseKeyboard (Sumire):
 * - Repeated taps on the same key within [timeoutMs] cycle through its non-empty candidates
 *   (e.g. あ → い → う → え → お → あ).
 * - Tapping a different key, exceeding [timeoutMs], flicking, or calling [advanceCursorSlot]
 *   finalizes the pending toggle slot so the next tap appends cleanly.
 */
class TenKeyToggleEngine(
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS
) {
    private var activeKeyId: String? = null
    private var activeStepIndex: Int = 0
    private var lastTapTimestampMs: Long = 0L

    fun isActive(): Boolean = activeKeyId != null

    fun reset() {
        activeKeyId = null
        activeStepIndex = 0
        lastTapTimestampMs = 0L
    }

    /**
     * Finalizes the current toggle slot (e.g. when the user taps the right-arrow cursor key
     * to type the next character from the same key row, such as 「あ」→「→」→「あ」=「ああ」).
     * Returns true if an active toggle slot was consumed/finalized.
     */
    fun advanceCursorSlot(): Boolean {
        if (activeKeyId == null) return false
        reset()
        return true
    }

    /**
     * Resolves a tap on [keyId] whose ordered toggle candidates are [candidates].
     * Non-blank distinct ordering is preserved (blank slots are skipped).
     */
    fun onTap(
        keyId: String,
        candidates: List<String>,
        nowMs: Long
    ): ToggleTapResolution? {
        val valid = candidates.filter { it.isNotEmpty() }
        if (valid.isEmpty()) {
            reset()
            return null
        }
        val withinWindow = activeKeyId == keyId && (nowMs - lastTapTimestampMs) in 0L..timeoutMs
        return if (withinWindow && valid.size > 1) {
            val nextIdx = (activeStepIndex + 1) % valid.size
            activeStepIndex = nextIdx
            lastTapTimestampMs = nowMs
            ToggleTapResolution(
                action = ToggleCommitAction.REPLACE_LAST,
                output = valid[nextIdx]
            )
        } else {
            activeKeyId = keyId
            activeStepIndex = 0
            lastTapTimestampMs = nowMs
            ToggleTapResolution(
                action = ToggleCommitAction.APPEND,
                output = valid[0]
            )
        }
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 950L

        /**
         * Builds the standard toggle cycle order for a 12-key button: Center -> Left -> Up -> Right -> Down.
         */
        fun buildCycleSequence(
            center: String,
            left: String,
            up: String,
            right: String,
            down: String
        ): List<String> = listOf(center, left, up, right, down).filter { it.isNotEmpty() }
    }
}
