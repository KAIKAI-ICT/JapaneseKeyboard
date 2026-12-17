package com.kazumaproject.markdownhelperkeyboard.clipboard_history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardCapturePolicyTest {

    @Test
    fun rejectsSensitiveBlankDuplicateTooLongOrDisabled() {
        assertNull(
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "secret123",
                isSensitive = true,
                autoCaptureEnabled = true,
                lastCapturedText = null
            )
        )
        assertNull(
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "   \n ",
                isSensitive = false,
                autoCaptureEnabled = true,
                lastCapturedText = null
            )
        )
        assertNull(
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "hello",
                isSensitive = false,
                autoCaptureEnabled = true,
                lastCapturedText = "hello"
            )
        )
        assertNull(
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "a".repeat(ClipboardCapturePolicy.MAX_CAPTURE_LENGTH + 1),
                isSensitive = false,
                autoCaptureEnabled = true,
                lastCapturedText = null
            )
        )
        assertNull(
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "hello",
                isSensitive = false,
                autoCaptureEnabled = false,
                lastCapturedText = null
            )
        )
    }

    @Test
    fun acceptsValidUniqueNonSensitiveText() {
        assertEquals(
            "copied snippet",
            ClipboardCapturePolicy.evaluateCaptureCandidate(
                text = "copied snippet",
                isSensitive = false,
                autoCaptureEnabled = true,
                lastCapturedText = "previous"
            )
        )
    }
}
