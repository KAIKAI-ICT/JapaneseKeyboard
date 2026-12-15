package com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberPadCoordinatorTest {

    @Test
    fun toggleAndReturnPreserveEveryPreviousKeyboardMode() {
        for (mode in KeyboardInputMode.entries) {
            val coordinator = NumberPadCoordinator(initialMode = mode)
            assertFalse(coordinator.state.isNumberPadActive)
            assertEquals(mode, coordinator.state.baseMode)

            val activated = coordinator.toggleNumberPad(hasComposingText = false) {}
            assertTrue(activated.isNumberPadActive)
            assertEquals(mode, activated.baseMode)

            val restoredMode = coordinator.returnToPreviousMode(hasComposingText = false) {}
            assertEquals(mode, restoredMode)
            assertFalse(coordinator.state.isNumberPadActive)
        }
    }

    @Test
    fun switchingToOrFromNumberPadCommitsPendingComposingTextFirst() {
        val events = mutableListOf<String>()
        var composing = "あいう"
        val coordinator = NumberPadCoordinator(initialMode = KeyboardInputMode.TENKEY_FLICK)

        // Activating NumberPad while composing is present must flush composing first
        coordinator.toggleNumberPad(hasComposingText = composing.isNotEmpty()) {
            events.add("commit:$composing")
            composing = ""
        }
        events.add("numpad:${coordinator.state.isNumberPadActive}")

        assertEquals(listOf("commit:あいう", "numpad:true"), events)
        assertEquals("", composing)

        // Switching again with no composing should not trigger extra commit
        events.clear()
        coordinator.toggleNumberPad(hasComposingText = false) {
            events.add("unexpected")
        }
        assertTrue(events.isEmpty())
        assertFalse(coordinator.state.isNumberPadActive)
    }

    @Test
    fun editorInfoInputTypeAutoSwitchesNumericFieldsAndRespectsManualExitOnRestart() {
        var commitCount = 0
        val coordinator = NumberPadCoordinator(initialMode = KeyboardInputMode.QWERTY_ROMAJI)

        // Numeric field with signed/decimal flags (0x00001002 = TYPE_CLASS_NUMBER | TYPE_NUMBER_FLAG_SIGNED)
        val numericWithFlags = NumberPadCoordinator.TYPE_CLASS_NUMBER or 0x00001000
        assertTrue(NumberPadCoordinator.isNumericInputType(numericWithFlags))
        assertTrue(NumberPadCoordinator.isNumericInputType(NumberPadCoordinator.TYPE_CLASS_PHONE))
        assertTrue(NumberPadCoordinator.isNumericInputType(NumberPadCoordinator.TYPE_CLASS_DATETIME))
        assertFalse(NumberPadCoordinator.isNumericInputType(NumberPadCoordinator.TYPE_CLASS_TEXT))
        assertFalse(NumberPadCoordinator.isNumericInputType(0))

        // Open numeric field -> auto-activates
        coordinator.applyEditorInputType(
            inputType = numericWithFlags,
            restarting = false,
            hasComposingText = true
        ) { commitCount++ }
        assertEquals(1, commitCount)
        assertTrue(coordinator.state.isNumberPadActive)
        assertEquals(KeyboardInputMode.QWERTY_ROMAJI, coordinator.state.baseMode)

        // User manually returns to QWERTY_ROMAJI while staying in the same numeric field
        coordinator.returnToPreviousMode(hasComposingText = false) {}
        assertFalse(coordinator.state.isNumberPadActive)

        // Spurious restarting = true on same numeric class must keep manual exit
        coordinator.applyEditorInputType(
            inputType = NumberPadCoordinator.TYPE_CLASS_PHONE,
            restarting = true,
            hasComposingText = false
        ) {}
        assertFalse(coordinator.state.isNumberPadActive)

        // Re-focusing numeric field with restarting = false activates again
        coordinator.applyEditorInputType(
            inputType = NumberPadCoordinator.TYPE_CLASS_PHONE,
            restarting = false,
            hasComposingText = false
        ) {}
        assertTrue(coordinator.state.isNumberPadActive)

        // Moving to a standard text field automatically restores false
        coordinator.applyEditorInputType(
            inputType = NumberPadCoordinator.TYPE_CLASS_TEXT,
            restarting = false,
            hasComposingText = false
        ) {}
        assertFalse(coordinator.state.isNumberPadActive)
        assertEquals(KeyboardInputMode.QWERTY_ROMAJI, coordinator.state.baseMode)
    }

    @Test
    fun halfWidthDefaultAndFullWidthToggleFormatDigitsWhilePreservingAuxSymbols() {
        val coordinator = NumberPadCoordinator(initialFullWidth = false)
        val row0 = NumberPadLayout.ROWS[0]
        val row3 = NumberPadLayout.ROWS[3]
        val key1 = row0[0]
        val key2 = row0[1]
        val key3 = row0[2]
        val key0 = row3[1]
        val keyDot = row3[0]
        val keyMinus = row3[2]

        // Half-width default
        assertEquals("1", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.CENTER))
        assertEquals("0", coordinator.resolveKeyOutput(key0, NumberPadFlickDirection.CENTER))
        assertEquals("00", coordinator.resolveKeyOutput(key0, NumberPadFlickDirection.LEFT))
        assertEquals("/", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.UP))
        assertEquals("@", coordinator.resolveKeyOutput(key2, NumberPadFlickDirection.LEFT))
        assertEquals("#", coordinator.resolveKeyOutput(key2, NumberPadFlickDirection.RIGHT))
        assertEquals("+", coordinator.resolveKeyOutput(key3, NumberPadFlickDirection.LEFT))
        assertEquals("*", coordinator.resolveKeyOutput(key3, NumberPadFlickDirection.UP))
        assertEquals(".", coordinator.resolveKeyOutput(keyDot, NumberPadFlickDirection.CENTER))
        assertEquals("-", coordinator.resolveKeyOutput(keyMinus, NumberPadFlickDirection.CENTER))

        // Toggle to full-width digits
        assertTrue(coordinator.toggleFullWidthDigits())
        assertEquals("１", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.CENTER))
        assertEquals("０", coordinator.resolveKeyOutput(key0, NumberPadFlickDirection.CENTER))
        assertEquals("００", coordinator.resolveKeyOutput(key0, NumberPadFlickDirection.LEFT))
        // Auxiliary symbols remain intact
        assertEquals("/", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.UP))
        assertEquals("(", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.LEFT))
        assertEquals(",", coordinator.resolveKeyOutput(keyDot, NumberPadFlickDirection.LEFT))
        assertEquals("×", coordinator.resolveKeyOutput(keyMinus, NumberPadFlickDirection.UP))

        // Toggle back to half-width
        assertFalse(coordinator.toggleFullWidthDigits())
        assertEquals("1", coordinator.resolveKeyOutput(key1, NumberPadFlickDirection.CENTER))
    }
}
