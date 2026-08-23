package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.local.entity.WordEntryEntity
import com.words.data.repository.SavedWordRepository
import com.words.data.repository.StudyGroup
import com.words.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * 学习会话状态。
 *
 * 阅读模式：按组浏览（currentGroupIndex 控制）
 * 选义/拼写模式：逐词测试（currentGroupIndex + currentWordIndex 控制）
 */
data class StudyUiState(
    val groups: List<StudyGroup> = emptyList(),
    val currentGroupIndex: Int = 0,
    val currentWordIndex: Int = 0,       // 组内单词索引（选义/拼写用）
    val isLoading: Boolean = true,
    val noBook: Boolean = false,
    val isFinished: Boolean = false,
    val bookName: String = "",
    val favoriteWordIds: Set<Long> = emptySet(),
    val startGroup: Int = 0,
    val totalGroupsInBook: Int = 0,
    // 选义模式
    val choiceOptions: List<String> = emptyList(),  // 4个选项（含正确答案）
    val choiceCorrectIndex: Int = 0,                 // 正确答案索引
    val choiceResult: ChoiceResult = ChoiceResult.NONE,
    // 拼写模式
    val spellingInput: String = "",
    val spellingResult: SpellingResult = SpellingResult.NONE
)

enum class ChoiceResult { NONE, CORRECT, WRONG }
enum class SpellingResult { NONE, CORRECT, WRONG }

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

    private suspend fun loadGroups(
        bookId: Long, startIndex: Int, groupCount: Int,
        bookName: String, totalGroupsInBook: Int
    ) {
        val groups = repository.buildSession(bookId, startIndex, groupCount)
        val favorites = savedWordRepository.observeAll().first().mapNotNull { it.wordId }.toSet()
        _state.value = _state.value.copy(
            groups = groups, currentGroupIndex = 0, currentWordIndex = 0,
            isLoading = false, noBook = false, bookName = bookName,
            favoriteWordIds = favorites, startGroup = startIndex,
            totalGroupsInBook = totalGroupsInBook,
            choiceResult = ChoiceResult.NONE, spellingResult = SpellingResult.NONE
        )
    }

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

    // ===== 阅读模式：组级导航 =====

    val isFirstGroup: Boolean get() = _state.value.currentGroupIndex == 0

    val isLastGroup: Boolean get() {
        val s = _state.value
        return s.currentGroupIndex >= s.groups.size - 1
    }

    fun prevGroup() {
        val s = _state.value
        if (s.currentGroupIndex > 0) {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex - 1, currentWordIndex = 0)
        }
    }

    fun nextGroup() {
        val s = _state.value
        if (isLastGroup) {
            _state.value = s.copy(currentGroupIndex = 0, currentWordIndex = 0)
        } else {
            _state.value = s.copy(currentGroupIndex = s.currentGroupIndex + 1, currentWordIndex = 0)
        }
    }

    // ===== 选义/拼写模式：词级导航 =====

    /** 当前组的单词列表 */
    private val currentGroupEntries: List<WordEntryEntity>
        get() {
            val s = _state.value
            return s.groups.getOrNull(s.currentGroupIndex)?.entries ?: emptyList()
        }

    /** 当前单词 */
    val currentWord: WordEntryEntity?
        get() = currentGroupEntries.getOrNull(_state.value.currentWordIndex)

    /** 是否为组内第一个词 */
    val isFirstWord: Boolean get() = _state.value.currentWordIndex == 0

    /** 是否为组内最后一个词 */
    val isLastWord: Boolean get() {
        val s = _state.value
        return s.currentWordIndex >= currentGroupEntries.size - 1
    }

    /** 是否所有组都已完成（选义/拼写模式） */
    val isAllDone: Boolean get() {
        val s = _state.value
        return isLastGroup && isLastWord
    }

    /** 进入选义模式：生成4个选项 */
    fun initChoiceOptions() {
        val word = currentWord ?: return
        val allDefs = currentGroupEntries.map { it.definition }.filter { it.isNotBlank() }.distinct()
        val options = mutableListOf(word.definition)
        val wrongDefs = allDefs.filter { it != word.definition }
        val shuffled = wrongDefs.shuffled()
        options.addAll(shuffled.take(3))
        while (options.size < 4) {
            options.add("—")
        }
        _state.value = _state.value.copy(
            choiceOptions = options.shuffled(),
            choiceCorrectIndex = options.shuffled().indexOfFirst { it == word.definition }.let { idx ->
                // 重新计算：打乱后找到正确答案的位置
                val shuffledOpts = options.shuffled()
                _state.value = _state.value.copy(choiceOptions = shuffledOpts)
                shuffledOpts.indexOf(word.definition)
            },
            choiceResult = ChoiceResult.NONE
        )
        // 重新生成确保正确
        val opts = options.toMutableList()
        opts.shuffle()
        _state.value = _state.value.copy(
            choiceOptions = opts,
            choiceCorrectIndex = opts.indexOf(word.definition),
            choiceResult = ChoiceResult.NONE
        )
    }

    /** 选择答案 */
    fun chooseAnswer(index: Int) {
        val s = _state.value
        if (s.choiceResult != ChoiceResult.NONE) return // 已经答过了
        val correct = index == s.choiceCorrectIndex
        _state.value = s.copy(
            choiceResult = if (correct) ChoiceResult.CORRECT else ChoiceResult.WRONG
        )
    }

    /** 选义模式下一个词 */
    fun choiceNext() {
        val s = _state.value
        if (s.choiceResult == ChoiceResult.NONE) return
        advanceWord()
    }

    /** 拼写模式：更新输入 */
    fun updateSpellingInput(input: String) {
        _state.value = _state.value.copy(spellingInput = input)
    }

    /** 拼写模式：提交答案 */
    fun submitSpelling() {
        val s = _state.value
        val word = currentWord ?: return
        val correct = s.spellingInput.trim().equals(word.word, ignoreCase = true)
        _state.value = s.copy(
            spellingResult = if (correct) SpellingResult.CORRECT else SpellingResult.WRONG
        )
    }

    /** 拼写模式下一个词 */
    fun spellingNext() {
        val s = _state.value
        if (s.spellingResult == SpellingResult.NONE) return
        advanceWord()
    }

    /** 推进到下一个词（选义/拼写共用） */
    private fun advanceWord() {
        val s = _state.value
        if (isLastWord) {
            if (isLastGroup) {
                // 所有组和词都完成了
                _state.value = s.copy(isFinished = true)
            } else {
                // 进入下一组第一个词
                _state.value = s.copy(
                    currentGroupIndex = s.currentGroupIndex + 1,
                    currentWordIndex = 0,
                    choiceResult = ChoiceResult.NONE,
                    spellingResult = SpellingResult.NONE,
                    spellingInput = ""
                )
            }
        } else {
            // 组内下一个词
            _state.value = s.copy(
                currentWordIndex = s.currentWordIndex + 1,
                choiceResult = ChoiceResult.NONE,
                spellingResult = SpellingResult.NONE,
                spellingInput = ""
            )
        }
    }

    // ===== 通用 =====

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
