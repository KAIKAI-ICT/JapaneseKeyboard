package com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputPrivacyPolicyTest {

    @Test
    fun detectsAllPasswordVariationsAndDisablesPersistence() {
        val textPassword = InputPrivacyPolicy.TYPE_CLASS_TEXT or InputPrivacyPolicy.TYPE_TEXT_VARIATION_PASSWORD
        val visiblePassword = InputPrivacyPolicy.TYPE_CLASS_TEXT or InputPrivacyPolicy.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        val webPassword = InputPrivacyPolicy.TYPE_CLASS_TEXT or InputPrivacyPolicy.TYPE_TEXT_VARIATION_WEB_PASSWORD
        val numberPassword = InputPrivacyPolicy.TYPE_CLASS_NUMBER or InputPrivacyPolicy.TYPE_NUMBER_VARIATION_PASSWORD

        listOf(textPassword, visiblePassword, webPassword, numberPassword).forEach { inputType ->
            val state = InputPrivacyPolicy.evaluate(inputType = inputType, imeOptions = 0)
            assertTrue(state.isPasswordField)
            assertTrue(state.isPrivateInput)
            assertFalse(state.allowLearning)
            assertFalse(state.allowNextWordPrediction)
            assertFalse(state.allowAutoClipboardCapture)
            assertFalse(state.allowCommitUndoBuffer)
        }
    }

    @Test
    fun detectsNoPersonalizedLearningFlag() {
        val state = InputPrivacyPolicy.evaluate(
            inputType = InputPrivacyPolicy.TYPE_CLASS_TEXT,
            imeOptions = InputPrivacyPolicy.IME_FLAG_NO_PERSONALIZED_LEARNING
        )
        assertFalse(state.isPasswordField)
        assertTrue(state.isNoPersonalizedLearning)
        assertTrue(state.isPrivateInput)
        assertFalse(state.allowLearning)
        assertFalse(state.allowNextWordPrediction)
        assertFalse(state.allowAutoClipboardCapture)
        assertFalse(state.allowCommitUndoBuffer)
    }

    @Test
    fun allowsNormalTextAndNumberFields() {
        val normalText = InputPrivacyPolicy.evaluate(
            inputType = InputPrivacyPolicy.TYPE_CLASS_TEXT,
            imeOptions = 0
        )
        val normalNumber = InputPrivacyPolicy.evaluate(
            inputType = InputPrivacyPolicy.TYPE_CLASS_NUMBER,
            imeOptions = 0
        )

        listOf(normalText, normalNumber).forEach { state ->
            assertFalse(state.isPrivateInput)
            assertTrue(state.allowLearning)
            assertTrue(state.allowNextWordPrediction)
            assertTrue(state.allowAutoClipboardCapture)
            assertTrue(state.allowCommitUndoBuffer)
        }
    }
}
