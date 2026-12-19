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

    fun resolveCategory(label: String, reading: String): QuickSnippetCategory {
        val trimmedLabel = label.trim()
        val trimmedReading = reading.trim()

        QuickSnippetCategory.entries.firstOrNull { cat ->
            trimmedLabel.equals(cat.label, ignoreCase = true)
        }?.let { return it }

        if (isSensitiveSnippet(trimmedLabel, trimmedReading)) {
            return QuickSnippetCategory.PASSWORD
        }

        val combined = "$trimmedLabel $trimmedReading".lowercase()
        return when {
            combined.contains("メール") ||
                combined.contains("めーる") ||
                combined.contains("email") ||
                combined.contains("e-mail") ||
                combined.contains("mail") -> QuickSnippetCategory.EMAIL

            combined.contains("住所") ||
                combined.contains("じゅうしょ") ||
                combined.contains("address") ||
                combined.contains("自宅") ||
                combined.contains("郵便") -> QuickSnippetCategory.ADDRESS

            combined.contains("電話") ||
                combined.contains("でんわ") ||
                combined.contains("phone") ||
                combined.contains("携帯") ||
                Regex("""\btel\b""").containsMatchIn(combined) -> QuickSnippetCategory.PHONE

            combined.contains("あいでぃ") ||
                combined.contains("アカウント") ||
                combined.contains("account") ||
                combined.contains("ユーザー") ||
                combined.contains("user") ||
                Regex("""(^|[^a-z0-9])id([^a-z0-9]|$)""").containsMatchIn(combined) ->
                QuickSnippetCategory.ACCOUNT_ID

            combined.contains("あいさつ") ||
                combined.contains("挨拶") ||
                combined.contains("greeting") ||
                combined.contains("お世話") ||
                combined.contains("お礼") -> QuickSnippetCategory.GREETING

            else -> QuickSnippetCategory.entries.firstOrNull { cat ->
                trimmedReading.equals(cat.defaultReading, ignoreCase = true)
            } ?: QuickSnippetCategory.PHRASE
        }
    }

    fun <T> sortByRecentUsage(
        items: List<T>,
        lastUsedAt: (T) -> Long,
        createdAt: (T) -> Long,
        id: (T) -> Long = { 0L }
    ): List<T> {
        return items.sortedWith(
            compareByDescending<T> { lastUsedAt(it) }
                .thenByDescending { createdAt(it) }
                .thenByDescending { id(it) }
        )
    }

    fun <T> availableCategories(
        items: List<T>,
        label: (T) -> String,
        reading: (T) -> String
    ): List<QuickSnippetCategory> {
        val present = items.mapTo(HashSet()) { item ->
            resolveCategory(label(item), reading(item))
        }
        return QuickSnippetCategory.entries.filter { it in present }
    }

    fun isSensitiveRevealed(
        defaultShowPasswords: Boolean,
        perItemOverride: Boolean?
    ): Boolean = perItemOverride ?: defaultShowPasswords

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
