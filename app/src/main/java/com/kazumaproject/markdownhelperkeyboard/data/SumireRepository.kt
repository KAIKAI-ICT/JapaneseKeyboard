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
import androidx.room.withTransaction
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.EncryptedBackupCodec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.SensitiveTemplateCipherCodec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetSpec
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumirePreferences
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.security.AndroidKeystoreTemplateCipher
import com.kazumaproject.markdownhelperkeyboard.data.security.TemplateContentCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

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
    val label: String = "",
    val lastUsedAt: Long = 0L
)

@Serializable
data class CustomKeyboardBackupItem(
    val name: String,
    val columns: Int,
    val rows: Int,
    val keys: List<CustomKeySpec>
)

data class UserDictionaryImportReport(
    val importedCount: Int,
    val skippedCount: Int,
    val formatLabel: String
)

data class ExportWithExclusionReport(
    val json: String,
    val excludedSensitiveCount: Int
)

interface ConversionRepositorySource {
    suspend fun findUserWordsByPrefix(prefix: String): List<UserDictionaryEntity> = emptyList()
    suspend fun findUserWordsContainedIn(input: String): List<UserDictionaryEntity> = emptyList()
    suspend fun findTemplatesExact(reading: String): List<UserTemplateEntity> = emptyList()
    suspend fun findLearnedWords(reading: String): List<LearnedWordEntity> = emptyList()
    suspend fun findLearnedWordsContainedIn(input: String): List<LearnedWordEntity> = emptyList()
    suspend fun findLearnedBigramNextWords(previousWord: String): List<String> = emptyList()
    suspend fun findCandidateOrderOverrides(input: String): Map<String, Int> = emptyMap()
}

