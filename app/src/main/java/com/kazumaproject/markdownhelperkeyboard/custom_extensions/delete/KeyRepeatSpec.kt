package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage

/**
 * Pure Kotlin timing and state guard specification for continuous hold-to-repeat keys
 * (Delete key repeat alongside M1 flick stages, and Cursor Left/Right repeat).
 */
object KeyRepeatSpec {
    const val DELETE_INITIAL_DELAY_MS = 380L
    const val DELETE_REPEAT_INTERVAL_MS = 55L
    const val CURSOR_INITIAL_DELAY_MS = 380L
    const val CURSOR_REPEAT_INTERVAL_MS = 75L

    fun shouldContinueDeleteRepeat(
        isPressed: Boolean,
        activeStage: DeleteKeyFlickStage?
    ): Boolean = isPressed && activeStage == DeleteKeyFlickStage.TAP

    fun shouldTriggerDeleteOnRelease(
        finalStage: DeleteKeyFlickStage,
        didRepeat: Boolean
    ): Boolean = !(finalStage == DeleteKeyFlickStage.TAP && didRepeat)

    fun shouldTriggerActionOnRelease(didRepeat: Boolean): Boolean = !didRepeat
}
