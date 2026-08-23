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
 */
data class StudyUiState(
    val groups: List<StudyGroup> = emptyList(),
    val currentGroupIndex: Int = 0,
    val isLoading: Boolean = true,
    val noBook: Boolean = false,
    val isFinished: Boolean = false,
    val bookName: String = "",
    val favoriteWordIds: Set<Long> = emptySet(),
    val startGroup: Int = 0,       // 当前会话起始组（从0开始）
    val totalGroupsInBook: Int = 0 // 词书总组数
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
            loadGroups(book.id, startIndex, groupCount, book.name, book.totalGroups)
        }
    }

    /** 加载指定范围的组 */
    private suspend fun loadGroups(
        bookId: Long,
        startIndex: Int,
        groupCount: Int,
        bookName: String,
        totalGroupsInBook: Int
    ) {
        val groups = repository.buildSession(bookId, startIndex, groupCount)
        val favorites = savedWordRepository.observeAll().first().mapNotNull { it.wordId }.toSet()
        _state.value = _state.value.copy(
            groups = groups,
            currentGroupIndex = 0,
            isLoading = false,
            noBook = false,
            bookName = bookName,
            favoriteWordIds = favorites,
            startGroup = startIndex,
            totalGroupsInBook = totalGroupsInBook
        )
    }

    /**
     * 重新加载指定起止范围的组（对话框确认后调用）。
     * start/end 为1-based用户输入。
     */
    fun reloadRange(start: Int, end: Int) {
        viewModelScope.launch {
            val book = repository.getActiveBook() ?: return@launch
            val safeStart = (start - 1).coerceIn(0, book.totalGroups - 1)
            val safeEnd = end.coerceIn(start, book.totalGroups)
            val count = safeEnd - safeStart
            if (count <= 0) return@launch
            _state.value = _state.value.copy(isLoading = true)
            loadGroups(book.id, safeStart, count, book.name, book.totalGroups)
        }
    }

    val isFirstGroup: Boolean get() = _state.value.currentGroupIndex == 0

    val isLastGroup: Boolean get() {
        val s = _state.value
        return s.currentGroupIndex >= s.groups.size - 1
    }

    fun prevGroup() {
        val s = _state.value
        if (s.currentGroupIndex > 0) {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex - 1)
        }
    }

    fun nextGroup() {
        val s = _state.value
        if (isLastGroup) {
            _state.value = s.copy(currentGroupIndex = 0)
        } else {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex + 1)
        }
    }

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

    fun finish() {
        viewModelScope.launch {
            val s = _state.value
            val book = repository.getActiveBook()
            if (book != null) {
                val settings = getSettings()
                val totalGroups = book.totalGroups
                val totalWords = s.groups.sumOf { it.entries.size }
                repository.finishSession(
                    bookId = book.id,
                    groupsStudied = s.groups.size,
                    wordsStudied = totalWords,
                    mode = settings.studyMode,
                    lastGroupIndex = s.startGroup + s.groups.size - 1,
                    totalGroups = totalGroups
                )
            }
            _state.value = _state.value.copy(isFinished = true)
        }
    }
}
