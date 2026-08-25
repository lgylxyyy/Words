package com.words.data.repository

import com.words.data.local.dao.LearningProgressDao
import com.words.data.local.dao.StudyRecordDao
import com.words.data.local.dao.WordBookDao
import com.words.data.local.dao.WordEntryDao
import com.words.data.local.dao.WordGroupDao
import com.words.data.local.dao.WordMasteryDao
import com.words.data.local.entity.LearningProgressEntity
import com.words.data.local.entity.StudyRecordEntity
import com.words.data.local.entity.WordBookEntity
import com.words.data.local.entity.WordEntryEntity
import com.words.data.local.entity.WordGroupEntity
import com.words.data.local.entity.WordMasteryEntity
import kotlinx.coroutines.flow.first

/**
 * 一次学习会话中的一个单词组（主词 + 派生词）。
 */
data class StudyGroup(
    val groupId: Long,
    val groupIndex: Int,
    val entries: List<WordEntryEntity>  // 已按主词在前排好序
)

/**
 * 学习 Repository：加载会话卡片、更新进度、记录学习记录。
 */
class StudyRepository(
    private val wordBookDao: WordBookDao,
    private val wordGroupDao: WordGroupDao,
    private val wordEntryDao: WordEntryDao,
    private val progressDao: LearningProgressDao,
    private val recordDao: StudyRecordDao,
    private val masteryDao: WordMasteryDao
) {
    /**
     * 获取当前学习词书：优先取有进度的，否则取最新导入的。
     */
    suspend fun getActiveBook(): WordBookEntity? {
        val books = wordBookDao.observeAll().first()
        // 优先 isCurrent 标记的当前词书
        books.firstOrNull { it.isCurrent }?.let { return it }
        // 回退：有进度的书优先，否则最新导入
        val progressBooks = progressDao.observeAll().first().map { it.bookId }
        progressBooks.forEach { pid ->
            books.firstOrNull { it.id == pid }?.let { return it }
        }
        return books.firstOrNull()
    }

    suspend fun getProgress(bookId: Long): LearningProgressEntity? = progressDao.getByBook(bookId)

    /** 根据 groupId 获取单词列表（会话恢复用） */
    suspend fun getWordEntriesByGroupId(groupId: Long): List<WordEntryEntity> {
        return wordEntryDao.getByGroup(groupId).sortedBy { !it.isMainWord }
    }

    /** 根据 wordId 获取单词条目（复习页组装用）。 */
    suspend fun getEntryById(wordId: Long): WordEntryEntity? = wordEntryDao.getById(wordId)

    /** 获取整本词书所有非空释义（选义选项补充源） */
    suspend fun getAllDefinitions(bookId: Long): List<String> {
        val groups = wordGroupDao.getByBook(bookId)
        return groups.flatMap { wordEntryDao.getByGroup(it.id) }
            .map { it.definition }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /**
     * 构建一次学习会话的组列表。
     * 从 currentGroupIndex 起取 groupCount 组，每组包含主词+派生词。
     */
    suspend fun buildSession(
        bookId: Long,
        currentGroupIndex: Int,
        groupCount: Int
    ): List<StudyGroup> {
        val groups = wordGroupDao.getByBook(bookId)
            .filter { it.groupIndex >= currentGroupIndex }
            .take(groupCount)
        return groups.map { g ->
            val entries = wordEntryDao.getByGroup(g.id)
                .sortedBy { !it.isMainWord }  // 主词在前，派生词在后
            StudyGroup(
                groupId = g.id,
                groupIndex = g.groupIndex,
                entries = entries
            )
        }
    }

    /**
     * 保存当前进度（退出学习时调用，不累加学习记录）。
     */
    suspend fun saveProgress(
        bookId: Long,
        currentGroupIndex: Int,
        mode: String,
        totalGroups: Int
    ) {
        val completed = (currentGroupIndex + 1) >= totalGroups
        val now = System.currentTimeMillis()
        val existing = progressDao.getByBook(bookId)
        if (existing != null) {
            progressDao.update(
                existing.copy(
                    currentGroupIndex = currentGroupIndex,
                    lastStudyTime = now,
                    isCompleted = completed,
                    studyMode = mode
                )
            )
        } else {
            progressDao.insert(
                LearningProgressEntity(
                    bookId = bookId,
                    currentGroupIndex = currentGroupIndex,
                    lastStudyTime = now,
                    isCompleted = completed,
                    studyMode = mode
                )
            )
        }
    }

    /**
     * 完成学习：推进进度 + 累加学习记录。
     */
    suspend fun finishSession(
        bookId: Long,
        groupsStudied: Int,
        wordsStudied: Int,
        mode: String,
        lastGroupIndex: Int,
        totalGroups: Int
    ) {
        // 更新进度
        val newIndex = (lastGroupIndex + 1).coerceAtMost(totalGroups)
        val completed = newIndex >= totalGroups
        val now = System.currentTimeMillis()
        val existing = progressDao.getByBook(bookId)
        if (existing != null) {
            progressDao.update(
                existing.copy(
                    currentGroupIndex = newIndex,
                    lastStudyTime = now,
                    isCompleted = completed,
                    studyMode = mode
                )
            )
        } else {
            progressDao.insert(
                LearningProgressEntity(
                    bookId = bookId,
                    currentGroupIndex = newIndex,
                    lastStudyTime = now,
                    isCompleted = completed,
                    studyMode = mode
                )
            )
        }
        // 累加学习记录（按天）
        val date = java.time.LocalDate.now().toString()
        recordDao.upsertAccumulate(
            date = date,
            newGroups = groupsStudied,
            newWords = wordsStudied,
            reviewedWords = 0,
            duration = 0L
        )
    }

    // ===== 掌握度持久化 + 艾宾浩斯复习调度（v4） =====

    /** 获取某词书中已存在的掌握度记录（以 wordId 为键）。 */
    suspend fun getMasteryMap(bookId: Long): Map<Long, WordMasteryEntity> =
        masteryDao.getByBook(bookId).associateBy { it.wordId }

    /** 写入/更新一条掌握度记录（不存在则插入，存在则更新）。 */
    suspend fun upsertMastery(mastery: WordMasteryEntity) {
        val existing = masteryDao.getByWordId(mastery.wordId)
        if (existing == null) masteryDao.insert(mastery)
        else masteryDao.update(mastery.copy(bookId = mastery.bookId))
    }

    /** 批量写入掌握度记录。 */
    suspend fun upsertMasteries(list: List<WordMasteryEntity>) {
        list.forEach { upsertMastery(it) }
    }

    /**
     * 获取到期复习队列（艾宾浩斯 + 错误权重）。
     * 过滤：isOfficial（选义+拼写均通过）且 nextReviewTime <= now；
     * 排序：先到期时间升序，再错误次数降序（错得多优先复习）；取 limit 条。
     */
    suspend fun getDueReviews(bookId: Long, limit: Int, now: Long): List<WordMasteryEntity> =
        masteryDao.getDueReviews(bookId, limit, now)

    companion object {
        // 艾宾浩斯遗忘曲线阶段间隔（天）
        val EBBINGHAUS_STAGES = listOf(1, 2, 4, 7, 15, 30, 60)

        const val DAY_MS = 24L * 60 * 60 * 1000

        /** 有效复习间隔 = 基础间隔天数 / (1 + 0.3×错误次数)，错误越多次复习越频繁。 */
        fun effectiveIntervalDays(stage: Int, errorCount: Int): Int {
            val base = EBBINGHAUS_STAGES[stage.coerceIn(0, EBBINGHAUS_STAGES.lastIndex)]
            val factor = 1 + 0.3 * errorCount
            // base 是 Int、factor 是 Double → 结果是 Double；先转 Double 再取整到 Int（最小 1）
            return (base.toDouble() / factor).toInt().coerceAtLeast(1)
        }

        /** 答对：stage+1，下次复习 = now + 有效间隔。 */
        fun advanceStageOnCorrect(m: WordMasteryEntity, now: Long): WordMasteryEntity =
            m.copy(
                reviewStage = m.reviewStage + 1,
                nextReviewTime = now + effectiveIntervalDays(m.reviewStage + 1, m.errorCount) * DAY_MS,
                lastReviewTime = now
            )

        /** 答错：stage 归零，错误+1，下次复习 = now + 最短有效间隔（1天）。 */
        fun resetStageOnWrong(m: WordMasteryEntity, now: Long): WordMasteryEntity =
            m.copy(
                reviewStage = 0,
                errorCount = m.errorCount + 1,
                nextReviewTime = now + effectiveIntervalDays(0, m.errorCount + 1) * DAY_MS,
                lastReviewTime = now
            )
    }
}
