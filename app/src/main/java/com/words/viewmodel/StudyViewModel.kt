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

data class StudyUiState(
    val groups: List<StudyGroup> = emptyList(),
    val currentGroupIndex: Int = 0,
    val isLoading: Boolean = true,
    val noBook: Boolean = false,
    val isFinished: Boolean = false,
    val bookName: String = "",
    val favoriteWordIds: Set<Long> = emptySet(),
    val startGroup: Int = 0,
    val totalGroupsInBook: Int = 0,
    val studyUnit: String = "group",  // "group" 按组 / "word" 按词
    // 当前模式
    val currentPhase: StudyPhase = StudyPhase.READING,
    // 认识/不认识预判阶段（选义模式第一遍）
    val knowWords: List<WordEntryEntity> = emptyList(),  // 待判断单词
    val knowIndex: Int = 0,
    // 选义模式
    val choiceOptions: List<String> = emptyList(),
    val choiceCorrectIndex: Int = 0,
    val choiceResult: ChoiceResult = ChoiceResult.NONE,
    val choiceSelectedIndex: Int = -1,
    // 拼写模式
    val spellingResult: SpellingResult = SpellingResult.NONE,
    val spellingConsecutiveWrong: Int = 0,
    // 词级进度
    val wordProgress: Map<Long, Int> = emptyMap(),         // wordId → 连续正确次数（0~3）
    val choiceWords: List<WordEntryEntity> = emptyList(),  // 选义待学习单词
    val spellingWords: List<WordEntryEntity> = emptyList(), // 拼写待学习单词
    val currentWordIndex: Int = 0,
    val passedCount: Int = 0,
    val totalCount: Int = 0,
    // 权重记录（复习模式用）
    val wordRounds: Map<Long, Int> = emptyMap(),            // wordId → 经历轮次数
    val wordWrongCount: Map<Long, Int> = emptyMap()         // wordId → 累计错误次数
)

enum class StudyPhase { READING, KNOW, CHOICE, SPELLING }
enum class ChoiceResult { NONE, CORRECT, WRONG }
enum class SpellingResult { NONE, CORRECT, WRONG }

