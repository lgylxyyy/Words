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
    version = 7,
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
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build().also { instance = it }
            }
        }

        /**
         * v1→v2：word_books 增加 isCurrent 列，并将最新导入的词书设为当前。
         */
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE word_books ADD COLUMN isCurrent INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE word_books SET isCurrent = 1 WHERE id = " +
                        "(SELECT id FROM word_books ORDER BY importTime DESC LIMIT 1)"
                )
            }
        }

        /**
         * v2→v3：study_settings 增加 studyUnit 和 reviewCount 列。
         */
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_settings ADD COLUMN studyUnit TEXT NOT NULL DEFAULT 'group'")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN reviewCount INTEGER NOT NULL DEFAULT 20")
            }
        }

        /**
         * v3→v4：study_settings 增加 sessionState 列（JSON 会话状态）。
         */
        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_settings ADD COLUMN sessionState TEXT DEFAULT NULL")
            }
        }

        /**
         * v4→v5：study_settings 增加 highlightMainWord 和 shuffleReading 列。
         */
        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_settings ADD COLUMN highlightMainWord INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN shuffleReading INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v5→v6：study_settings 增加 preferSynonym 列（选义干扰项优先同组派生词）。
         */
        /** v6→v7：study_settings 增加每日学习计划字段（weeklyPlanEnabled / 星期范围 / 每日推进）。 */
        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_settings ADD COLUMN weeklyPlanEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN studyWeekdayStart INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN studyWeekdayEnd INTEGER NOT NULL DEFAULT 7")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN dailyPlanStart INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN dailyPlanDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN dailyPlanDone INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN notificationEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN notificationHour INTEGER NOT NULL DEFAULT 20")
                db.execSQL("ALTER TABLE study_settings ADD COLUMN notificationMinute INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_settings ADD COLUMN preferSynonym INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
