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

    @Test
    fun `resolveCategory classifies standard and custom template labels`() {
        assertEquals(QuickSnippetCategory.EMAIL, QuickSnippetSpec.resolveCategory("メール", "めーる"))
        assertEquals(QuickSnippetCategory.EMAIL, QuickSnippetSpec.resolveCategory("仕事Mail", "しごと"))
        assertEquals(QuickSnippetCategory.PASSWORD, QuickSnippetSpec.resolveCategory("仕事PW", "ていけい"))
        assertEquals(QuickSnippetCategory.ADDRESS, QuickSnippetSpec.resolveCategory("自宅住所", "じたく"))
        assertEquals(QuickSnippetCategory.PHONE, QuickSnippetSpec.resolveCategory("携帯番号", "けいたい"))
        assertEquals(QuickSnippetCategory.ACCOUNT_ID, QuickSnippetSpec.resolveCategory("ログインID", "ろぐいん"))
        assertEquals(QuickSnippetCategory.GREETING, QuickSnippetSpec.resolveCategory("お世話挨拶", "おせわ"))
        assertEquals(QuickSnippetCategory.PHRASE, QuickSnippetSpec.resolveCategory("署名", "しょめい"))
    }

    @Test
    fun `sortByRecentUsage places most recently used first then newest created`() {
        data class Item(val id: Long, val lastUsedAt: Long, val createdAt: Long)

        val items = listOf(
            Item(id = 1L, lastUsedAt = 0L, createdAt = 100L),
            Item(id = 2L, lastUsedAt = 500L, createdAt = 50L),
            Item(id = 3L, lastUsedAt = 0L, createdAt = 300L),
            Item(id = 4L, lastUsedAt = 900L, createdAt = 10L)
        )

        val sorted = QuickSnippetSpec.sortByRecentUsage(
            items = items,
            lastUsedAt = { it.lastUsedAt },
            createdAt = { it.createdAt },
            id = { it.id }
        )
        assertEquals(listOf(4L, 2L, 3L, 1L), sorted.map { it.id })
    }

    @Test
    fun `availableCategories returns present genres in enum order`() {
        val items = listOf(
            "署名" to "しょめい",
            "仕事PW" to "ぱす",
            "メール" to "めーる"
        )
        val categories = QuickSnippetSpec.availableCategories(
            items = items,
            label = { it.first },
            reading = { it.second }
        )
        assertEquals(
            listOf(
                QuickSnippetCategory.EMAIL,
                QuickSnippetCategory.PASSWORD,
                QuickSnippetCategory.PHRASE
            ),
            categories
        )
    }

    @Test
    fun `isSensitiveRevealed respects default setting and per-item override`() {
        assertFalse(QuickSnippetSpec.isSensitiveRevealed(defaultShowPasswords = false, perItemOverride = null))
        assertTrue(QuickSnippetSpec.isSensitiveRevealed(defaultShowPasswords = false, perItemOverride = true))
        assertTrue(QuickSnippetSpec.isSensitiveRevealed(defaultShowPasswords = true, perItemOverride = null))
        assertFalse(QuickSnippetSpec.isSensitiveRevealed(defaultShowPasswords = true, perItemOverride = false))
    }
}
