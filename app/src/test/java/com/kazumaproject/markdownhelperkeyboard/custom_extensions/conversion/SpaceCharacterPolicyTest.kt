package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SpaceCharacterPolicyTest {

    @Test
    fun japaneseModesProduceFullWidthSpaceByDefault() {
        assertEquals(
            SpaceCharacterPolicy.FULL_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.TENKEY_FLICK)
        )
        assertEquals(
            SpaceCharacterPolicy.FULL_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.GOJUON)
        )
        assertEquals(
            SpaceCharacterPolicy.FULL_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.CUSTOM)
        )
        assertEquals(
            SpaceCharacterPolicy.FULL_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.QWERTY_ROMAJI)
        )
    }

    @Test
    fun englishModeAlwaysProducesHalfWidthSpace() {
        assertEquals(
            SpaceCharacterPolicy.HALF_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.QWERTY_ENGLISH, kanaFullWidthSpace = true)
        )
        assertEquals(
            SpaceCharacterPolicy.HALF_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.QWERTY_ENGLISH, kanaFullWidthSpace = false)
        )
    }

    @Test
    fun disablingKanaFullWidthSpaceSettingUsesHalfWidthSpace() {
        assertEquals(
            SpaceCharacterPolicy.HALF_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(KeyboardInputMode.TENKEY_FLICK, kanaFullWidthSpace = false)
        )
    }

    @Test
    fun numberPadRespectsFullWidthDigitsToggle() {
        assertEquals(
            SpaceCharacterPolicy.HALF_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(
                mode = KeyboardInputMode.TENKEY_FLICK,
                isNumberPadActive = true,
                numberPadFullWidthDigits = false
            )
        )
        assertEquals(
            SpaceCharacterPolicy.FULL_WIDTH_SPACE,
            SpaceCharacterPolicy.resolveSpaceText(
                mode = KeyboardInputMode.TENKEY_FLICK,
                isNumberPadActive = true,
                numberPadFullWidthDigits = true
            )
        )
    }
}
