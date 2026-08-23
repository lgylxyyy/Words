package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.repository.StudyCard
import com.words.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 学习会话状态。
 *
 * @param cards 本次会话的单词卡片（主词+派生词）
 * @param currentIndex 当前卡片索引
 * @param knownCount 认识计数
 * @param unknownCount 不认识计数
 * @param isLoading 加载中
 * @param noBook 没有词书（引导去设置导入）
 * @param isFinished 会话完成
 * @param groupsStudied 本次学习的组数（用于记录）
 */
data class StudyUiState(
    val cards: List<StudyCard> = emptyList(),
    val currentIndex: Int = 0,
    val knownCount: Int = 0,
    val unknownCount: Int = 0,
    val isLoading: Boolean = true,
    val noBook: Boolean = false,
    val isFinished: Boolean = false,
    val groupsStudied: Int = 0,
    val bookName: String = ""
)

class StudyViewModel(
    private val repository: StudyRepository,
    private val getSettings: suspend () -> StudySettingsEntity
) : ViewModel() {

    private val _state = MutableStateFlow(StudyUiState())
    val state: StateFlow<StudyUiState> = _state

    init {
        loadSession()
    }

    fun loadSession() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isFinished = false)
            val settings = getSettings()
            val book = repository.getActiveBook()
            if (book == null) {
                _state.value = _state.value.copy(isLoading = false, noBook = true)
                return@launch
            }
            val progress = repository.getProgress(book.id)
            val startIndex = progress?.currentGroupIndex ?: 0
            val groupCount = settings.groupsPerSession
            val cards = repository.buildSession(book.id, startIndex, groupCount)
            // 统计实际加载的组数（按主词数量）
            val groupsStudied = cards.count { it.isMainWord }
            _state.value = _state.value.copy(
                cards = cards,
                currentIndex = 0,
                isLoading = false,
                noBook = false,
                groupsStudied = groupsStudied,
                bookName = book.name
            )
        }
    }

    val currentCard: StudyCard? get() = _state.value.cards.getOrNull(_state.value.currentIndex)

    fun answerKnown() = advance(known = true)

    fun answerUnknown() = advance(known = false)

    private fun advance(known: Boolean) {
        val s = _state.value
        if (s.currentIndex >= s.cards.size - 1) {
            // 最后一题：完成会话
            _state.value = s.copy(
                currentIndex = s.currentIndex + 1,
                knownCount = s.knownCount + if (known) 1 else 0,
                unknownCount = s.unknownCount + if (known) 0 else 1
            )
            finish()
        } else {
            _state.value = s.copy(
                currentIndex = s.currentIndex + 1,
                knownCount = s.knownCount + if (known) 1 else 0,
                unknownCount = s.unknownCount + if (known) 0 else 1
            )
        }
    }

    /**
     * 完成会话：保存进度 + 学习记录。
     */
    private fun finish() {
        viewModelScope.launch {
            val s = _state.value
            val book = repository.getActiveBook()
            if (book != null) {
                val settings = getSettings()
                val progress = repository.getProgress(book.id)
                val startIndex = progress?.currentGroupIndex ?: 0
                val totalGroups = book.totalGroups
                repository.finishSession(
                    bookId = book.id,
                    groupsStudied = s.groupsStudied,
                    wordsStudied = s.cards.size,
                    mode = settings.studyMode,
                    lastGroupIndex = startIndex + s.groupsStudied - 1,
                    totalGroups = totalGroups
                )
            }
            _state.value = _state.value.copy(isFinished = true)
        }
    }
}
