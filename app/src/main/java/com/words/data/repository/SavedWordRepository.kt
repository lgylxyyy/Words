package com.words.data.repository

import com.words.data.local.dao.SavedWordDao
import com.words.data.local.entity.SavedWordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 生词本 Repository：收藏/移除、背诵连续通过计数（达 2 自动移除）。
 */
class SavedWordRepository(
    private val dao: SavedWordDao
) {
    fun observeAll(): Flow<List<SavedWordEntity>> = dao.observeAll()

    /** 实时观察所有已收藏单词的 wordId 集合（跨词书，不按 bookId 过滤）。 */
    fun observeSavedWordIds(): Flow<Set<Long>> =
        dao.observeAll().map { list -> list.mapNotNull { it.wordId }.toSet() }

    /**
     * 收藏一个单词；已在生词本中返回 false。
     */
    suspend fun add(word: String, phonetic: String, definition: String, wordId: Long?, bookId: Long?): Boolean {
        val existing = dao.getByWord(word)
        if (existing != null) return false
        dao.insert(
            SavedWordEntity(
                word = word,
                phonetic = phonetic,
                definition = definition,
                wordId = wordId,
                bookId = bookId,
                savedTime = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun remove(id: Long) = dao.deleteById(id)

    suspend fun removeAll() = dao.deleteAll()

    suspend fun isSaved(word: String): Boolean = dao.getByWord(word) != null

    /** 某词书内已收藏单词的 wordId 集合。 */
    suspend fun getSavedWordIdsByBook(bookId: Long): Set<Long> =
        dao.getAllByBook(bookId).mapNotNull { it.wordId }.toSet()

    /** 按 wordId 移除收藏（用于详情页取消收藏）。 */
    suspend fun removeByWordId(wordId: Long) = dao.deleteByWordId(wordId)

    /**
     * 背诵成功 +1；达到 2 次自动移除，返回是否被移除。
     */
    suspend fun onReciteSuccess(id: Long): Boolean {
        val saved = dao.getByWordId(id) ?: return false
        val newCount = saved.consecutivePassCount + 1
        if (newCount >= 2) {
            dao.deleteById(id)
            return true
        }
        dao.update(saved.copy(consecutivePassCount = newCount))
        return false
    }
}
