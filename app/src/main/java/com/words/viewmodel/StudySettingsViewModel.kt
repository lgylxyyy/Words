package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.repository.StudySettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 学习设置 ViewModel：管理学习设置与主题模式。
 */
class StudySettingsViewModel(
    private val repository: StudySettingsRepository
) : ViewModel() {

    val settings: StateFlow<StudySettingsEntity?> = repository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setGroupsPerSession(n: Int) = viewModelScope.launch { repository.setGroupsPerSession(n) }

    fun setStudyMode(mode: String) = viewModelScope.launch { repository.setStudyMode(mode) }

    fun setAutoPronounce(enabled: Boolean) = viewModelScope.launch { repository.setAutoPronounce(enabled) }

    fun setAccent(accent: String) = viewModelScope.launch { repository.setAccent(accent) }

    fun setThemeMode(mode: String) = viewModelScope.launch { repository.setThemeMode(mode) }

    fun setStudyUnit(unit: String) = viewModelScope.launch { repository.setStudyUnit(unit) }

    fun setReviewCount(n: Int) = viewModelScope.launch { repository.setReviewCount(n) }

    fun setHighlightMainWord(enabled: Boolean) = viewModelScope.launch { repository.setHighlightMainWord(enabled) }

    fun setShuffleReading(enabled: Boolean) = viewModelScope.launch { repository.setShuffleReading(enabled) }

    fun setPreferSynonym(enabled: Boolean) = viewModelScope.launch { repository.setPreferSynonym(enabled) }

    // ===== 每日学习计划（v1.9.5）=====

    fun setWeeklyPlanEnabled(enabled: Boolean) = viewModelScope.launch { repository.setWeeklyPlanEnabled(enabled) }

    fun setStudyWeekday(start: Int, end: Int) = viewModelScope.launch { repository.setStudyWeekday(start, end) }

    // ===== 通知管理（v1.9.6 学习提醒）=====

    fun setNotificationEnabled(enabled: Boolean) = viewModelScope.launch { repository.setNotificationEnabled(enabled) }

    fun setNotificationTime(hour: Int, minute: Int) = viewModelScope.launch { repository.setNotificationTime(hour, minute) }
}
