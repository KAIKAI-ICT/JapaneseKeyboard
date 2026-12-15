package com.kazumaproject.markdownhelperkeyboard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
        CustomKeyboardEntity::class,
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(ItemTypeConverter::class)
abstract class SumireDatabase : RoomDatabase() {
    abstract fun clipboardHistoryDao(): ClipboardHistoryDao
    abstract fun candidateOrderOverrideDao(): CandidateOrderOverrideDao
    abstract fun userDictionaryDao(): UserDictionaryDao
    abstract fun userTemplateDao(): UserTemplateDao
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun customKeyboardDao(): CustomKeyboardDao

    companion object {
        @Volatile
        private var INSTANCE: SumireDatabase? = null

        fun getInstance(context: Context): SumireDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SumireDatabase::class.java,
                    "sumire_keyboard.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
