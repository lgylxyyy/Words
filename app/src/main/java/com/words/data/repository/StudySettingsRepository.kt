package com.words.data.repository

import com.words.data.local.AppDatabase
import com.words.data.local.dao.StudySettingsDao
import com.words.data.local.entity.StudySettingsEntity
import kotlinx.coroutines.flow.Flow

/**
 * 学习设置 Repository：单例设置行（id=0）。
 */
class StudySettingsRepository(
    private val dao: StudySettingsDao
) {
    companion object {
        // 与设计文档 StudySettingsEntity 默认值保持一致
        const val GROUPS_PER_SESSION_DEFAULT = 20
        const val STUDY_MODE_DEFAULT = "reading"
        const val ACCENT_DEFAULT = "american"
        const val THEME_MODE_DEFAULT = "system"
    }

    fun observe(): Flow<StudySettingsEntity?> = dao.observe()

    suspend fun getSettings(): StudySettingsEntity {
        return dao.get() ?: StudySettingsEntity().also { dao.insert(it) }
    }

    suspend fun setGroupsPerSession(n: Int) {
        val s = getSettings()
        dao.update(s.copy(groupsPerSession = n))
    }

    suspend fun setStudyMode(mode: String) {
        val s = getSettings()
        dao.update(s.copy(studyMode = mode))
    }

    suspend fun setAutoPronounce(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(autoPronounce = enabled))
    }

    suspend fun setAccent(accent: String) {
        val s = getSettings()
        dao.update(s.copy(accent = accent))
    }

    suspend fun setThemeMode(mode: String) {
        val s = getSettings()
        dao.update(s.copy(themeMode = mode))
    }

    suspend fun setStudyUnit(unit: String) {
        val s = getSettings()
        dao.update(s.copy(studyUnit = unit))
    }

    suspend fun setReviewCount(n: Int) {
        val s = getSettings()
        dao.update(s.copy(reviewCount = n))
    }

    suspend fun setSessionState(json: String?) {
        val s = getSettings()
        dao.update(s.copy(sessionState = json))
    }

    suspend fun getSessionState(): String? {
        return getSettings().sessionState
    }

    suspend fun setHighlightMainWord(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(highlightMainWord = enabled))
    }

    suspend fun setShuffleReading(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(shuffleReading = enabled))
    }

    suspend fun setPreferSynonym(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(preferSynonym = enabled))
    }

    // ===== 每日学习计划（v1.9.5）=====

    suspend fun setWeeklyPlanEnabled(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(weeklyPlanEnabled = enabled))
    }

    suspend fun setStudyWeekday(start: Int, end: Int) {
        val s = getSettings()
        dao.update(s.copy(studyWeekdayStart = start.coerceIn(1, 7), studyWeekdayEnd = end.coerceIn(1, 7)))
    }

    suspend fun setDailyPlanStart(start: Int, day: Int, done: Boolean) {
        val s = getSettings()
        dao.update(s.copy(dailyPlanStart = start, dailyPlanDay = day, dailyPlanDone = done))
    }

    // ===== 通知管理（v1.9.6 学习提醒）=====

    suspend fun setNotificationEnabled(enabled: Boolean) {
        val s = getSettings()
        dao.update(s.copy(notificationEnabled = enabled))
    }

    suspend fun setNotificationTime(hour: Int, minute: Int) {
        val s = getSettings()
        dao.update(s.copy(notificationHour = hour.coerceIn(0, 23), notificationMinute = minute.coerceIn(0, 59)))
    }
}
