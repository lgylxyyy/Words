package com.words.data.repository

import androidx.room.withTransaction
import com.words.data.local.AppDatabase
import com.words.data.local.dao.*
import com.words.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.ByteArrayOutputStream

/**
 * 词书 Repository：管理词书、单词组、单词条目、当前词书、统计与导出。
 */
class WordBookRepository(
    private val db: AppDatabase,
    private val wordBookDao: WordBookDao,
    private val wordGroupDao: WordGroupDao,
    private val wordEntryDao: WordEntryDao,
    private val wordMasteryDao: WordMasteryDao,
    private val learningProgressDao: LearningProgressDao,
    private val savedWordDao: SavedWordDao,
    private val studySettingsDao: StudySettingsDao
) {
    fun observeBooks(): Flow<List<WordBookEntity>> = wordBookDao.observeAll()

    suspend fun getBook(bookId: Long): WordBookEntity? = wordBookDao.getById(bookId)

    suspend fun getGroups(bookId: Long): List<WordGroupEntity> = wordGroupDao.getByBook(bookId)

    suspend fun getGroupsWithEntries(bookId: Long): List<GroupWithEntries> =
        wordGroupDao.getGroupsWithEntries(bookId)

    suspend fun getEntries(groupId: Long): List<WordEntryEntity> = wordEntryDao.getByGroup(groupId)

    suspend fun getEntriesByGroups(groupIds: List<Long>): List<WordEntryEntity> =
        wordEntryDao.getByGroups(groupIds)

    suspend fun countWords(bookId: Long): Int = wordEntryDao.countByBook(bookId)

    /** 设为当前词书：清除其他，标记此书。 */
    suspend fun setCurrentBook(bookId: Long) {
        db.withTransaction {
            wordBookDao.clearCurrent()
            wordBookDao.setCurrent(bookId)
        }
    }

    /** 重命名词书。 */
    suspend fun renameBook(bookId: Long, newName: String) {
        wordBookDao.rename(bookId, newName)
    }

    /** 删除词书及其全部数据（条目/组/掌握度/进度/生词）。 */
    suspend fun deleteBook(bookId: Long) {
        db.withTransaction {
            val saved = savedWordDao.getAllByBook(bookId)
            saved.forEach { savedWordDao.deleteById(it.id) }
            wordMasteryDao.deleteByBook(bookId)
            wordEntryDao.deleteByBook(bookId)
            wordGroupDao.deleteByBook(bookId)
            wordBookDao.deleteById(bookId)
            clearSessionState()
        }
    }

    /** 删除某词书的学习进度（掌握度 + 进度），保留词书本身。 */
    suspend fun deleteProgress(bookId: Long) {
        db.withTransaction {
            wordMasteryDao.deleteByBook(bookId)
            learningProgressDao.deleteByBook(bookId)
            clearSessionState()
        }
    }

    /** 清除已保存的学习会话状态（删进度/删词书后旧会话失效）。 */
    private suspend fun clearSessionState() {
        val settings = studySettingsDao.get() ?: return
        studySettingsDao.update(settings.copy(sessionState = null))
    }

    /**
     * 导入一本词书（事务性）：写入词书 + 组 + 全部条目。
     *
     * 解析器产出的组/条目 id 从 1 开始（每本书都一样），直接插入会与已有书的主键冲突。
     * 这里按当前表最大 id 续接重映射，保证 id 全局唯一；同时重映射条目的 groupId。
     */
    suspend fun importBook(book: WordBookEntity, groups: List<WordGroupEntity>, entries: List<WordEntryEntity>) {
        db.withTransaction {
            wordBookDao.insert(book)
            val nextGroupId = wordGroupDao.maxId() + 1
            val nextEntryId = wordEntryDao.maxId() + 1
            val groupIdMap = mutableMapOf<Long, Long>()
            val newGroups = groups.mapIndexed { i, g ->
                val newId = nextGroupId + i
                groupIdMap[g.id] = newId
                g.copy(id = newId, bookId = book.id)
            }
            val newEntries = entries.mapIndexed { i, e ->
                e.copy(id = nextEntryId + i, groupId = groupIdMap[e.groupId] ?: 0L)
            }
            wordGroupDao.insertAll(newGroups)
            wordEntryDao.insertAll(newEntries)
        }
    }

    suspend fun findEntryByWord(word: String): WordEntryEntity? = wordEntryDao.getByWord(word)

    /**
     * 导出词书为 .xlsx 字节流（格式与导入一致：序号/单词/音标/释义，主词带序号、派生词空）。
     */
    suspend fun exportBook(bookId: Long): ByteArray {
        val groups = wordGroupDao.getByBook(bookId)
        val groupIds = groups.map { it.id }
        val entries = wordEntryDao.getByGroups(groupIds)
        // 按组排序，组内主词在前
        val byGroup = entries.groupBy { it.groupId }
        val orderedEntries = groups.flatMap { g ->
            byGroup[g.id].orEmpty().sortedBy { !it.isMainWord }
        }

        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("单词")
        val headerFont = workbook.createFont().apply { bold = true }
        val headerStyle = workbook.createCellStyle().apply { setFont(headerFont) }

        val header = sheet.createRow(0)
        listOf("序号", "单词", "音标", "释义").forEachIndexed { i, h ->
            header.createCell(i).apply { setCellValue(h); cellStyle = headerStyle }
        }

        var rowIdx = 1
        var seq = 0
        orderedEntries.forEach { e ->
            if (e.isMainWord) seq++
            val row = sheet.createRow(rowIdx++)
            if (e.isMainWord) row.createCell(0).setCellValue(seq.toDouble())
            row.createCell(1).setCellValue(e.word)
            row.createCell(2).setCellValue(e.phonetic)
            row.createCell(3).setCellValue(e.definition)
        }
        (0..3).forEach { sheet.autoSizeColumn(it) }

        val bos = ByteArrayOutputStream()
        workbook.use { it.write(bos) }
        return bos.toByteArray()
    }
}
