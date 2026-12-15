package com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RecentSymbolEntry(
    val text: String,
    val category: SymbolCategory,
    val lastUsedAt: Long = 0L,
    val useCount: Int = 1
)

/**
 * Pure Kotlin MRU history manager and JSON codec for recently used emojis, kaomoji, and symbols.
 */
object RecentSymbolHistoryManager {

    const val DEFAULT_MAX_ITEMS = 60

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun recordUsage(
        current: List<RecentSymbolEntry>,
        text: String,
        category: SymbolCategory,
        nowMillis: Long = System.currentTimeMillis(),
        maxItems: Int = DEFAULT_MAX_ITEMS
    ): List<RecentSymbolEntry> {
        if (text.isBlank() || maxItems <= 0) return current

        val existing = current.firstOrNull { it.text == text }
        val updatedEntry = if (existing != null) {
            existing.copy(
                category = category,
                lastUsedAt = nowMillis,
                useCount = existing.useCount + 1
            )
        } else {
            RecentSymbolEntry(
                text = text,
                category = category,
                lastUsedAt = nowMillis,
                useCount = 1
            )
        }

        val result = ArrayList<RecentSymbolEntry>(minOf(current.size + 1, maxItems))
        result.add(updatedEntry)
        for (item in current) {
            if (result.size >= maxItems) break
            if (item.text != text && item.text.isNotBlank()) {
                result.add(item)
            }
        }
        return result
    }

    fun removeItem(current: List<RecentSymbolEntry>, text: String): List<RecentSymbolEntry> =
        current.filterNot { it.text == text }

    fun clearAll(): List<RecentSymbolEntry> = emptyList()

    fun encodeJson(items: List<RecentSymbolEntry>): String =
        json.encodeToString(items)

    fun decodeJson(raw: String?): List<RecentSymbolEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        val parsed = runCatching {
            json.decodeFromString<List<RecentSymbolEntry>>(raw)
        }.getOrElse {
            return emptyList()
        }

        val seen = HashSet<String>(parsed.size)
        val sanitized = ArrayList<RecentSymbolEntry>(minOf(parsed.size, DEFAULT_MAX_ITEMS))
        for (entry in parsed) {
            if (entry.text.isNotBlank() && seen.add(entry.text)) {
                sanitized.add(
                    entry.copy(useCount = entry.useCount.coerceAtLeast(1))
                )
                if (sanitized.size >= DEFAULT_MAX_ITEMS) break
            }
        }
        return sanitized
    }
}
