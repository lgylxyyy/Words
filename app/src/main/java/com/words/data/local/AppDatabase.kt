package com.words.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.words.data.local.dao.*
import com.words.data.local.entity.*

@Database(
    entities = [
        WordBookEntity::class,
        WordGroupEntity::class,
        WordEntryEntity::class,
        WordMasteryEntity::class,
        LearningProgressEntity::class,
        SavedWordEntity::class,
        QueryHistoryEntity::class,
        StudySettingsEntity::class,
        StudyRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun wordBookDao(): WordBookDao
    abstract fun wordGroupDao(): WordGroupDao
    abstract fun wordEntryDao(): WordEntryDao
    abstract fun wordMasteryDao(): WordMasteryDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun savedWordDao(): SavedWordDao
    abstract fun queryHistoryDao(): QueryHistoryDao
    abstract fun studySettingsDao(): StudySettingsDao
    abstract fun studyRecordDao(): StudyRecordDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "words.db"
                ).build().also { instance = it }
            }
        }
    }
}
