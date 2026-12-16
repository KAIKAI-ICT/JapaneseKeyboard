package com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet

enum class QuickSnippetCategory(
    val id: String,
    val label: String,
    val defaultReading: String,
    val isSensitiveByDefault: Boolean = false
) {
    EMAIL("email", "メール", "めーる"),
    PASSWORD("password", "パスワード", "ぱすわーど", isSensitiveByDefault = true),
    ADDRESS("address", "住所", "じゅうしょ"),
    PHONE("phone", "電話", "でんわ"),
    ACCOUNT_ID("account_id", "ID", "あいでぃー"),
    GREETING("greeting", "あいさつ", "あいさつ"),
    PHRASE("phrase", "定型", "ていけい")
}

data class SnippetRegistrationInput(
    val reading: String,
    val content: String,
    val label: String
)

data class SnippetDraftState(
    val isActive: Boolean = false,
    val category: QuickSnippetCategory = QuickSnippetCategory.EMAIL,
    val text: String = "",
    val customLabel: String = ""
)

object QuickSnippetSpec {
    private val sensitiveKeywords = listOf(
        "パスワード",
        "ぱすわーど",
        "password",
        "pass",
        "pw",
        "pin",
        "暗証",
        "秘密",
        "secret",
        "token"
    )

    fun buildRegistration(
        category: QuickSnippetCategory,
        content: String,
        customLabel: String = "",
        customReading: String = ""
    ): SnippetRegistrationInput? {
        val cleanedContent = content.trimEnd('\r')
        if (cleanedContent.isBlank()) return null
        val resolvedLabel = customLabel.trim().ifEmpty { category.label }
        val resolvedReading = customReading.trim().ifEmpty { category.defaultReading }
        return SnippetRegistrationInput(
            reading = resolvedReading,
            content = cleanedContent,
            label = resolvedLabel
        )
    }

    fun isSensitiveSnippet(label: String, reading: String): Boolean {
        val combined = "${label.trim()} ${reading.trim()}".lowercase()
        return sensitiveKeywords.any { keyword -> combined.contains(keyword) }
    }

    fun maskContent(content: String, maxDots: Int = 10): String {
        val dotCount = content.length.coerceIn(4, maxDots.coerceAtLeast(4))
        return "•".repeat(dotCount)
    }

    fun displayBadge(label: String, reading: String): String {
        return label.trim().ifEmpty {
            reading.trim().ifEmpty { QuickSnippetCategory.PHRASE.label }
        }
    }

    fun previewContent(
        content: String,
        sensitive: Boolean,
        revealed: Boolean
    ): String {
        return if (sensitive && !revealed) {
            maskContent(content)
        } else {
            content.replace('\n', ' ')
        }
    }
}
