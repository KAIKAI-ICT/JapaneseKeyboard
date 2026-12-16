package com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickSnippetSpecTest {

    @Test
    fun `buildRegistration rejects blank content`() {
        assertNull(QuickSnippetSpec.buildRegistration(QuickSnippetCategory.EMAIL, "   \n "))
    }

    @Test
    fun `buildRegistration populates default label and reading from category`() {
        val reg = QuickSnippetSpec.buildRegistration(
            category = QuickSnippetCategory.EMAIL,
            content = "user@example.com"
        )
        assertNotNull(reg)
        assertEquals("メール", reg!!.label)
        assertEquals("めーる", reg.reading)
        assertEquals("user@example.com", reg.content)
    }

    @Test
    fun `buildRegistration respects custom label and reading`() {
        val reg = QuickSnippetSpec.buildRegistration(
            category = QuickSnippetCategory.PASSWORD,
            content = "S3cret#2026",
            customLabel = "仕事PW",
            customReading = "しごとぱす"
        )
        assertNotNull(reg)
        assertEquals("仕事PW", reg!!.label)
        assertEquals("しごとぱす", reg.reading)
        assertEquals("S3cret#2026", reg.content)
    }

    @Test
    fun `isSensitiveSnippet detects password and secret labels`() {
        assertTrue(QuickSnippetSpec.isSensitiveSnippet("パスワード", "ぱすわーど"))
        assertTrue(QuickSnippetSpec.isSensitiveSnippet("Work PW", "ていけい"))
        assertTrue(QuickSnippetSpec.isSensitiveSnippet("銀行PIN", ""))
        assertFalse(QuickSnippetSpec.isSensitiveSnippet("メール", "めーる"))
        assertFalse(QuickSnippetSpec.isSensitiveSnippet("住所", "じゅうしょ"))
    }

    @Test
    fun `previewContent masks sensitive content until revealed`() {
        val masked = QuickSnippetSpec.previewContent("my-secret-pass", sensitive = true, revealed = false)
        assertEquals("••••••••••", masked)

        val revealed = QuickSnippetSpec.previewContent("my-secret-pass", sensitive = true, revealed = true)
        assertEquals("my-secret-pass", revealed)

        val normalMultiLine = QuickSnippetSpec.previewContent("東京都\n渋谷区", sensitive = false, revealed = false)
        assertEquals("東京都 渋谷区", normalMultiLine)
    }

    @Test
    fun `displayBadge falls back from label to reading to default`() {
        assertEquals("メール", QuickSnippetSpec.displayBadge("メール", "めーる"))
        assertEquals("めーる", QuickSnippetSpec.displayBadge("", "めーる"))
        assertEquals("定型", QuickSnippetSpec.displayBadge("", ""))
    }
}
