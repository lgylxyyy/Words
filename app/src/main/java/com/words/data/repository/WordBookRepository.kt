package com.words.data.repository

import androidx.room.withTransaction
import com.words.data.local.AppDatabase
import com.words.data.local.dao.*
import com.words.data.local.entity.*
import kotlinx.coroutines.flow.Flow

/**
 * 词书 Repository：管理词书、单词组、单词条目。
 */
class WordBookRepository(
    private val db: AppDatabase,
    private val wordBookDao: WordBookDao,
    private val wordGroupDao: WordGroupDao,
    private val wordEntryDao: WordEntryDao
) {
    fun observeBooks(): Flow<List<WordBookEntity>> = wordBookDao.observeAll()

    suspend fun getBook(bookId: Long): WordBookEntity? = wordBookDao.getById(bookId)

    suspend fun getGroups(bookId: Long): List<WordGroupEntity> = wordGroupDao.getByBook(bookId)

    suspend fun getEntries(groupId: Long): List<WordEntryEntity> = wordEntryDao.getByGroup(groupId)

    suspend fun getEntriesByGroups(groupIds: List<Long>): List<WordEntryEntity> =
        wordEntryDao.getByGroups(groupIds)

    /**
     * 导入一本词书（事务性）：写入词书 + 组 + 全部条目。
     */
    suspend fun importBook(book: WordBookEntity, groups: List<WordGroupEntity>, entries: List<WordEntryEntity>) {
        db.withTransaction {
            wordBookDao.insert(book)
            wordGroupDao.insertAll(groups)
            wordEntryDao.insertAll(entries)
        }
    }

    suspend fun deleteBook(bookId: Long) {
        db.withTransaction {
            wordEntryDao.deleteByBook(bookId)
            wordGroupDao.deleteByBook(bookId)
            wordBookDao.deleteById(bookId)
        }
    }

    suspend fun findEntryByWord(word: String): WordEntryEntity? = wordEntryDao.getByWord(word)
}