class SumireRepository(
    context: Context,
    private val db: SumireDatabase = SumireDatabase.getInstance(context),
    val fileStore: ClipboardFileStore = ClipboardFileStore(context),
    private val templateCipher: TemplateContentCipher = AndroidKeystoreTemplateCipher()
) : ConversionRepositorySource {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    // Bounded in-memory caches for conversion hot-path lookups; cleared on any write to each table.
    private val userWordsPrefixCache = ConcurrentHashMap<String, List<UserDictionaryEntity>>()
    private val userWordsContainedCache = ConcurrentHashMap<String, List<UserDictionaryEntity>>()
    private val templatesExactCache = ConcurrentHashMap<String, List<UserTemplateEntity>>()
    private val learnedPrefixCache = ConcurrentHashMap<String, List<LearnedWordEntity>>()
    private val learnedContainedCache = ConcurrentHashMap<String, List<LearnedWordEntity>>()
    private val bigramNextWordsCache = ConcurrentHashMap<String, List<String>>()
    private val candidateOrderCache = ConcurrentHashMap<String, Map<String, Int>>()

    private fun <K : Any, V : Any> cachePutBounded(cache: ConcurrentHashMap<K, V>, key: K, value: V) {
        if (cache.size >= MAX_QUERY_CACHE_SIZE) {
            cache.clear()
        }
        cache[key] = value
    }

    private fun invalidateUserDictionaryCaches() {
        userWordsPrefixCache.clear()
        userWordsContainedCache.clear()
    }

    private fun invalidateTemplateCaches() {
        templatesExactCache.clear()
    }

    private fun invalidateLearnedWordCaches() {
        learnedPrefixCache.clear()
        learnedContainedCache.clear()
    }

    private fun invalidateBigramCaches() {
        bigramNextWordsCache.clear()
    }

    private fun invalidateCandidateOrderCaches() {
        candidateOrderCache.clear()
    }

    val userDictionaryFlow: Flow<List<UserDictionaryEntity>> = db.userDictionaryDao().observeAll()
    val userTemplatesFlow: Flow<List<UserTemplateEntity>> = db.userTemplateDao().observeAll()
        .map { list -> list.map(::decryptTemplateIfNeeded) }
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
        invalidateUserDictionaryCaches()
    }

    suspend fun deleteUserWord(id: Long) {
        db.userDictionaryDao().deleteById(id)
        invalidateUserDictionaryCaches()
    }

    override suspend fun findUserWordsByPrefix(prefix: String): List<UserDictionaryEntity> {
        if (prefix.isBlank()) return emptyList()
        userWordsPrefixCache[prefix]?.let { return it }
        return db.userDictionaryDao().findByPrefix(prefix).also {
            cachePutBounded(userWordsPrefixCache, prefix, it)
        }
    }

    override suspend fun findUserWordsContainedIn(input: String): List<UserDictionaryEntity> {
        if (input.isBlank()) return emptyList()
        userWordsContainedCache[input]?.let { return it }
        return db.userDictionaryDao().findContainedIn(input).also {
            cachePutBounded(userWordsContainedCache, input, it)
        }
    }

    suspend fun exportUserDictionaryJson(): String = withContext(Dispatchers.IO) {
        val items = db.userDictionaryDao().getAll().map {
            UserDictionaryBackupItem(it.reading, it.word, it.pos)
        }
        json.encodeToString(items)
    }

    suspend fun exportUserDictionaryTsv(): String = withContext(Dispatchers.IO) {
        val items = db.userDictionaryDao().getAll().map {
            UserDictionaryBackupItem(it.reading, it.word, it.pos)
        }
        MozcTsvDictionaryCodec.encodeTsv(items)
    }

    suspend fun importUserDictionaryJson(raw: String): Int = withContext(Dispatchers.IO) {
        val items = json.decodeFromString<List<UserDictionaryBackupItem>>(raw)
        val entities = items.filter { it.reading.isNotBlank() && it.word.isNotBlank() }
            .map {
                UserDictionaryEntity(
                    reading = it.reading.trim(),
                    word = it.word.trim(),
                    pos = MozcTsvDictionaryCodec.normalizePos(it.pos)
                )
            }
        db.userDictionaryDao().insertAll(entities)
        invalidateUserDictionaryCaches()
        entities.size
    }

    suspend fun importUserDictionaryAuto(raw: String): UserDictionaryImportReport = withContext(Dispatchers.IO) {
        val parsed = MozcTsvDictionaryCodec.detectFormatAndParse(raw)
        val existingKeys = db.userDictionaryDao().getAll()
            .map { it.reading to it.word }
            .toHashSet()
        val entities = parsed.entries
            .filter { (it.reading to it.word) !in existingKeys }
            .map {
                UserDictionaryEntity(
                    reading = it.reading,
                    word = it.word,
                    pos = MozcTsvDictionaryCodec.normalizePos(it.pos)
                )
            }
        if (entities.isNotEmpty()) {
            db.userDictionaryDao().insertAll(entities)
            invalidateUserDictionaryCaches()
        }
        val duplicateSkipped = (parsed.entries.size - entities.size).coerceAtLeast(0)
        UserDictionaryImportReport(
            importedCount = entities.size,
            skippedCount = parsed.skippedCount + duplicateSkipped,
            formatLabel = parsed.formatLabel
        )
    }

    // --- Snippets / User Templates ---
    private fun encryptTemplateContentIfSensitive(reading: String, label: String, content: String): String {
        return if (QuickSnippetSpec.isSensitiveSnippet(label, reading)) {
            templateCipher.encryptIfNeeded(content)
        } else {
            content
        }
    }

    private fun decryptTemplateIfNeeded(entity: UserTemplateEntity): UserTemplateEntity {
        val decrypted = templateCipher.decryptIfNeeded(entity.content)
        return if (decrypted == entity.content) entity else entity.copy(content = decrypted)
    }

    suspend fun migratePlaintextSensitiveTemplates() = withContext(Dispatchers.IO) {
        val all = db.userTemplateDao().getAll()
        all.forEach { entity ->
            if (QuickSnippetSpec.isSensitiveSnippet(entity.label, entity.reading) &&
                !SensitiveTemplateCipherCodec.isEncrypted(entity.content) &&
                entity.content.isNotEmpty()
            ) {
                runCatching {
                    val encrypted = templateCipher.encryptIfNeeded(entity.content)
                    if (encrypted != entity.content) {
                        db.userTemplateDao().update(entity.copy(content = encrypted))
                    }
                }
            }
        }
    }

    suspend fun addTemplate(reading: String, content: String, label: String) {
        val trimmedReading = reading.trim()
        val trimmedLabel = label.trim()
        if (trimmedReading.isEmpty() || content.isEmpty()) return
        val storedContent = encryptTemplateContentIfSensitive(trimmedReading, trimmedLabel, content)
        db.userTemplateDao().insert(
            UserTemplateEntity(reading = trimmedReading, content = storedContent, label = trimmedLabel)
        )
        invalidateTemplateCaches()
    }

    suspend fun deleteTemplate(id: Long) {
        db.userTemplateDao().deleteById(id)
        invalidateTemplateCaches()
    }

    suspend fun markTemplateUsed(id: Long) {
        db.userTemplateDao().markUsed(id, System.currentTimeMillis())
        invalidateTemplateCaches()
    }

    suspend fun markTemplateUsedByContent(reading: String, content: String) {
        if (reading.isBlank() || content.isEmpty()) return
        val trimmedReading = reading.trim()
        val now = System.currentTimeMillis()
        val matches = db.userTemplateDao().findExact(trimmedReading)
            .filter { decryptTemplateIfNeeded(it).content == content }
        if (matches.isNotEmpty()) {
            matches.forEach { db.userTemplateDao().markUsed(it.id, now) }
        } else {
            db.userTemplateDao().markUsedByContent(trimmedReading, content, now)
        }
        invalidateTemplateCaches()
    }

    override suspend fun findTemplatesExact(reading: String): List<UserTemplateEntity> {
        if (reading.isBlank()) return emptyList()
        templatesExactCache[reading]?.let { return it }
        return db.userTemplateDao().findExact(reading)
            .map(::decryptTemplateIfNeeded)
            .also { cachePutBounded(templatesExactCache, reading, it) }
    }

    suspend fun exportTemplatesWithReport(includeSensitive: Boolean = false): ExportWithExclusionReport =
        withContext(Dispatchers.IO) {
            var excluded = 0
            val items = db.userTemplateDao().getAll().mapNotNull { entity ->
                val sensitive = QuickSnippetSpec.isSensitiveSnippet(entity.label, entity.reading)
                if (!SensitiveTemplateCipherCodec.shouldIncludeInPlaintextExport(sensitive, includeSensitive)) {
                    excluded++
                    return@mapNotNull null
                }
                val decrypted = decryptTemplateIfNeeded(entity)
                UserTemplateBackupItem(decrypted.reading, decrypted.content, decrypted.label, decrypted.lastUsedAt)
            }
            ExportWithExclusionReport(json = json.encodeToString(items), excludedSensitiveCount = excluded)
        }

    suspend fun exportTemplatesJson(includeSensitive: Boolean = false): String =
        exportTemplatesWithReport(includeSensitive).json

    suspend fun exportTemplatesEncrypted(passphrase: String): String = withContext(Dispatchers.IO) {
        val plain = exportTemplatesJson(includeSensitive = true)
        EncryptedBackupCodec.encrypt(
            plaintextJson = plain,
            passphrase = passphrase,
            kind = EncryptedBackupCodec.KIND_TEMPLATES
        )
    }

    suspend fun importTemplatesEncrypted(rawEnvelope: String, passphrase: String): Int =
        withContext(Dispatchers.IO) {
            val decryptedJson = EncryptedBackupCodec.decrypt(
                rawEnvelope = rawEnvelope,
                passphrase = passphrase,
                expectedKind = EncryptedBackupCodec.KIND_TEMPLATES
            )
            importTemplatesJson(decryptedJson)
        }

    suspend fun importTemplatesJson(raw: String): Int = withContext(Dispatchers.IO) {
        val items = json.decodeFromString<List<UserTemplateBackupItem>>(raw)
        val entities = items.filter { it.reading.isNotBlank() && it.content.isNotEmpty() }
            .map {
                val trimmedReading = it.reading.trim()
                val trimmedLabel = it.label.trim()
                UserTemplateEntity(
                    reading = trimmedReading,
                    content = encryptTemplateContentIfSensitive(trimmedReading, trimmedLabel, it.content),
                    label = trimmedLabel,
                    lastUsedAt = it.lastUsedAt
                )
            }
        db.userTemplateDao().insertAll(entities)
        invalidateTemplateCaches()
        entities.size
    }

    // --- Learned Words ---
    suspend fun recordLearnedSelection(reading: String, surface: String) {
        if (reading.isBlank() || surface.isBlank() || reading == surface) return
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.learnedWordDao().findExact(reading, surface)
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
        invalidateLearnedWordCaches()
    }

    override suspend fun findLearnedWords(reading: String): List<LearnedWordEntity> {
        if (reading.isBlank()) return emptyList()
        learnedPrefixCache[reading]?.let { return it }
        return db.learnedWordDao().findByPrefix(reading).also {
            cachePutBounded(learnedPrefixCache, reading, it)
        }
    }

    override suspend fun findLearnedWordsContainedIn(input: String): List<LearnedWordEntity> {
        if (input.isBlank()) return emptyList()
        learnedContainedCache[input]?.let { return it }
        return db.learnedWordDao().findContainedIn(input).also {
            cachePutBounded(learnedContainedCache, input, it)
        }
    }

    suspend fun deleteLearnedWord(id: Long) {
        db.learnedWordDao().deleteById(id)
        invalidateLearnedWordCaches()
    }

    suspend fun deleteLearnedSelection(reading: String, surface: String): Boolean {
        if (reading.isBlank() || surface.isBlank()) return false
        val deleted = db.learnedWordDao().deleteByReadingAndSurface(reading, surface) > 0
        if (deleted) invalidateLearnedWordCaches()
        return deleted
    }

    suspend fun clearLearnedWords() {
        db.learnedWordDao().deleteAll()
        db.learnedBigramDao().deleteAll()
        invalidateLearnedWordCaches()
        invalidateBigramCaches()
    }

    suspend fun recordBigram(previousWord: String, nextWord: String) {
        val prev = previousWord.trim()
        val next = nextWord.trim()
        if (prev.isEmpty() || next.isEmpty() || prev == next) return
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.learnedBigramDao().findExact(prev, next)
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
        invalidateBigramCaches()
    }

    override suspend fun findLearnedBigramNextWords(previousWord: String): List<String> {
        val prev = previousWord.trim()
        if (prev.isEmpty()) return emptyList()
        bigramNextWordsCache[prev]?.let { return it }
        return db.learnedBigramDao().findNextWords(prev).also {
            cachePutBounded(bigramNextWordsCache, prev, it)
        }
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
        invalidateCandidateOrderCaches()
    }

    suspend fun deleteCandidateOrderRule(input: String, scope: CandidateOrderScope) {
        db.candidateOrderOverrideDao().deleteByRule(input, scope.name)
        invalidateCandidateOrderCaches()
    }

    override suspend fun findCandidateOrderOverrides(input: String): Map<String, Int> {
        candidateOrderCache[input]?.let { return it }
        val exact = db.candidateOrderOverrideDao().findByRule(input, CandidateOrderScope.EXACT_INPUT.name)
        val lexical = db.candidateOrderOverrideDao().findByRule(input, CandidateOrderScope.LEXICAL_UNIT.name)
        val result = LinkedHashMap<String, Int>()
        (exact + lexical).forEach { entity ->
            result.putIfAbsent(entity.candidate, entity.rank)
        }
        cachePutBounded(candidateOrderCache, input, result)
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
    ): Long = db.withTransaction {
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
        savedId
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
        try {
            db.clipboardHistoryDao().insert(
                ClipboardHistoryItem(
                    itemType = ItemType.TEXT,
                    preview = preview,
                    contentPath = path,
                    timestamp = System.currentTimeMillis(),
                    isPinned = false
                )
            )
        } catch (t: Throwable) {
            fileStore.deleteFile(path)
            throw t
        }
        pruneUnpinnedClipboardItems(maxUnpinnedItems = MAX_UNPINNED_CLIPBOARD_ITEMS)
    }

    private suspend fun pruneUnpinnedClipboardItems(maxUnpinnedItems: Int) {
        val all = db.clipboardHistoryDao().getAllHistorySuspended()
        val overflow = all.filter { !it.isPinned }.drop(maxUnpinnedItems)
        overflow.forEach { item ->
            db.clipboardHistoryDao().deleteById(item.id)
            fileStore.deleteFile(item.contentPath)
        }
    }

    suspend fun readClipboardText(item: ClipboardHistoryItem): String = withContext(Dispatchers.IO) {
        if (item.itemType == ItemType.TEXT) {
            fileStore.readText(item.contentPath) ?: item.preview
        } else item.preview
    }

    suspend fun updateClipboardText(item: ClipboardHistoryItem, newText: String) = withContext(Dispatchers.IO) {
        val oldPath = item.contentPath
        val newPath = fileStore.saveText(newText)
        try {
            db.clipboardHistoryDao().update(
                item.copy(
                    preview = newText.trim().replace('\n', ' ').take(120),
                    contentPath = newPath,
                    timestamp = System.currentTimeMillis()
                )
            )
        } catch (t: Throwable) {
            fileStore.deleteFile(newPath)
            throw t
        }
        if (oldPath != newPath) {
            fileStore.deleteFile(oldPath)
        }
    }

    suspend fun toggleClipboardPin(item: ClipboardHistoryItem) {
        db.clipboardHistoryDao().setPinned(item.id, !item.isPinned)
    }

    suspend fun deleteClipboardItem(item: ClipboardHistoryItem) = withContext(Dispatchers.IO) {
        fileStore.deleteFile(item.contentPath)
        db.clipboardHistoryDao().deleteById(item.id)
    }

    suspend fun clearUnpinnedClipboard(): Int = withContext(Dispatchers.IO) {
        val unpinned = db.clipboardHistoryDao().getUnpinnedItems()
        unpinned.forEach { fileStore.deleteFile(it.contentPath) }
        db.clipboardHistoryDao().deleteUnpinned()
        unpinned.size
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
        json.encodeToString(dtos)
    }

    suspend fun importClipboardJson(raw: String): Int = withContext(Dispatchers.IO) {
        val list = json.decodeFromString<List<ClipboardHistoryDto>>(raw)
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

    // --- Full App Backup & Restore ---
    suspend fun exportFullBackupWithReport(
        settings: SumireSettings,
        includeSensitiveTemplates: Boolean = false
    ): ExportWithExclusionReport = withContext(Dispatchers.IO) {
        val userDict = db.userDictionaryDao().getAll().map {
            UserDictionaryBackupItem(it.reading, it.word, it.pos)
        }
        var excludedSensitive = 0
        val templates = db.userTemplateDao().getAll().mapNotNull { entity ->
            val sensitive = QuickSnippetSpec.isSensitiveSnippet(entity.label, entity.reading)
            if (!SensitiveTemplateCipherCodec.shouldIncludeInPlaintextExport(sensitive, includeSensitiveTemplates)) {
                excludedSensitive++
                return@mapNotNull null
            }
            val decrypted = decryptTemplateIfNeeded(entity)
            UserTemplateBackupItem(decrypted.reading, decrypted.content, decrypted.label, decrypted.lastUsedAt)
        }
        val learnedWords = db.learnedWordDao().getAll().map {
            LearnedWordBackupItem(
                reading = it.reading,
                surface = it.surface,
                usageCount = it.usageCount,
                lastUsedAt = it.lastUsedAt
            )
        }
        val learnedBigrams = db.learnedBigramDao().getAll().map {
            LearnedBigramBackupItem(
                previousWord = it.previousWord,
                nextWord = it.nextWord,
                usageCount = it.usageCount,
                lastUsedAt = it.lastUsedAt
            )
        }
        val candidateOrders = db.candidateOrderOverrideDao().getAll()
            .groupBy { it.input to it.scope }
            .map { (key, rows) ->
                CandidateOrderOverrideBackupItem(
                    input = key.first,
                    scope = key.second,
                    candidates = rows.sortedBy { it.rank }.map { it.candidate }
                )
            }
        val customKeyboards = db.customKeyboardDao().getAll().map { entity ->
            CustomKeyboardBackupItem(
                name = entity.name,
                columns = entity.columns,
                rows = entity.rows,
                keys = decodeCustomKeys(entity.keysJson)
            )
        }
        val bundle = SumireFullBackupBundle(
            version = SumireFullBackupBundle.CURRENT_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            userDictionary = userDict,
            userTemplates = templates,
            learnedWords = learnedWords,
            learnedBigrams = learnedBigrams,
            candidateOrderOverrides = candidateOrders,
            customKeyboards = customKeyboards,
            settingsSnapshot = SumireFullBackupCodec.settingsToSnapshot(settings)
        )
        ExportWithExclusionReport(
            json = SumireFullBackupCodec.encode(bundle),
            excludedSensitiveCount = excludedSensitive
        )
    }

    suspend fun exportFullBackupJson(
        settings: SumireSettings,
        includeSensitiveTemplates: Boolean = false
    ): String = exportFullBackupWithReport(settings, includeSensitiveTemplates).json

    suspend fun exportFullBackupEncrypted(
        settings: SumireSettings,
        passphrase: String
    ): String = withContext(Dispatchers.IO) {
        val plain = exportFullBackupJson(settings = settings, includeSensitiveTemplates = true)
        EncryptedBackupCodec.encrypt(
            plaintextJson = plain,
            passphrase = passphrase,
            kind = EncryptedBackupCodec.KIND_FULL_BACKUP
        )
    }

    suspend fun importFullBackupJson(
        raw: String,
        overwriteExisting: Boolean,
        preferences: SumirePreferences
    ): FullBackupRestoreReport = withContext(Dispatchers.IO) {
        val bundle = SumireFullBackupCodec.decode(raw)
        val now = System.currentTimeMillis()
        var userWordsImported = 0
        var templatesImported = 0
        var learnedWordsImported = 0
        var learnedBigramsImported = 0
        var ordersImported = 0
        var customKeyboardsImported = 0

        db.withTransaction {
            if (overwriteExisting) {
                db.userDictionaryDao().deleteAll()
                db.userTemplateDao().deleteAll()
                db.learnedWordDao().deleteAll()
                db.learnedBigramDao().deleteAll()
                db.candidateOrderOverrideDao().deleteAll()
                db.customKeyboardDao().deleteAll()
            }

            val existingDictKeys = if (overwriteExisting) emptySet()
            else db.userDictionaryDao().getAll().map { it.reading to it.word }.toHashSet()
            val dictEntities = bundle.userDictionary
                .filter { it.reading.isNotBlank() && it.word.isNotBlank() }
                .filter { (it.reading.trim() to it.word.trim()) !in existingDictKeys }
                .map {
                    UserDictionaryEntity(
                        reading = it.reading.trim(),
                        word = it.word.trim(),
                        pos = MozcTsvDictionaryCodec.normalizePos(it.pos)
                    )
                }
            if (dictEntities.isNotEmpty()) {
                db.userDictionaryDao().insertAll(dictEntities)
            }
            userWordsImported = dictEntities.size

            val existingTemplateKeys = if (overwriteExisting) emptySet()
            else db.userTemplateDao().getAll().map {
                it.reading to decryptTemplateIfNeeded(it).content
            }.toHashSet()
            val templateEntities = bundle.userTemplates
                .filter { it.reading.isNotBlank() && it.content.isNotEmpty() }
                .filter { (it.reading.trim() to it.content) !in existingTemplateKeys }
                .map {
                    val trimmedReading = it.reading.trim()
                    val trimmedLabel = it.label.trim()
                    UserTemplateEntity(
                        reading = trimmedReading,
                        content = encryptTemplateContentIfSensitive(trimmedReading, trimmedLabel, it.content),
                        label = trimmedLabel,
                        lastUsedAt = it.lastUsedAt
                    )
                }
            if (templateEntities.isNotEmpty()) {
                db.userTemplateDao().insertAll(templateEntities)
            }
            templatesImported = templateEntities.size

            val learnedEntities = bundle.learnedWords
                .filter { it.reading.isNotBlank() && it.surface.isNotBlank() }
                .map { item ->
                    val existing = if (overwriteExisting) null
                    else db.learnedWordDao().findExact(item.reading.trim(), item.surface.trim())
                    if (existing != null) {
                        existing.copy(
                            usageCount = maxOf(existing.usageCount, item.usageCount.coerceAtLeast(1)),
                            lastUsedAt = maxOf(existing.lastUsedAt, item.lastUsedAt.takeIf { it > 0 } ?: now)
                        )
                    } else {
                        LearnedWordEntity(
                            reading = item.reading.trim(),
                            surface = item.surface.trim(),
                            usageCount = item.usageCount.coerceAtLeast(1),
                            lastUsedAt = item.lastUsedAt.takeIf { it > 0 } ?: now
                        )
                    }
                }
            if (learnedEntities.isNotEmpty()) {
                db.learnedWordDao().insertAll(learnedEntities)
            }
            learnedWordsImported = learnedEntities.size

            val bigramEntities = bundle.learnedBigrams
                .filter { it.previousWord.isNotBlank() && it.nextWord.isNotBlank() }
                .map { item ->
                    val existing = if (overwriteExisting) null
                    else db.learnedBigramDao().findExact(item.previousWord.trim(), item.nextWord.trim())
                    if (existing != null) {
                        existing.copy(
                            usageCount = maxOf(existing.usageCount, item.usageCount.coerceAtLeast(1)),
                            lastUsedAt = maxOf(existing.lastUsedAt, item.lastUsedAt.takeIf { it > 0 } ?: now)
                        )
                    } else {
                        LearnedBigramEntity(
                            previousWord = item.previousWord.trim(),
                            nextWord = item.nextWord.trim(),
                            usageCount = item.usageCount.coerceAtLeast(1),
                            lastUsedAt = item.lastUsedAt.takeIf { it > 0 } ?: now
                        )
                    }
                }
            if (bigramEntities.isNotEmpty()) {
                db.learnedBigramDao().insertAll(bigramEntities)
            }
            learnedBigramsImported = bigramEntities.size

            bundle.candidateOrderOverrides.forEach { rule ->
                val cleanInput = rule.input.trim()
                val validCandidates = rule.candidates.filter { it.isNotBlank() }.distinct()
                if (cleanInput.isNotEmpty() && validCandidates.isNotEmpty()) {
                    val scope = SumireFullBackupCodec.normalizeScope(rule.scope)
                    val rows = validCandidates.mapIndexed { idx, cand ->
                        CandidateOrderOverrideEntity(
                            input = cleanInput,
                            scope = scope.name,
                            candidate = cand,
                            rank = idx,
                            createdAt = now,
                            updatedAt = now
                        )
                    }
                    db.candidateOrderOverrideDao().replaceForRule(cleanInput, scope.name, rows)
                    ordersImported++
                }
            }

            val existingKeyboardNames = if (overwriteExisting) emptySet()
            else db.customKeyboardDao().getAll().map { it.name }.toHashSet()
            bundle.customKeyboards.forEachIndexed { idx, item ->
                if (item.keys.isNotEmpty() && (overwriteExisting || item.name !in existingKeyboardNames)) {
                    saveCustomKeyboard(
                        name = item.name,
                        columns = item.columns.coerceIn(2, 6),
                        rows = item.rows.coerceIn(2, 6),
                        keys = item.keys,
                        activate = overwriteExisting && idx == 0
                    )
                    customKeyboardsImported++
                }
            }
        }

        invalidateUserDictionaryCaches()
        invalidateTemplateCaches()
        invalidateLearnedWordCaches()
        invalidateBigramCaches()
        invalidateCandidateOrderCaches()

        val settingsRestored = bundle.settingsSnapshot?.let { snapshot ->
            preferences.restoreSettings(SumireFullBackupCodec.snapshotToSettings(snapshot))
            true
        } ?: false

        FullBackupRestoreReport(
            userWordsCount = userWordsImported,
            templatesCount = templatesImported,
            learnedWordsCount = learnedWordsImported,
            learnedBigramsCount = learnedBigramsImported,
            candidateOrderCount = ordersImported,
            customKeyboardsCount = customKeyboardsImported,
            settingsRestored = settingsRestored
        )
    }

    companion object {
        const val MAX_UNPINNED_CLIPBOARD_ITEMS = 200
        private const val MAX_QUERY_CACHE_SIZE = 256
    }
}
