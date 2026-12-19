package com.kazumaproject.markdownhelperkeyboard.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Entity(
    tableName = "user_dictionary",
    indices = [Index(value = ["reading"])]
)
data class UserDictionaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reading: String,
    val word: String,
    val pos: String = "名詞",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface UserDictionaryDao {
    @Query("SELECT * FROM user_dictionary ORDER BY reading ASC, createdAt DESC")
    fun observeAll(): Flow<List<UserDictionaryEntity>>

    @Query("SELECT * FROM user_dictionary ORDER BY reading ASC")
    suspend fun getAll(): List<UserDictionaryEntity>

    @Query("SELECT * FROM user_dictionary WHERE reading LIKE :prefix || '%' ORDER BY LENGTH(reading) ASC, createdAt DESC LIMIT 20")
    suspend fun findByPrefix(prefix: String): List<UserDictionaryEntity>

    @Query("SELECT * FROM user_dictionary WHERE :reading LIKE '%' || reading || '%' ORDER BY LENGTH(reading) DESC, createdAt DESC LIMIT 40")
    suspend fun findContainedIn(reading: String): List<UserDictionaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: UserDictionaryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<UserDictionaryEntity>)

    @Update
    suspend fun update(entity: UserDictionaryEntity)

    @Query("DELETE FROM user_dictionary WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM user_dictionary")
    suspend fun deleteAll()
}

@Entity(
    tableName = "user_templates",
    indices = [Index(value = ["reading"])]
)
data class UserTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reading: String,
    val content: String,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = 0L
)

@Dao
interface UserTemplateDao {
    @Query("SELECT * FROM user_templates ORDER BY lastUsedAt DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<UserTemplateEntity>>

    @Query("SELECT * FROM user_templates ORDER BY lastUsedAt DESC, createdAt DESC, id DESC")
    suspend fun getAll(): List<UserTemplateEntity>

    @Query("SELECT * FROM user_templates WHERE reading = :reading ORDER BY lastUsedAt DESC, createdAt DESC, id DESC")
    suspend fun findExact(reading: String): List<UserTemplateEntity>

    @Query("UPDATE user_templates SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun markUsed(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE user_templates SET lastUsedAt = :timestamp WHERE reading = :reading AND content = :content")
    suspend fun markUsedByContent(reading: String, content: String, timestamp: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: UserTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<UserTemplateEntity>)

    @Update
    suspend fun update(entity: UserTemplateEntity)

    @Query("DELETE FROM user_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM user_templates")
    suspend fun deleteAll()
}

@Entity(
    tableName = "learned_words",
    indices = [
        Index(value = ["reading"]),
        Index(value = ["reading", "surface"], unique = true)
    ]
)
data class LearnedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reading: String,
    val surface: String,
    val usageCount: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Dao
interface LearnedWordDao {
    @Query("SELECT * FROM learned_words ORDER BY lastUsedAt DESC")
    fun observeAll(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words WHERE reading = :reading ORDER BY usageCount DESC, lastUsedAt DESC LIMIT 12")
    suspend fun findByReading(reading: String): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE reading LIKE :prefix || '%' ORDER BY usageCount DESC, lastUsedAt DESC LIMIT 12")
    suspend fun findByPrefix(prefix: String): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE :reading LIKE '%' || reading || '%' ORDER BY LENGTH(reading) DESC, usageCount DESC, lastUsedAt DESC LIMIT 50")
    suspend fun findContainedIn(reading: String): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE reading = :reading AND surface = :surface LIMIT 1")
    suspend fun findExact(reading: String, surface: String): LearnedWordEntity?

    @Query("SELECT * FROM learned_words ORDER BY lastUsedAt DESC")
    suspend fun getAll(): List<LearnedWordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearnedWordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LearnedWordEntity>)

    @Query("DELETE FROM learned_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM learned_words WHERE reading = :reading AND surface = :surface")
    suspend fun deleteByReadingAndSurface(reading: String, surface: String): Int

    @Query("DELETE FROM learned_words")
    suspend fun deleteAll()
}

@Entity(
    tableName = "learned_bigrams",
    indices = [
        Index(value = ["previousWord"]),
        Index(value = ["previousWord", "nextWord"], unique = true)
    ]
)
data class LearnedBigramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val previousWord: String,
    val nextWord: String,
    val usageCount: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Dao
interface LearnedBigramDao {
    @Query("SELECT nextWord FROM learned_bigrams WHERE previousWord = :previousWord ORDER BY usageCount DESC, lastUsedAt DESC LIMIT 10")
    suspend fun findNextWords(previousWord: String): List<String>

    @Query("SELECT * FROM learned_bigrams WHERE previousWord = :previousWord AND nextWord = :nextWord LIMIT 1")
    suspend fun findExact(previousWord: String, nextWord: String): LearnedBigramEntity?

    @Query("SELECT * FROM learned_bigrams ORDER BY lastUsedAt DESC")
    suspend fun getAll(): List<LearnedBigramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearnedBigramEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LearnedBigramEntity>)

    @Query("DELETE FROM learned_bigrams")
    suspend fun deleteAll()
}

@Serializable
data class CustomKeySpec(
    val index: Int,
    val label: String,
    val tapOutput: String,
    val flickLeft: String = "",
    val flickUp: String = "",
    val flickRight: String = "",
    val flickDown: String = ""
)

@Entity(tableName = "custom_keyboards")
data class CustomKeyboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val columns: Int = 3,
    val rows: Int = 4,
    val keysJson: String,
    val isActive: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface CustomKeyboardDao {
    @Query("SELECT * FROM custom_keyboards ORDER BY isActive DESC, updatedAt DESC")
    fun observeAll(): Flow<List<CustomKeyboardEntity>>

    @Query("SELECT * FROM custom_keyboards ORDER BY isActive DESC, updatedAt DESC")
    suspend fun getAll(): List<CustomKeyboardEntity>

    @Query("SELECT * FROM custom_keyboards WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<CustomKeyboardEntity?>

    @Query("SELECT * FROM custom_keyboards WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): CustomKeyboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomKeyboardEntity): Long

    @Update
    suspend fun update(entity: CustomKeyboardEntity)

    @Query("UPDATE custom_keyboards SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActive(id: Long)

    @Query("DELETE FROM custom_keyboards WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_keyboards")
    suspend fun deleteAll()
}
