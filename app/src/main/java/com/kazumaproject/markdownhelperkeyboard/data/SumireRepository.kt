package com.kazumaproject.markdownhelperkeyboard.data

import android.content.Context
import com.kazumaproject.markdownhelperkeyboard.candidate_order.database.CandidateOrderOverrideEntity
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.CandidateOrderScope
import com.kazumaproject.markdownhelperkeyboard.candidate_order.model.SavedCandidateOrderGroup
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardFileStore
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ItemType
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.dto.ClipboardHistoryDto
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeyboardEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.LearnedBigramEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.SumireDatabase
import com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.UserTemplateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class UserDictionaryBackupItem(
    val reading: String,
    val word: String,
    val pos: String = "名詞"
)

@Serializable
data class UserTemplateBackupItem(
    val reading: String,
    val content: String,
    val label: String = ""
)

@Serializable
data class CustomKeyboardBackupItem(
    val name: String,
    val columns: Int,
    val rows: Int,
    val keys: List<CustomKeySpec>
)

class SumireRepository(
    context: Context,
    private val db: SumireDatabase = SumireDatabase.getInstance(context),
    val fileStore: ClipboardFileStore = ClipboardFileStore(context)
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    val userDictionaryFlow: Flow<List<UserDictionaryEntity>> = db.userDictionaryDao().observeAll()
    val userTemplatesFlow: Flow<List<UserTemplateEntity>> = db.userTemplateDao().observeAll()
    val learnedWordsFlow: Flow<List<LearnedWordEntity>> = db.learnedWordDao().observeAll()
    val customKeyboardsFlow: Flow<List<CustomKeyboardEntity>> = db.customKeyboardDao().observeAll()
    val activeCustomKeyboardFlow: Flow<CustomKeyboardEntity?> = db.customKeyboardDao().observeActive()
    val clipboardHistoryFlow: Flow<List<ClipboardHistoryItem>> = db.clipboardHistoryDao().getAllHistory()

    val savedCandidateOrdersFlow: Flow<List<SavedCandidateOrderGroup>> =
        db.candidateOrderOverrideDao().observeAll().map { rows ->
            rows.groupBy { it.input to CandidateOrderScope.fromDatabase(it.scope) }
                .map { (key, groupRows) ->
                    SavedCandidateOrderGroup(
                        input = key.first,
                        scope = key.second,
                        candidates = groupRows.sortedBy { it.rank }.map { it.candidate },
                        updatedAt = groupRows.maxOfOrNull { it.updatedAt } ?: 0L
                    )
                }
        }

    // --- User Dictionary ---
    suspend fun addUserWord(reading: String, word: String, pos: String) {
        val trimmedReading = reading.trim()
        val trimmedWord = word.trim()
        if (trimmedReading.isEmpty() || trimmedWord.isEmpty()) return
        db.userDictionaryDao().insert(
            UserDictionaryEntity(reading = trimmedReading, word = trimmedWord, pos = pos.ifBlank { "名詞" })
        )
    }

    suspend fun deleteUserWord(id: Long) = db.userDictionaryDao().deleteById(id)

    suspend fun findUserWordsByPrefix(prefix: String): List<UserDictionaryEntity> =
        if (prefix.isBlank()) emptyList() else db.userDictionaryDao().findByPrefix(prefix)

    suspend fun exportUserDictionaryJson(): String = withContext(Dispatchers.IO) {
        val items = db.userDictionaryDao().getAll().map {
            UserDictionaryBackupItem(it.reading, it.word, it.pos)
        }
        json.encodeToString(items)
    }

    suspend fun importUserDictionaryJson(raw: String): Int = withContext(Dispatchers.IO) {
        val items = json.decodeFromString<List<UserDictionaryBackupItem>>(raw)
        val entities = items.filter { it.reading.isNotBlank() && it.word.isNotBlank() }
            .map { UserDictionaryEntity(reading = it.reading.trim(), word = it.word.trim(), pos = it.pos) }
        db.userDictionaryDao().insertAll(entities)
        entities.size
    }

    // --- Snippets / User Templates ---
    suspend fun addTemplate(reading: String, content: String, label: String) {
        val trimmedReading = reading.trim()
        if (trimmedReading.isEmpty() || content.isEmpty()) return
        db.userTemplateDao().insert(
            UserTemplateEntity(reading = trimmedReading, content = content, label = label.trim())
        )
    }

    suspend fun deleteTemplate(id: Long) = db.userTemplateDao().deleteById(id)

    suspend fun findTemplatesExact(reading: String): List<UserTemplateEntity> =
        if (reading.isBlank()) emptyList() else db.userTemplateDao().findExact(reading)

    suspend fun exportTemplatesJson(): String = withContext(Dispatchers.IO) {
        val items = db.userTemplateDao().getAll().map {
            UserTemplateBackupItem(it.reading, it.content, it.label)
        }
        json.encodeToString(items)
    }

    suspend fun importTemplatesJson(raw: String): Int = withContext(Dispatchers.IO) {
        val items = json.decodeFromString<List<UserTemplateBackupItem>>(raw)
        val entities = items.filter { it.reading.isNotBlank() && it.content.isNotEmpty() }
            .map { UserTemplateEntity(reading = it.reading.trim(), content = it.content, label = it.label) }
        db.userTemplateDao().insertAll(entities)
        entities.size
    }

    // --- Learned Words ---
    suspend fun recordLearnedSelection(reading: String, surface: String) {
        if (reading.isBlank() || surface.isBlank() || reading == surface) return
        val existing = db.learnedWordDao().findExact(reading, surface)
        val now = System.currentTimeMillis()
        if (existing != null) {
            db.learnedWordDao().upsert(
                existing.copy(usageCount = existing.usageCount + 1, lastUsedAt = now)
            )
        } else {
            db.learnedWordDao().upsert(
                LearnedWordEntity(reading = reading, surface = surface, usageCount = 1, lastUsedAt = now)
            )
        }
    }

    suspend fun findLearnedWords(reading: String): List<LearnedWordEntity> =
        if (reading.isBlank()) emptyList() else db.learnedWordDao().findByPrefix(reading)

    suspend fun deleteLearnedWord(id: Long) = db.learnedWordDao().deleteById(id)

    suspend fun deleteLearnedSelection(reading: String, surface: String): Boolean {
        if (reading.isBlank() || surface.isBlank()) return false
        return db.learnedWordDao().deleteByReadingAndSurface(reading, surface) > 0
    }

    suspend fun clearLearnedWords() {
        db.learnedWordDao().deleteAll()
        db.learnedBigramDao().deleteAll()
    }

    suspend fun recordBigram(previousWord: String, nextWord: String) {
        val prev = previousWord.trim()
        val next = nextWord.trim()
        if (prev.isEmpty() || next.isEmpty() || prev == next) return
        val existing = db.learnedBigramDao().findExact(prev, next)
        val now = System.currentTimeMillis()
        if (existing != null) {
            db.learnedBigramDao().upsert(
                existing.copy(usageCount = existing.usageCount + 1, lastUsedAt = now)
            )
        } else {
            db.learnedBigramDao().upsert(
                LearnedBigramEntity(previousWord = prev, nextWord = next, usageCount = 1, lastUsedAt = now)
            )
        }
    }

    suspend fun findLearnedBigramNextWords(previousWord: String): List<String> {
        val prev = previousWord.trim()
        if (prev.isEmpty()) return emptyList()
        return db.learnedBigramDao().findNextWords(prev)
    }

    // --- Candidate Order Overrides ---
    suspend fun saveCandidateOrder(
        input: String,
        scope: CandidateOrderScope,
        orderedCandidates: List<String>
    ) {
        val cleanInput = input.trim()
        if (cleanInput.isEmpty() || orderedCandidates.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = orderedCandidates.distinct().mapIndexed { idx, cand ->
            CandidateOrderOverrideEntity(
                input = cleanInput,
                scope = scope.name,
                candidate = cand,
                rank = idx,
                createdAt = now,
                updatedAt = now
            )
        }
        db.candidateOrderOverrideDao().replaceForRule(cleanInput, scope.name, entities)
    }

    suspend fun deleteCandidateOrderRule(input: String, scope: CandidateOrderScope) {
        db.candidateOrderOverrideDao().deleteByRule(input, scope.name)
    }

    suspend fun findCandidateOrderOverrides(input: String): Map<String, Int> {
        val exact = db.candidateOrderOverrideDao().findByRule(input, CandidateOrderScope.EXACT_INPUT.name)
        val lexical = db.candidateOrderOverrideDao().findByRule(input, CandidateOrderScope.LEXICAL_UNIT.name)
        val result = LinkedHashMap<String, Int>()
        (exact + lexical).forEach { entity ->
            result.putIfAbsent(entity.candidate, entity.rank)
        }
        return result
    }

    // --- Custom Keyboards ---
    suspend fun saveCustomKeyboard(
        id: Long = 0,
        name: String,
        columns: Int,
        rows: Int,
        keys: List<CustomKeySpec>,
        activate: Boolean = true
    ): Long {
        val encoded = json.encodeToString(keys)
        val savedId = db.customKeyboardDao().insert(
            CustomKeyboardEntity(
                id = id,
                name = name.ifBlank { "Custom Layout" },
                columns = columns,
                rows = rows,
                keysJson = encoded,
                isActive = activate,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (activate) {
            db.customKeyboardDao().setActive(if (id > 0) id else savedId)
        }
        return savedId
    }

    suspend fun activateCustomKeyboard(id: Long) = db.customKeyboardDao().setActive(id)
    suspend fun deleteCustomKeyboard(id: Long) = db.customKeyboardDao().deleteById(id)
    suspend fun getActiveCustomKeyboard(): CustomKeyboardEntity? = db.customKeyboardDao().getActive()

    fun decodeCustomKeys(keysJson: String): List<CustomKeySpec> =
        runCatching { json.decodeFromString<List<CustomKeySpec>>(keysJson) }.getOrDefault(emptyList())

    suspend fun exportCustomKeyboardsJson(): String = withContext(Dispatchers.IO) {
        val list = db.customKeyboardDao().getAll().map { entity ->
            CustomKeyboardBackupItem(
                name = entity.name,
                columns = entity.columns,
                rows = entity.rows,
                keys = decodeCustomKeys(entity.keysJson)
            )
        }
        json.encodeToString(list)
    }

    suspend fun importCustomKeyboardsJson(raw: String): Int = withContext(Dispatchers.IO) {
        val items = json.decodeFromString<List<CustomKeyboardBackupItem>>(raw)
        var count = 0
        items.forEachIndexed { idx, item ->
            if (item.keys.isNotEmpty()) {
                saveCustomKeyboard(
                    name = item.name,
                    columns = item.columns.coerceIn(2, 6),
                    rows = item.rows.coerceIn(2, 6),
                    keys = item.keys,
                    activate = idx == 0
                )
                count++
            }
        }
        count
    }

    // --- Clipboard History ---
    suspend fun addClipboardText(text: String) = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext
        val latest = db.clipboardHistoryDao().getLatestItem()
        if (latest != null && latest.itemType == ItemType.TEXT) {
            val latestFull = fileStore.readText(latest.contentPath)
            if (latestFull == text) return@withContext
        }
        val path = fileStore.saveText(text)
        val preview = trimmed.replace('\n', ' ').take(120)
        db.clipboardHistoryDao().insert(
            ClipboardHistoryItem(
                itemType = ItemType.TEXT,
                preview = preview,
                contentPath = path,
                timestamp = System.currentTimeMillis(),
                isPinned = false
            )
        )
    }

    suspend fun readClipboardText(item: ClipboardHistoryItem): String = withContext(Dispatchers.IO) {
        if (item.itemType == ItemType.TEXT) {
            fileStore.readText(item.contentPath) ?: item.preview
        } else item.preview
    }

    suspend fun updateClipboardText(item: ClipboardHistoryItem, newText: String) = withContext(Dispatchers.IO) {
        fileStore.deleteFile(item.contentPath)
        val path = fileStore.saveText(newText)
        db.clipboardHistoryDao().update(
            item.copy(
                preview = newText.trim().replace('\n', ' ').take(120),
                contentPath = path,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleClipboardPin(item: ClipboardHistoryItem) {
        db.clipboardHistoryDao().setPinned(item.id, !item.isPinned)
    }

    suspend fun deleteClipboardItem(item: ClipboardHistoryItem) = withContext(Dispatchers.IO) {
        fileStore.deleteFile(item.contentPath)
        db.clipboardHistoryDao().deleteById(item.id)
    }

    suspend fun clearAllClipboard() = withContext(Dispatchers.IO) {
        fileStore.deleteAllFiles()
        db.clipboardHistoryDao().deleteAll()
    }

    suspend fun exportClipboardJson(): String = withContext(Dispatchers.IO) {
        val dtos = db.clipboardHistoryDao().getAllHistorySuspended().mapNotNull { item ->
            if (item.itemType == ItemType.TEXT) {
                ClipboardHistoryDto(
                    itemType = item.itemType,
                    textData = fileStore.readText(item.contentPath) ?: item.preview,
                    imageDataBase64 = null,
                    timestamp = item.timestamp,
                    isPinned = item.isPinned
                )
            } else null
        }
        com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(dtos)
    }

    suspend fun importClipboardJson(raw: String): Int = withContext(Dispatchers.IO) {
        val type = object : com.google.gson.reflect.TypeToken<List<ClipboardHistoryDto>>() {}.type
        val list: List<ClipboardHistoryDto> = com.google.gson.Gson().fromJson(raw, type) ?: emptyList()
        var count = 0
        for (dto in list) {
            val content = dto.textData.orEmpty()
            if (content.isNotBlank()) {
                val path = fileStore.saveText(content)
                db.clipboardHistoryDao().insert(
                    ClipboardHistoryItem(
                        itemType = ItemType.TEXT,
                        preview = content.trim().replace('\n', ' ').take(120),
                        contentPath = path,
                        timestamp = dto.timestamp,
                        isPinned = dto.isPinned
                    )
                )
                count++
            }
        }
        count
    }
}
