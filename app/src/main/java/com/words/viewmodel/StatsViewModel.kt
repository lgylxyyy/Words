package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.local.entity.StudyRecordEntity
import com.words.data.repository.StudyRecordRepository
import com.words.data.repository.StudyRepository
import com.words.data.repository.StudySettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 统计页 ViewModel：展示今日学习数量 + 每日计划剩余进度（v1.9.5）。
 */
data class StatsUiState(
    val isLoading: Boolean = true,
    val todayRecord: StudyRecordEntity? = null,   // 今日背词记录（新学组/词数）
    val weeklyPlanEnabled: Boolean = false,        // 是否启用每日计划
    val isRestDay: Boolean = false,                // 今日是否休息日
    val planStart: Int = 0,                        // 今日计划起始组索引（0 基）
    val planCount: Int = 0,                        // 今日计划组数
    val totalGroups: Int = 0                       // 当前词书总组数
)

class StatsViewModel(
    private val recordRepository: StudyRecordRepository,
    private val settingsRepository: StudySettingsRepository,
    private val studyRepository: StudyRepository,
    private val getSettings: suspend () -> StudySettingsEntity
) : ViewModel() {

    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val todayRecord = recordRepository.getByDate(StudyRecordRepository.today())
            val settings = getSettings()
            val book = studyRepository.getActiveBook()
            val planEnabled = settings.weeklyPlanEnabled

            // 每日计划：按星期计算今日是否休息 + 起始范围
            val isRestDay = planEnabled && todayWeekday() !in settings.studyWeekdayStart..settings.studyWeekdayEnd
            val epochDay = todayEpochDay()
            // 跨天且上一批已背完 → 今日应从下一批开始
            val planStart = if (planEnabled && !isRestDay &&
                settings.dailyPlanDay != epochDay && settings.dailyPlanDone) {
                settings.dailyPlanStart + settings.groupsPerSession
            } else settings.dailyPlanStart

            _state.value = _state.value.copy(
                isLoading = false,
                todayRecord = todayRecord,
                weeklyPlanEnabled = planEnabled,
                isRestDay = isRestDay,
                planStart = planStart,
                planCount = settings.groupsPerSession,
                totalGroups = book?.totalGroups ?: 0
            )
        }
    }

    private fun todayWeekday(): Int = java.time.LocalDate.now().dayOfWeek.value
    private fun todayEpochDay(): Int = java.time.LocalDate.now().toEpochDay().toInt()
}