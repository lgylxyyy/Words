package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.repository.SavedWordRepository
import com.words.data.repository.StudyGroup
import com.words.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 学习会话状态（组级导航）。
 *
 * @param groups 本次会话的单词组列表
 * @param currentGroupIndex 当前组索引
 * @param isLoading 加载中
 * @param noBook 没有词书（引导去设置导入）
 * @param isFinished 会话完成
 * @param bookName 当前词书名
 * @param favoriteWordIds 已收藏的单词 ID 集合
 */
data class StudyUiState(
    val groups: List<StudyGroup> = emptyList(),
    val currentGroupIndex: Int = 0,
    val isLoading: Boolean = true,
    val noBook: Boolean = false,
    val isFinished: Boolean = false,
    val bookName: String = "",
    val favoriteWordIds: Set<Long> = emptySet()
)

class StudyViewModel(
    private val repository: StudyRepository,
    private val savedWordRepository: SavedWordRepository,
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
            val groups = repository.buildSession(book.id, startIndex, groupCount)
            // 加载已收藏的单词 ID
            val favorites = savedWordRepository.observeAll().first().mapNotNull { it.wordId }.toSet()
            _state.value = _state.value.copy(
                groups = groups,
                currentGroupIndex = 0,
                isLoading = false,
                noBook = false,
                bookName = book.name,
                favoriteWordIds = favorites
            )
        }
    }

    /** 是否为第一组 */
    val isFirstGroup: Boolean get() = _state.value.currentGroupIndex == 0

    /** 是否为最后一组 */
    val isLastGroup: Boolean get() {
        val s = _state.value
        return s.currentGroupIndex >= s.groups.size - 1
    }

    /** 上一组 */
    fun prevGroup() {
        val s = _state.value
        if (s.currentGroupIndex > 0) {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex - 1)
        }
    }

    /** 下一组 / 最后一组时重新开始 */
    fun nextGroup() {
        val s = _state.value
        if (isLastGroup) {
            // 重新开始：回到第一组
            _state.value = s.copy(currentGroupIndex = 0)
        } else {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex + 1)
        }
    }

    /** 切换收藏状态 */
    fun toggleFavorite(wordId: Long, word: String, phonetic: String, definition: String) {
        viewModelScope.launch {
            val s = _state.value
            if (wordId in s.favoriteWordIds) {
                savedWordRepository.remove(wordId)
                _state.value = s.copy(favoriteWordIds = s.favoriteWordIds - wordId)
            } else {
                savedWordRepository.add(word, phonetic, definition, wordId, bookId = null)
                _state.value = s.copy(favoriteWordIds = s.favoriteWordIds + wordId)
            }
        }
    }

    /** 结束学习：保存进度 */
    fun finish() {
        viewModelScope.launch {
            val s = _state.value
            val book = repository.getActiveBook()
            if (book != null) {
                val settings = getSettings()
                val progress = repository.getProgress(book.id)
                val startIndex = progress?.currentGroupIndex ?: 0
                val totalGroups = book.totalGroups
                val totalWords = s.groups.sumOf { it.entries.size }
                repository.finishSession(
                    bookId = book.id,
                    groupsStudied = s.groups.size,
                    wordsStudied = totalWords,
                    mode = settings.studyMode,
                    lastGroupIndex = startIndex + s.groups.size - 1,
                    totalGroups = totalGroups
                )
            }
            _state.value = _state.value.copy(isFinished = true)
        }
    }
}
