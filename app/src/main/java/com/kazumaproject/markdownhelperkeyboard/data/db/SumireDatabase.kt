package com.kazumaproject.markdownhelperkeyboard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kazumaproject.markdownhelperkeyboard.candidate_order.database.CandidateOrderOverrideDao
import com.kazumaproject.markdownhelperkeyboard.candidate_order.database.CandidateOrderOverrideEntity
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryDao
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ItemTypeConverter

@Database(
    entities = [
        ClipboardHistoryItem::class,
        CandidateOrderOverrideEntity::class,
        UserDictionaryEntity::class,
        UserTemplateEntity::class,
        LearnedWordEntity::class,
        LearnedBigramEntity::class,
        CustomKeyboardEntity::class,
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(ItemTypeConverter::class)
abstract class SumireDatabase : RoomDatabase() {
    abstract fun clipboardHistoryDao(): ClipboardHistoryDao
    abstract fun candidateOrderOverrideDao(): CandidateOrderOverrideDao
    abstract fun userDictionaryDao(): UserDictionaryDao
    abstract fun userTemplateDao(): UserTemplateDao
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun learnedBigramDao(): LearnedBigramDao
    abstract fun customKeyboardDao(): CustomKeyboardDao

    companion object {
        @Volatile
        private var INSTANCE: SumireDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learned_bigrams` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `previousWord` TEXT NOT NULL,
                        `nextWord` TEXT NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_learned_bigrams_previousWord` ON `learned_bigrams` (`previousWord`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_learned_bigrams_previousWord_nextWord` ON `learned_bigrams` (`previousWord`, `nextWord`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_templates` ADD COLUMN `lastUsedAt` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): SumireDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SumireDatabase::class.java,
                    "sumire_keyboard.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}
