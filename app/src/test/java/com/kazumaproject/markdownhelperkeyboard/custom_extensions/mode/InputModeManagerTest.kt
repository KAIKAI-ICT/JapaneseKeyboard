package com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadCoordinator
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputModeManagerTest {

    @Test
    fun cycleModeVisitsOnlyEnabledModesInOrder() {
        val enabled = setOf(KeyboardInputMode.TENKEY_FLICK, KeyboardInputMode.QWERTY_ENGLISH)

        var mode = KeyboardInputMode.TENKEY_FLICK
        mode = InputModeManager.nextCycledMode(mode, enabled)
        assertEquals(KeyboardInputMode.QWERTY_ENGLISH, mode)

        mode = InputModeManager.nextCycledMode(mode, enabled)
        assertEquals(KeyboardInputMode.TENKEY_FLICK, mode)

        // Single enabled mode always stays on itself
        val single = setOf(KeyboardInputMode.QWERTY_ROMAJI)
        assertEquals(
            KeyboardInputMode.QWERTY_ROMAJI,
            InputModeManager.nextCycledMode(KeyboardInputMode.QWERTY_ROMAJI, single)
        )
    }

    @Test
    fun cannotDisableLastRemainingEnabledMode() {
        var enabled = InputModeManager.DEFAULT_ENABLED_MODES

        enabled = InputModeManager.setModeEnabled(enabled, KeyboardInputMode.CUSTOM, false)
        enabled = InputModeManager.setModeEnabled(enabled, KeyboardInputMode.GOJUON, false)
        enabled = InputModeManager.setModeEnabled(enabled, KeyboardInputMode.QWERTY_ROMAJI, false)
        enabled = InputModeManager.setModeEnabled(enabled, KeyboardInputMode.QWERTY_ENGLISH, false)

        assertEquals(setOf(KeyboardInputMode.TENKEY_FLICK), enabled)
        assertFalse(InputModeManager.canDisableMode(enabled, KeyboardInputMode.TENKEY_FLICK))
        assertTrue(InputModeManager.canDisableMode(enabled, KeyboardInputMode.QWERTY_ENGLISH))

        // Attempting to turn off the last mode is blocked
        val afterBlockedOff = InputModeManager.setModeEnabled(enabled, KeyboardInputMode.TENKEY_FLICK, false)
        assertEquals(setOf(KeyboardInputMode.TENKEY_FLICK), afterBlockedOff)

        // Turning on a second mode allows disabling the first afterwards
        val twoModes = InputModeManager.setModeEnabled(afterBlockedOff, KeyboardInputMode.QWERTY_ENGLISH, true)
        assertTrue(InputModeManager.canDisableMode(twoModes, KeyboardInputMode.TENKEY_FLICK))
        val onlyEnglish = InputModeManager.setModeEnabled(twoModes, KeyboardInputMode.TENKEY_FLICK, false)
        assertEquals(setOf(KeyboardInputMode.QWERTY_ENGLISH), onlyEnglish)
    }

    @Test
    fun fallsBackToFirstEnabledModeWhenCurrentOrSavedModeIsDisabled() {
        val enabled = setOf(KeyboardInputMode.QWERTY_ROMAJI, KeyboardInputMode.GOJUON)

        // Currently active mode (QWERTY_ENGLISH) was turned off -> fallback to first enabled (QWERTY_ROMAJI)
        assertEquals(
            KeyboardInputMode.QWERTY_ROMAJI,
            InputModeManager.resolveValidMode(
                candidateMode = KeyboardInputMode.QWERTY_ENGLISH,
                enabledModes = enabled
            )
        )

        // Startup decode with null defaults to all modes; empty/invalid falls back safely to TENKEY_FLICK
        assertEquals(InputModeManager.DEFAULT_ENABLED_MODES, InputModeManager.decodeEnabledModes(null))
        assertEquals(
            setOf(KeyboardInputMode.TENKEY_FLICK),
            InputModeManager.decodeEnabledModes(setOf("UNKNOWN_MODE"))
        )
        assertEquals(
            setOf(KeyboardInputMode.TENKEY_FLICK),
            InputModeManager.decodeEnabledModes(emptySet())
        )
    }

    @Test
    fun directSwitchIgnoresDisabledTargetModeAndNumberPadRemainsIndependent() {
        val enabled = setOf(KeyboardInputMode.TENKEY_FLICK, KeyboardInputMode.QWERTY_ROMAJI)

        // Pressing "ABC" (QWERTY_ENGLISH) when QWERTY_ENGLISH is disabled stays safely on TENKEY_FLICK
        assertEquals(
            KeyboardInputMode.TENKEY_FLICK,
            InputModeManager.resolveDirectSwitch(
                currentMode = KeyboardInputMode.TENKEY_FLICK,
                targetMode = KeyboardInputMode.QWERTY_ENGLISH,
                enabledModes = enabled
            )
        )

        // Pressing an enabled target succeeds
        assertEquals(
            KeyboardInputMode.QWERTY_ROMAJI,
            InputModeManager.resolveDirectSwitch(
                currentMode = KeyboardInputMode.TENKEY_FLICK,
                targetMode = KeyboardInputMode.QWERTY_ROMAJI,
                enabledModes = enabled
            )
        )

        // M6 NumberPad stays independent even when only 1 layout mode is enabled
        val onlyKana = setOf(KeyboardInputMode.TENKEY_FLICK)
        val validBase = InputModeManager.resolveValidMode(KeyboardInputMode.QWERTY_ENGLISH, onlyKana)
        val numPad = NumberPadCoordinator(initialMode = validBase)
        assertTrue(numPad.toggleNumberPad(hasComposingText = false) {}.isNumberPadActive)
        assertEquals(KeyboardInputMode.TENKEY_FLICK, numPad.returnToPreviousMode(hasComposingText = false) {})
    }

    @Test
    fun modeSwitchLabelDisplaysNextEnabledModeInsteadOfCurrentMode() {
        val twoModes = setOf(KeyboardInputMode.TENKEY_FLICK, KeyboardInputMode.QWERTY_ENGLISH)
        assertEquals("かな", InputModeManager.modeSwitchLabel(KeyboardInputMode.QWERTY_ENGLISH, twoModes))
        assertEquals("ABC", InputModeManager.modeSwitchLabel(KeyboardInputMode.TENKEY_FLICK, twoModes))

        val allModes = InputModeManager.DEFAULT_ENABLED_MODES
        assertEquals("50音", InputModeManager.modeSwitchLabel(KeyboardInputMode.QWERTY_ENGLISH, allModes))
        assertEquals("ABC", InputModeManager.modeSwitchLabel(KeyboardInputMode.QWERTY_ROMAJI, allModes))
        assertEquals("かな", InputModeManager.modeSwitchLabel(KeyboardInputMode.CUSTOM, allModes))

        val onlyAbc = setOf(KeyboardInputMode.QWERTY_ENGLISH)
        assertEquals("ABC", InputModeManager.modeSwitchLabel(KeyboardInputMode.QWERTY_ENGLISH, onlyAbc))
    }
}
