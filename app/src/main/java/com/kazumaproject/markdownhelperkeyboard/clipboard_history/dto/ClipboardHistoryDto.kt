package com.kazumaproject.markdownhelperkeyboard.clipboard_history.dto

import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ItemType
import kotlinx.serialization.Serializable

@Serializable
data class ClipboardHistoryDto(
    val itemType: ItemType = ItemType.TEXT,
    val textData: String? = null,
    val imageDataBase64: String? = null, // BitmapをBase64文字列で保持
    val timestamp: Long = 0L,
    val isPinned: Boolean = false
)