class StudyViewModel(
    private val repository: StudyRepository,
    private val savedWordRepository: SavedWordRepository,
    private val getSettings: suspend () -> StudySettingsEntity
) : ViewModel() {

    private val _state = MutableStateFlow(StudyUiState())
    val state: StateFlow<StudyUiState> = _state

    init { loadSession() }

    fun loadSession() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isFinished = false)
            val settings = getSettings()
            val book = repository.getActiveBook()
            if (book == null) { _state.value = _state.value.copy(isLoading = false, noBook = true); return@launch }
            val progress = repository.getProgress(book.id)
            val startIndex = progress?.currentGroupIndex ?: 0
            loadGroups(book.id, startIndex, settings.groupsPerSession, book.name, book.totalGroups, settings.studyUnit)
        }
    }

    private suspend fun loadGroups(bookId: Long, startIndex: Int, groupCount: Int, bookName: String, totalGroupsInBook: Int, studyUnit: String) {
        val groups = repository.buildSession(bookId, startIndex, groupCount)
        val favorites = savedWordRepository.observeAll().first().mapNotNull { it.wordId }.toSet()
        val allWords = groups.flatMap { it.entries }.toMutableList().shuffled()
        _state.value = _state.value.copy(
            groups = groups, currentGroupIndex = 0, currentWordIndex = 0,
            isLoading = false, noBook = false, bookName = bookName,
            favoriteWordIds = favorites, startGroup = startIndex, totalGroupsInBook = totalGroupsInBook,
            studyUnit = studyUnit,
            choiceResult = ChoiceResult.NONE, spellingResult = SpellingResult.NONE,
            wordProgress = emptyMap(), choiceWords = allWords, spellingWords = emptyList(),
            passedCount = 0, totalCount = allWords.size,
            wordRounds = emptyMap(), wordWrongCount = emptyMap(),
            currentPhase = StudyPhase.READING, spellingConsecutiveWrong = 0,
            knowWords = emptyList(), knowIndex = 0
        )
    }

    fun reloadRange(start: Int, end: Int) {
        viewModelScope.launch {
            val book = repository.getActiveBook() ?: return@launch
            val safeStart = (start - 1).coerceIn(0, book.totalGroups - 1)
            val count = end.coerceIn(start, book.totalGroups) - safeStart
            if (count <= 0) return@launch
            _state.value = _state.value.copy(isLoading = true)
            loadGroups(book.id, safeStart, count, book.name, book.totalGroups, _state.value.studyUnit)
        }
    }

    // ===== 阅读模式 =====
    val isFirstGroup: Boolean get() = _state.value.currentGroupIndex == 0
    val isLastGroup: Boolean get() = _state.value.currentGroupIndex >= _state.value.groups.size - 1
    fun prevGroup() {
        val s = _state.value
        if (s.currentGroupIndex > 0) _state.value = s.copy(currentGroupIndex = s.currentGroupIndex - 1)
        saveProgress()
    }
    fun nextGroup() {
        val s = _state.value
        _state.value = s.copy(currentGroupIndex = if (isLastGroup) 0 else s.currentGroupIndex + 1)
        saveProgress()
    }

    // ===== 认识/不认识预判 =====
    val currentKnowWord: WordEntryEntity?
        get() = _state.value.knowWords.getOrNull(_state.value.knowIndex)

    /** 进入选义模式：先做认识/不认识预判 */
    fun enterChoiceMode() {
        val s = _state.value
        val words = s.groups.flatMap { it.entries }.toMutableList().shuffled()
        _state.value = s.copy(
            currentPhase = StudyPhase.KNOW,
            knowWords = words, knowIndex = 0,
            choiceWords = words, currentWordIndex = 0,
            wordProgress = emptyMap(), passedCount = 0, totalCount = words.size,
            choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1,
            spellingWords = emptyList(), spellingConsecutiveWrong = 0
        )
    }

    /** 认识：+1点，跳下一个 */
    fun judgeKnown() {
        val s = _state.value
        val word = currentKnowWord ?: return
        val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
        advanceKnow(newProgress)
    }

    /** 不认识：不记录，跳下一个 */
    fun judgeUnknown() {
        advanceKnow(_state.value.wordProgress)
    }

    private fun advanceKnow(newProgress: Map<Long, Int>) {
        val s = _state.value
        val nextIndex = s.knowIndex + 1
        if (nextIndex >= s.knowWords.size) {
            // 所有词判断完毕，进入4选1
            _state.value = s.copy(
                wordProgress = newProgress,
                currentPhase = StudyPhase.CHOICE,
                knowWords = emptyList(), knowIndex = 0,
                currentWordIndex = 0
            )
            initChoiceOptions()
        } else {
            _state.value = s.copy(wordProgress = newProgress, knowIndex = nextIndex)
        }
    }

    // ===== 选义模式（4选1） =====
    val currentWord: WordEntryEntity?
        get() {
            val s = _state.value
            return when (s.currentPhase) {
                StudyPhase.CHOICE -> s.choiceWords.getOrNull(s.currentWordIndex)
                StudyPhase.SPELLING -> s.spellingWords.getOrNull(s.currentWordIndex)
                else -> null
            }
        }
    val isAllPassed: Boolean get() = _state.value.choiceWords.isEmpty() && _state.value.spellingWords.isEmpty()
    fun wordDots(wordId: Long): Int = _state.value.wordProgress[wordId] ?: 0

    fun initChoiceOptions() {
        val word = currentWord ?: return
        val s = _state.value
        val allSessionWords = s.groups.flatMap { it.entries }
        val wrongDefs = allSessionWords.filter { it.id != word.id && it.definition.isNotBlank() }.map { it.definition }.distinct().shuffled().take(3)
        val options = mutableListOf(word.definition); options.addAll(wrongDefs); while (options.size < 4) options.add("—")
        val shuffled = options.shuffled()
        _state.value = s.copy(choiceOptions = shuffled, choiceCorrectIndex = shuffled.indexOf(word.definition), choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1)
    }

    fun chooseAnswer(index: Int) {
        val s = _state.value; if (s.choiceResult != ChoiceResult.NONE) return
        _state.value = s.copy(choiceResult = if (index == s.choiceCorrectIndex) ChoiceResult.CORRECT else ChoiceResult.WRONG, choiceSelectedIndex = index)
    }

    fun choiceNext() {
        val s = _state.value; if (s.choiceResult == ChoiceResult.NONE) return
        val word = currentWord ?: return
        val correct = s.choiceResult == ChoiceResult.CORRECT
        val currentDots = s.wordProgress[word.id] ?: 0
        val newDots = if (correct) (currentDots + 1).coerceAtMost(3) else 0
        val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = newDots }
        val newRounds = s.wordRounds.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
        val newWrong = s.wordWrongCount.toMutableMap().also { if (!correct) it[word.id] = (it[word.id] ?: 0) + 1 }

        val newChoiceWords = s.choiceWords.toMutableList()
        var newPassed = s.passedCount
        val newSpellingWords = s.spellingWords.toMutableList()

        if (newDots >= 3) {
            newChoiceWords.removeAt(s.currentWordIndex)
            newSpellingWords.add(word)
            newPassed++
        } else {
            if (newChoiceWords.size > 1) {
                newChoiceWords.removeAt(s.currentWordIndex)
                newChoiceWords.add(word)
            }
        }

        if (newChoiceWords.isEmpty()) {
            _state.value = s.copy(wordProgress = newProgress, choiceWords = newChoiceWords, spellingWords = newSpellingWords.shuffled(),
                passedCount = newPassed, wordRounds = newRounds, wordWrongCount = newWrong,
                currentPhase = StudyPhase.SPELLING, currentWordIndex = 0,
                choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1)
            saveProgress()
        } else {
            val nextIdx = if (s.currentWordIndex >= newChoiceWords.size) 0 else s.currentWordIndex
            _state.value = s.copy(wordProgress = newProgress, choiceWords = newChoiceWords, spellingWords = newSpellingWords,
                currentWordIndex = nextIdx, passedCount = newPassed, wordRounds = newRounds, wordWrongCount = newWrong,
                choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1)
            initChoiceOptions()
        }
    }

    // ===== 拼写模式 =====
    /**
     * 提交拼写（回车 / 下一词按钮共用）。
     * - 正确：+1 点，从拼写列表移除，跳到下一个词
     * - 错误：连续错误 +1，变红（输入框由 UI 处理清空），不清除单词
     */
    fun spellingSubmit(input: String) {
        val s = _state.value; val word = currentWord ?: return
        val text = input.trim()
        if (text.isBlank()) return
        val correct = text.equals(word.word, ignoreCase = true)
        if (correct) {
            val currentDots = s.wordProgress[word.id] ?: 0
            val newDots = (currentDots + 1).coerceAtMost(3)
            val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = newDots }
            val newSpelling = s.spellingWords.toMutableList().also { it.removeAt(s.currentWordIndex) }
            val newPassed = s.passedCount + 1
            if (newSpelling.isEmpty()) {
                if (s.choiceWords.isNotEmpty()) {
                    _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, passedCount = newPassed,
                        currentPhase = StudyPhase.CHOICE, currentWordIndex = 0, spellingResult = SpellingResult.NONE, spellingConsecutiveWrong = 0,
                        choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1)
                    initChoiceOptions()
                } else {
                    _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, passedCount = newPassed, isFinished = true)
                    saveProgress()
                }
            } else {
                val nextIdx = s.currentWordIndex.coerceAtMost(newSpelling.size - 1)
                _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, currentWordIndex = nextIdx,
                    passedCount = newPassed, spellingResult = SpellingResult.NONE, spellingConsecutiveWrong = 0)
            }
        } else {
            _state.value = s.copy(spellingResult = SpellingResult.WRONG, spellingConsecutiveWrong = s.spellingConsecutiveWrong + 1)
        }
    }

    // ===== 收藏 =====
    fun toggleFavoriteFromTitleBar() {
        val word = currentWord ?: return
        viewModelScope.launch {
            val s = _state.value
            if (word.id in s.favoriteWordIds) { savedWordRepository.remove(word.id); _state.value = s.copy(favoriteWordIds = s.favoriteWordIds - word.id) }
            else { savedWordRepository.add(word.word, word.phonetic, word.definition, word.id, bookId = null); _state.value = s.copy(favoriteWordIds = s.favoriteWordIds + word.id) }
        }
    }

    fun toggleFavorite(wordId: Long, word: String, phonetic: String, definition: String) {
        viewModelScope.launch {
            val s = _state.value
            if (wordId in s.favoriteWordIds) { savedWordRepository.remove(wordId); _state.value = s.copy(favoriteWordIds = s.favoriteWordIds - wordId) }
            else { savedWordRepository.add(word, phonetic, definition, wordId, bookId = null); _state.value = s.copy(favoriteWordIds = s.favoriteWordIds + wordId) }
        }
    }

    /** 保存当前进度到DB（退出学习时调用，不累加学习记录） */
    fun saveProgress() {
        viewModelScope.launch {
            val s = _state.value; val book = repository.getActiveBook() ?: return@launch
            val settings = getSettings()
            repository.saveProgress(bookId = book.id, currentGroupIndex = s.startGroup + s.currentGroupIndex,
                mode = settings.studyMode, totalGroups = book.totalGroups)
        }
    }

    fun finish() {
        viewModelScope.launch {
            val s = _state.value; val book = repository.getActiveBook()
            if (book != null) {
                val settings = getSettings()
                repository.finishSession(bookId = book.id, groupsStudied = s.groups.size, wordsStudied = s.groups.sumOf { it.entries.size },
                    mode = settings.studyMode, lastGroupIndex = s.startGroup + s.groups.size - 1, totalGroups = book.totalGroups)
            }
            _state.value = _state.value.copy(isFinished = true)
        }
    }
}
