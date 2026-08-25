package com.words.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.words.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WordBookDao {
    @Insert
    suspend fun insert(book: WordBookEntity)

    @Query("SELECT * FROM word_books ORDER BY importTime DESC")
    fun observeAll(): Flow<List<WordBookEntity>>

    @Query("SELECT * FROM word_books WHERE id = :id")
    suspend fun getById(id: Long): WordBookEntity?

    @Query("DELETE FROM word_books WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE word_books SET name = :name, totalGroups = :totalGroups WHERE id = :id")
    suspend fun update(id: Long, name: String, totalGroups: Int)

    @Query("UPDATE word_books SET isCurrent = 0")
    suspend fun clearCurrent()

    @Query("UPDATE word_books SET isCurrent = 1 WHERE id = :id")
    suspend fun setCurrent(id: Long)

    @Query("UPDATE word_books SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)
}

@Dao
interface WordGroupDao {
    @Insert
    suspend fun insertAll(groups: List<WordGroupEntity>)

    @Query("SELECT IFNULL(MAX(id), 0) FROM word_groups")
    suspend fun maxId(): Long

    @Query("SELECT * FROM word_groups WHERE bookId = :bookId ORDER BY groupIndex ASC")
    fun observeByBook(bookId: Long): Flow<List<WordGroupEntity>>

    @Query("SELECT * FROM word_groups WHERE bookId = :bookId ORDER BY groupIndex ASC")
    suspend fun getByBook(bookId: Long): List<WordGroupEntity>

    @Transaction
    @Query("SELECT * FROM word_groups WHERE bookId = :bookId ORDER BY groupIndex ASC")
    suspend fun getGroupsWithEntries(bookId: Long): List<GroupWithEntries>

    @Query("DELETE FROM word_groups WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)
}

@Dao
interface WordEntryDao {
    @Insert
    suspend fun insertAll(entries: List<WordEntryEntity>)

    @Query("SELECT IFNULL(MAX(id), 0) FROM word_entries")
    suspend fun maxId(): Long

    @Query("SELECT * FROM word_entries WHERE groupId = :groupId ORDER BY id ASC")
    suspend fun getByGroup(groupId: Long): List<WordEntryEntity>

    @Query("SELECT * FROM word_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntryEntity?

    @Query("SELECT * FROM word_entries WHERE word = :word LIMIT 1")
    suspend fun getByWord(word: String): WordEntryEntity?

    @Query("SELECT * FROM word_entries WHERE groupId IN (:groupIds)")
    suspend fun getByGroups(groupIds: List<Long>): List<WordEntryEntity>

    @Query("SELECT COUNT(*) FROM word_entries WHERE groupId IN (SELECT id FROM word_groups WHERE bookId = :bookId)")
    suspend fun countByBook(bookId: Long): Int

    @Query("DELETE FROM word_entries WHERE groupId IN (SELECT id FROM word_groups WHERE bookId = :bookId)")
    suspend fun deleteByBook(bookId: Long)
}

@Dao
interface WordMasteryDao {
    @Insert
    suspend fun insert(mastery: WordMasteryEntity)

    @Insert
    suspend fun insertAll(list: List<WordMasteryEntity>)

    @Update
    suspend fun update(mastery: WordMasteryEntity)

    @Query("SELECT * FROM word_mastery WHERE wordId = :wordId")
    suspend fun getByWordId(wordId: Long): WordMasteryEntity?

    @Query("SELECT * FROM word_mastery")
    fun observeAll(): Flow<List<WordMasteryEntity>>

    @Query("SELECT * FROM word_mastery")
    suspend fun getAll(): List<WordMasteryEntity>

    @Query("SELECT * FROM word_mastery WHERE bookId = :bookId")
    suspend fun getByBook(bookId: Long): List<WordMasteryEntity>

    @Query("DELETE FROM word_mastery WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)

    /**
     * 到期复习队列（v4）：isOfficial（选义+拼写都通过）且 nextReviewTime <= now，
     * 按到期时间升序取 limit 条。
     */
    @Query(
        """
        SELECT * FROM word_mastery
        WHERE bookId = :bookId AND choicePassed = 1 AND spellingPassed = 1
          AND nextReviewTime > 0 AND nextReviewTime <= :now
        ORDER BY nextReviewTime ASC
        LIMIT :limit
        """
    )
    suspend fun getDueReviews(bookId: Long, limit: Int, now: Long): List<WordMasteryEntity>
}

@Dao
interface LearningProgressDao {
    @Insert
    suspend fun insert(progress: LearningProgressEntity)

    @Update
    suspend fun update(progress: LearningProgressEntity)

    @Query("SELECT * FROM learning_progress WHERE bookId = :bookId")
    suspend fun getByBook(bookId: Long): LearningProgressEntity?

    @Query("SELECT * FROM learning_progress")
    fun observeAll(): Flow<List<LearningProgressEntity>>

    @Query("DELETE FROM learning_progress WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)
}

@Dao
interface SavedWordDao {
    @Insert
    suspend fun insert(word: SavedWordEntity)

    @Insert
    suspend fun insertAll(words: List<SavedWordEntity>)

    @Update
    suspend fun update(word: SavedWordEntity)

    @Query("DELETE FROM saved_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_words")
    suspend fun deleteAll()

    @Query("SELECT * FROM saved_words ORDER BY savedTime DESC")
    fun observeAll(): Flow<List<SavedWordEntity>>

    @Query("SELECT * FROM saved_words WHERE word = :word LIMIT 1")
    suspend fun getByWord(word: String): SavedWordEntity?

    @Query("SELECT * FROM saved_words WHERE wordId = :wordId LIMIT 1")
    suspend fun getByWordId(wordId: Long): SavedWordEntity?

    @Query("SELECT * FROM saved_words WHERE bookId = :bookId")
    suspend fun getAllByBook(bookId: Long): List<SavedWordEntity>

    @Query("DELETE FROM saved_words WHERE wordId = :wordId")
    suspend fun deleteByWordId(wordId: Long)
}

@Dao
interface QueryHistoryDao {
    @Insert
    suspend fun insert(history: QueryHistoryEntity)

    @Query("SELECT * FROM query_history ORDER BY queryTime DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<QueryHistoryEntity>

    @Query("""
        DELETE FROM query_history WHERE id NOT IN
            (SELECT id FROM query_history ORDER BY queryTime DESC LIMIT :keep)
    """)
    suspend fun trimTo(keep: Int)

    // 同一单词重复查询：不新增，仅更新 queryTime 使其置顶
    @Query("UPDATE query_history SET queryTime = :time WHERE word = :word")
    suspend fun touch(word: String, time: Long)
}

@Dao
interface StudySettingsDao {
    @Insert
    suspend fun insert(settings: StudySettingsEntity)

    @Update
    suspend fun update(settings: StudySettingsEntity)

    @Query("SELECT * FROM study_settings WHERE id = 0")
    suspend fun get(): StudySettingsEntity?

    @Query("SELECT * FROM study_settings WHERE id = 0")
    fun observe(): Flow<StudySettingsEntity?>
}

@Dao
interface StudyRecordDao {
    // 累加式插入：同日记录叠加而非覆盖（v4.1）
    @Query("""
        INSERT INTO study_records (date, newGroups, newWords, reviewedWords, studyDuration)
        VALUES (:date, :newGroups, :newWords, :reviewedWords, :duration)
        ON CONFLICT(date) DO UPDATE SET
            newGroups = newGroups + excluded.newGroups,
            newWords = newWords + excluded.newWords,
            reviewedWords = reviewedWords + excluded.reviewedWords,
            studyDuration = studyDuration + excluded.studyDuration
    """)
    suspend fun upsertAccumulate(date: String, newGroups: Int, newWords: Int, reviewedWords: Int, duration: Long)

    @Query("SELECT * FROM study_records WHERE date = :date")
    suspend fun getByDate(date: String): StudyRecordEntity?

    @Query("SELECT * FROM study_records ORDER BY date DESC")
    suspend fun getAll(): List<StudyRecordEntity>

    @Query("SELECT * FROM study_records WHERE date >= :from AND date <= :to ORDER BY date ASC")
    suspend fun getBetween(from: String, to: String): List<StudyRecordEntity>
}
