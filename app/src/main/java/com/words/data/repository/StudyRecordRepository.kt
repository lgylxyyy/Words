package com.words.data.repository

import com.words.data.local.dao.StudyRecordDao
import com.words.data.local.entity.StudyRecordEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 学习记录 Repository：统计页数据源。
 */
class StudyRecordRepository(
    private val dao: StudyRecordDao
) {
    companion object {
        @Volatile
        private var dateFormat: SimpleDateFormat? = null

        fun today(): String {
            val f = dateFormat ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).also { dateFormat = it }
            return f.format(Date())
        }
    }

    /**
     * 累加记录今日学习：新学组数 / 新学单词数 / 复习单词数 / 时长(ms)。
     */
    suspend fun recordToday(newGroups: Int, newWords: Int, reviewedWords: Int, durationMs: Long) {
        dao.upsertAccumulate(
            date = today(),
            newGroups = newGroups,
            newWords = newWords,
            reviewedWords = reviewedWords,
            duration = durationMs
        )
    }

    suspend fun getByDate(date: String): StudyRecordEntity? = dao.getByDate(date)

    suspend fun getAll(): List<StudyRecordEntity> = dao.getAll()

    suspend fun getBetween(from: String, to: String): List<StudyRecordEntity> = dao.getBetween(from, to)
}
