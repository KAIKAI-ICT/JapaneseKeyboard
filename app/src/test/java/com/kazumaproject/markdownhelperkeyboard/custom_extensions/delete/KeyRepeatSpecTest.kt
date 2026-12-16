package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyRepeatSpecTest {

    @Test
    fun repeatOnlyContinuesWhilePressedInTapStage() {
        assertTrue(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = true, activeStage = DeleteKeyFlickStage.TAP))
        assertFalse(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = false, activeStage = DeleteKeyFlickStage.TAP))
        assertFalse(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = true, activeStage = DeleteKeyFlickStage.SHORT_LEFT))
        assertFalse(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = true, activeStage = DeleteKeyFlickStage.LONG_LEFT))
        assertFalse(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = true, activeStage = DeleteKeyFlickStage.SHORT_UP))
        assertFalse(KeyRepeatSpec.shouldContinueDeleteRepeat(isPressed = true, activeStage = DeleteKeyFlickStage.SHORT_DOWN))
    }

    @Test
    fun tapReleaseSkipsExtraDeleteIfRepeatAlreadyRan() {
        assertFalse(KeyRepeatSpec.shouldTriggerDeleteOnRelease(DeleteKeyFlickStage.TAP, didRepeat = true))
        assertTrue(KeyRepeatSpec.shouldTriggerDeleteOnRelease(DeleteKeyFlickStage.TAP, didRepeat = false))
    }

    @Test
    fun flickReleaseExecutesEvenIfRepeatOccurredEarlier() {
        assertTrue(KeyRepeatSpec.shouldTriggerDeleteOnRelease(DeleteKeyFlickStage.SHORT_LEFT, didRepeat = true))
        assertTrue(KeyRepeatSpec.shouldTriggerDeleteOnRelease(DeleteKeyFlickStage.LONG_LEFT, didRepeat = true))
        assertTrue(KeyRepeatSpec.shouldTriggerDeleteOnRelease(DeleteKeyFlickStage.SHORT_DOWN, didRepeat = true))
    }

    @Test
    fun cursorRepeatGuardSkipsReleaseClickWhenRepeated() {
        assertTrue(KeyRepeatSpec.shouldTriggerActionOnRelease(didRepeat = false))
        assertFalse(KeyRepeatSpec.shouldTriggerActionOnRelease(didRepeat = true))
    }
}
