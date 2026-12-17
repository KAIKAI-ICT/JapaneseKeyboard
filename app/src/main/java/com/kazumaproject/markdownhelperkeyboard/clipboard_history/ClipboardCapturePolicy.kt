package com.kazumaproject.markdownhelperkeyboard.clipboard_history

import android.content.ClipDescription
import android.os.Build

/**
 * Privacy & deduplication policy for automatic clipboard monitoring.
 */
object ClipboardCapturePolicy {
    const val MAX_CAPTURE_LENGTH = 8000

    fun evaluateCaptureCandidate(
        text: String?,
        isSensitive: Boolean,
        autoCaptureEnabled: Boolean,
        lastCapturedText: String?
    ): String? {
        if (!autoCaptureEnabled || isSensitive || text == null) return null
        if (text.isBlank()) return null
        if (text.length > MAX_CAPTURE_LENGTH) return null
        if (text == lastCapturedText) return null
        return text
    }

    fun isClipSensitive(description: ClipDescription?): Boolean {
        val extras = description?.extras ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) return true
        }
        return extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
    }
}
