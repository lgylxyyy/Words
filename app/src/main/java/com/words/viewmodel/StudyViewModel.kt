package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.StudySettingsEntity
import com.words.data.local.entity.WordEntryEntity
import com.words.data.repository.SavedWordRepository
import com.words.data.repository.StudyGroup
import com.words.data.repository.StudyRepository
import com.words.data.repository.StudySettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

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
    val highlightMainWord: Boolean = true,  // 按组阅读主词突出
    val shuffleReading: Boolean = false,    // 按词阅读打乱顺序
    val preferSynonym: Boolean = false,     // 选义干扰项优先同组派生词
    // 当前模式
    val selectedMode: Int = 0,        // 0=阅读 1=选义 2=拼写
    val currentPhase: StudyPhase = StudyPhase.READING,
    // 认识/不认识预判阶段（选义模式第一遍）
    val knowWords: List<WordEntryEntity> = emptyList(),
    val knowIndex: Int = 0,
    // 选义模式
    val choiceOptions: List<String> = emptyList(),
    val choiceCorrectIndex: Int = 0,
    val choiceResult: ChoiceResult = ChoiceResult.NONE,
    val choiceSelectedIndex: Int = -1,
    // 拼写模式
    val spellingResult: SpellingResult = SpellingResult.NONE,
    val spellingConsecutiveWrong: Int = 0,
    // 每词拼写累计错误次数（≥3 次拼对也不通过，送回选义）
    val spellingWrongCount: Map<Long, Int> = emptyMap(),
    // 词级进度
    val wordProgress: Map<Long, Int> = emptyMap(),
    val choiceWords: List<WordEntryEntity> = emptyList(),
    val spellingWords: List<WordEntryEntity> = emptyList(),
    val currentWordIndex: Int = 0,
    val passedCount: Int = 0,
    val totalCount: Int = 0,
    // 权重记录
    val wordRounds: Map<Long, Int> = emptyMap(),
    val wordWrongCount: Map<Long, Int> = emptyMap(),
    // 整本词书所有非空释义（选义选项补充源）
    val bookDefinitions: List<String> = emptyList(),
    // v1.9.5 每日学习计划：休息日/待背完提醒文案（空=无提醒）
    val planReminder: String? = null,
    val isRestDay: Boolean = false,   // 今日是否为休息日
    val dailyPlanStart: Int = 0,      // 本次（今日）计划起始组索引
    val dailyPlanCount: Int = 0       // 本次（今日）计划组数
)

enum class StudyPhase { READING, KNOW, CHOICE, SPELLING }
enum class ChoiceResult { NONE, CORRECT, WRONG }
enum class SpellingResult { NONE, CORRECT, WRONG }

class StudyViewModel(
    private val repository: StudyRepository,
    private val savedWordRepository: SavedWordRepository,
    private val settingsRepository: StudySettingsRepository,
    private val getSettings: suspend () -> StudySettingsEntity
) : ViewModel() {

    private val _state = MutableStateFlow(StudyUiState())
    val state: StateFlow<StudyUiState> = _state

    // 跟踪上次加载时的设置值，用于检测变化
    private var lastGroupsPerSession = 0
    private var lastStudyUnit = ""
    private var lastReviewCount = 0
    private var lastHighlightMainWord = true
    private var lastShuffleReading = false
    // A6 修复：标记设置观察器是否已建立首次基准（冷启动时不介入避免清会话）
    private var baselineSet = false

    init {
        // A7 修复：不再在 init 里调 loadSession()（由 StudyScreen 的 LaunchedEffect(Unit) 调用，避免首进跑两遍）
        // 实时观察生词本：收藏状态始终与生词本一致（跨页面/跨词书）
        viewModelScope.launch {
            savedWordRepository.observeSavedWordIds().collectLatest { ids ->
                _state.value = _state.value.copy(favoriteWordIds = ids)
            }
        }
        // 持续观察设置变化，自动重新加载
        viewModelScope.launch {
            settingsRepository.observe().collect { settings ->
                if (settings == null) return@collect
                // 阅读设置变化 → 直接更新状态
                val s = _state.value
                Log.d("StudyVM", "settings collect: highlight=${settings.highlightMainWord} shuffle=${settings.shuffleReading} preferSynonym=${settings.preferSynonym}")
                if (settings.highlightMainWord != s.highlightMainWord ||
                    settings.shuffleReading != s.shuffleReading ||
                    settings.preferSynonym != s.preferSynonym) {
                    _state.value = s.copy(
                        highlightMainWord = settings.highlightMainWord,
                        shuffleReading = settings.shuffleReading,
                        preferSynonym = settings.preferSynonym
                    )
                    lastHighlightMainWord = settings.highlightMainWord
                    lastShuffleReading = settings.shuffleReading
                }
                // 学习数量/单位变化 → 重新加载会话
                // A6 修复：首次发射（cold-start，baselineSet=false）只建立基准、不介入，
                //         避免与 loadSession 竞争清掉已保存会话；loadSession 完成后才设为已建基准
                val isBaselineFirst = !baselineSet
                if (isBaselineFirst) {
                    // 尚未由 loadSession 完成过：仅记录为基准，不触发 reload
                    lastGroupsPerSession = settings.groupsPerSession
                    lastStudyUnit = settings.studyUnit
                    lastReviewCount = settings.reviewCount
                } else if (settings.groupsPerSession != lastGroupsPerSession ||
                    settings.studyUnit != lastStudyUnit ||
                    settings.reviewCount != lastReviewCount) {
                    settingsRepository.setSessionState(null)
                    lastGroupsPerSession = settings.groupsPerSession
                    lastStudyUnit = settings.studyUnit
                    lastReviewCount = settings.reviewCount
                    val book = repository.getActiveBook() ?: return@collect
                    _state.value = _state.value.copy(isLoading = true)
                    loadGroups(book.id, settings)
                }
            }
        }
    }

    fun loadSession() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isFinished = false)
            val settings = getSettings()
            val book = repository.getActiveBook()
            if (book == null) { _state.value = _state.value.copy(isLoading = false, noBook = true); baselineSet = true; return@launch }
            // A6 修复：loadSession 执行完即建立设置基准，观察器后续变化才触发 reload
            baselineSet = true

            // 尝试恢复保存的会话
            val sessionJson = settingsRepository.getSessionState()
            if (sessionJson != null) {
                val restored = restoreSessionState(sessionJson, book.name, book.totalGroups)
                if (restored != null) {
                    lastGroupsPerSession = settings.groupsPerSession
                    lastStudyUnit = settings.studyUnit
                    lastReviewCount = settings.reviewCount
                    _state.value = restored.copy(isLoading = false)
                    // 恢复后修正阶段一致性：
                    // 1. 拼写已空但有选义词 → 回到选义（修正"去选义"错误状态）
                    // 2. 选义阶段 → 重新生成4个选项
                    if (restored.currentPhase == StudyPhase.SPELLING &&
                        restored.spellingWords.isEmpty() && restored.choiceWords.isNotEmpty()) {
                        _state.value = _state.value.copy(currentPhase = StudyPhase.CHOICE, currentWordIndex = 0)
                        initChoiceOptions()
                    } else if (restored.currentPhase == StudyPhase.CHOICE && restored.choiceWords.isNotEmpty()) {
                        initChoiceOptions()
                    }
                    return@launch
                }
            }

            // 无保存会话，正常加载
            lastGroupsPerSession = settings.groupsPerSession
            lastStudyUnit = settings.studyUnit
            lastReviewCount = settings.reviewCount
            loadGroups(book.id, settings)
        }
    }

    /**
     * v1.9.5 每日学习计划：计算今日应学习的组范围并推进每日进度。
     * @return 起始组索引（0 基）
     */
    private suspend fun resolveDailyPlan(settings: StudySettingsEntity): Int {
        // 未启用每日计划：从 0 开始（保持原行为）
        if (!settings.weeklyPlanEnabled) {
            _state.value = _state.value.copy(planReminder = null, isRestDay = false, dailyPlanCount = settings.groupsPerSession)
            return 0
        }
        val book = repository.getActiveBook() ?: return 0
        val today = java.time.LocalDate.now()
        val weekday = today.dayOfWeek.value        // 1=周一 … 7=周日
        val epochDay = today.toEpochDay().toInt()  // 距 Unix 纪元的天数
        val isStudyDay = weekday in settings.studyWeekdayStart..settings.studyWeekdayEnd

        val dayChanged = settings.dailyPlanDay != epochDay
        var start = settings.dailyPlanStart
        var reminder: String? = null

        if (!isStudyDay) {
            // 休息日：不推进，沿用上次范围，仅提示今天休息
            _state.value = _state.value.copy(planReminder = "今天（星期${weekday}）是休息日，不安排新词。", isRestDay = true, dailyPlanStart = start, dailyPlanCount = settings.groupsPerSession)
            return start
        }

        // 今天是学习日，且跨天：自动推进到下一批
        if (dayChanged) {
            if (settings.dailyPlanDone) {
                // 前一批已背完 → 正常推进 groupsPerSession 组
                start += settings.groupsPerSession
                _state.value = _state.value.copy(planReminder = null, isRestDay = false, dailyPlanStart = start, dailyPlanCount = settings.groupsPerSession)
                settingsRepository.setDailyPlanStart(start, epochDay, done = false)
            } else {
                // 前一批还没背完 → 先提醒背完前面的，再继续今天的
                val prevStart = settings.dailyPlanStart
                val prevCount = settings.groupsPerSession
                reminder = "昨天的词组（第${prevStart + 1}~${prevStart + prevCount}组）还没背完，请先把它背完，再继续今天的任务。"
                _state.value = _state.value.copy(planReminder = reminder, isRestDay = false, dailyPlanStart = prevStart, dailyPlanCount = prevCount)
            }
        }
        return start
    }

    private suspend fun loadGroups(bookId: Long, settings: StudySettingsEntity) {
        val book = repository.getActiveBook() ?: return
        val isByWord = settings.studyUnit == "word"
        val targetCount = settings.groupsPerSession
        // v1.9.5 每日计划：起始组由 plan 决定
        val planStart = resolveDailyPlan(settings)
        Log.d("StudyVM", "loadGroups: studyUnit=${settings.studyUnit} highlight=${settings.highlightMainWord} shuffle=${settings.shuffleReading} groupsPerSession=$targetCount isByWord=$isByWord")

        // 按组模式：直接取 N 组；按词模式：取足够多的组，然后裁剪到 N 个词
        val rawGroups = repository.buildSession(bookId, planStart, if (isByWord) book.totalGroups - planStart else targetCount)
        val groups = if (isByWord) {
            val result = mutableListOf<StudyGroup>()
            var wordCount = 0
            for (g in rawGroups) {
                if (wordCount >= targetCount) break
                val remaining = targetCount - wordCount
                if (g.entries.size <= remaining) {
                    result.add(g)
                    wordCount += g.entries.size
                } else {
                    // 裁剪最后一个组，只取需要的词数
                    result.add(g.copy(entries = g.entries.take(remaining)))
                    wordCount = targetCount
                }
            }
            result
        } else rawGroups

        val allWords = groups.flatMap { it.entries }.toMutableList().shuffled()
        // 整本词书的释义，供选义选项补充
        val bookDefinitions = repository.getAllDefinitions(bookId)
        // 清空旧会话状态
        settingsRepository.setSessionState(null)
        // favoriteWordIds 由 init 观察器实时维护，这里不手动取
        _state.value = _state.value.copy(
            groups = groups, currentGroupIndex = 0, currentWordIndex = 0,
            isLoading = false, noBook = false, bookName = book.name,
            startGroup = planStart, totalGroupsInBook = book.totalGroups,
            studyUnit = settings.studyUnit, selectedMode = 0,
            highlightMainWord = settings.highlightMainWord,
            shuffleReading = settings.shuffleReading,
            preferSynonym = settings.preferSynonym,
            bookDefinitions = bookDefinitions,
            choiceResult = ChoiceResult.NONE, spellingResult = SpellingResult.NONE,
            wordProgress = emptyMap(), choiceWords = allWords, spellingWords = emptyList(),
            passedCount = 0, totalCount = allWords.size,
            wordRounds = emptyMap(), wordWrongCount = emptyMap(),
            currentPhase = StudyPhase.READING, spellingConsecutiveWrong = 0,
            spellingWrongCount = emptyMap(),
            knowWords = emptyList(), knowIndex = 0,
            choiceOptions = emptyList(), choiceCorrectIndex = 0, choiceSelectedIndex = -1
        )
    }

    // ===== 模式切换 =====
    fun switchMode(mode: Int) {
        _state.value = _state.value.copy(selectedMode = mode)
    }

    // ===== 阅读设置 =====
    fun toggleHighlightMainWord() {
        val s = _state.value
        val newValue = !s.highlightMainWord
        _state.value = s.copy(highlightMainWord = newValue)
        viewModelScope.launch { settingsRepository.setHighlightMainWord(newValue) }
    }

    fun toggleShuffleReading() {
        val s = _state.value
        val newValue = !s.shuffleReading
        _state.value = s.copy(shuffleReading = newValue)
        viewModelScope.launch { settingsRepository.setShuffleReading(newValue) }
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

    /** 进入选义模式。 */
    fun enterChoiceMode() {
        val s = _state.value
        // A3/A4 修复：已在 KNOW 阶段不重复进入（避免重置进度）
        if (s.currentPhase == StudyPhase.KNOW) return
        // 已在选义阶段（4选1或已显示\"去拼写\"）不重复进入
        if (s.currentPhase == StudyPhase.CHOICE) return
        // A5 修复：从拼写切回选义时，保留已有选义队列，只切回阶段
        if (s.currentPhase == StudyPhase.SPELLING) {
            _state.value = s.copy(currentPhase = StudyPhase.CHOICE, currentWordIndex = 0,
                choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1,
                selectedMode = 1)
            initChoiceOptions()
            return
        }
        // 从阅读进入：先做认识/不认识预判
        val words = s.groups.flatMap { it.entries }.toMutableList().shuffled()
        _state.value = s.copy(
            currentPhase = StudyPhase.KNOW,
            knowWords = words, knowIndex = 0,
            choiceWords = words, currentWordIndex = 0,
            wordProgress = emptyMap(), passedCount = 0, totalCount = words.size,
            choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1,
            spellingWords = emptyList(), spellingConsecutiveWrong = 0,
            spellingWrongCount = emptyMap(),
            selectedMode = 1
        )
    }

    /** 进入拼写模式：确保有拼写词，输入框始终显示 */
    fun enterSpellingMode() {
        val s = _state.value
        // 已有拼写词且正在拼写阶段，不重复进入
        if (s.currentPhase == StudyPhase.SPELLING && s.spellingWords.isNotEmpty()) return
        val hadSpelling = s.spellingWords.isNotEmpty()
        val words = when {
            hadSpelling -> s.spellingWords
            s.choiceWords.isNotEmpty() -> s.choiceWords.shuffled()
            else -> s.groups.flatMap { it.entries }.shuffled()
        }
        _state.value = s.copy(
            currentPhase = StudyPhase.SPELLING,
            spellingWords = words,
            choiceWords = if (hadSpelling) s.choiceWords else emptyList(),
            currentWordIndex = 0,
            spellingResult = SpellingResult.NONE,
            spellingConsecutiveWrong = 0,
            selectedMode = 2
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
        val wrongDefs = mutableListOf<String>()
        // 开关开启：优先取同组（主词+派生词）其他词的释义作为干扰项
        if (s.preferSynonym) {
            val sameGroup = s.groups.firstOrNull { g -> g.entries.any { it.id == word.id } }
            sameGroup?.entries
                ?.filter { it.id != word.id && it.definition.isNotBlank() }
                ?.map { it.definition }
                ?.distinct()
                ?.shuffled()
                ?.forEach { if (wrongDefs.size < 3) wrongDefs.add(it) }
        }
        // 不够再从整本词书补充，避免空项
        if (wrongDefs.size < 3) {
            s.bookDefinitions
                .filter { it != word.definition && it !in wrongDefs && it.isNotBlank() }
                .shuffled()
                .forEach { if (wrongDefs.size < 3) wrongDefs.add(it) }
        }
        val options = mutableListOf(word.definition); options.addAll(wrongDefs); while (options.size < 4) options.add("—")
        val shuffled = options.shuffled()
        _state.value = s.copy(choiceOptions = shuffled, choiceCorrectIndex = shuffled.indexOf(word.definition), choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1)
    }

    fun chooseAnswer(index: Int) {
        val s = _state.value; if (s.choiceResult != ChoiceResult.NONE) return
        val correct = index == s.choiceCorrectIndex
        // 选对立即加点，让用户看到进度变化
        val newProgress = if (correct) {
            val word = currentWord
            if (word != null) {
                val cur = s.wordProgress[word.id] ?: 0
                s.wordProgress.toMutableMap().also { it[word.id] = (cur + 1).coerceAtMost(3) }
            } else s.wordProgress
        } else s.wordProgress
        _state.value = s.copy(
            choiceResult = if (correct) ChoiceResult.CORRECT else ChoiceResult.WRONG,
            choiceSelectedIndex = index,
            wordProgress = newProgress
        )
    }

    fun choiceNext() {
        val s = _state.value; if (s.choiceResult == ChoiceResult.NONE) return
        val word = currentWord ?: return
        val correct = s.choiceResult == ChoiceResult.CORRECT
        // chooseAnswer 已经为正确答案更新了 wordProgress，这里直接读取
        // 错误时重置为0
        val currentDots = s.wordProgress[word.id] ?: 0
        val newDots = if (correct) currentDots else 0
        val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = newDots }
        val newRounds = s.wordRounds.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
        val newWrong = s.wordWrongCount.toMutableMap().also { if (!correct) it[word.id] = (it[word.id] ?: 0) + 1 }

        val newChoiceWords = s.choiceWords.toMutableList()
        var newPassed = s.passedCount
        val newSpellingWords = s.spellingWords.toMutableList()

        if (newDots >= 3) {
            newChoiceWords.removeAt(s.currentWordIndex)
            newSpellingWords.add(word)
            // A1: 不在此刻 +1，passedCount 只在拼写真正通过时累加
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
                choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1, selectedMode = 2)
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
    fun spellingSubmit(input: String) {
        val s = _state.value; val word = currentWord ?: return
        val text = input.trim()
        if (text.isBlank()) return
        val correct = text.equals(word.word, ignoreCase = true)
        if (correct) {
            // 防御：索引越界保护（会话恢复可能产生不一致的索引/列表）
            if (s.currentWordIndex !in s.spellingWords.indices) {
                _state.value = s.copy(currentWordIndex = 0)
                return
            }
            val wrongCount = s.spellingWrongCount[word.id] ?: 0
            val newSpelling = s.spellingWords.toMutableList()

            if (wrongCount < 3) {
                // 错误 <3 次：拼对一次即通过
                newSpelling.removeAt(s.currentWordIndex)
                val newChoiceDone = s.choiceWords.toMutableList().also { it.removeAll { c -> c.id == word.id } }
                // A1 修复：passedCount 只在拼写真正通过时 +1（选义满点不再提前计）
                val newPassed = s.passedCount + 1
                val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = 3 }
                val newWrongSpell = s.spellingWrongCount.toMutableMap().also { it.remove(word.id) }

                if (newSpelling.isEmpty()) {
                    if (newChoiceDone.isNotEmpty()) {
                        // 拼写队列用完但还有选义词 → 显示"去选义"
                        _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, choiceWords = newChoiceDone,
                            passedCount = newPassed, currentPhase = StudyPhase.CHOICE, currentWordIndex = 0,
                            spellingResult = SpellingResult.NONE, spellingConsecutiveWrong = 0,
                            choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1,
                            spellingWrongCount = newWrongSpell)
                        initChoiceOptions()
                    } else {
                        _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, choiceWords = newChoiceDone,
                            passedCount = newPassed, isFinished = true, spellingWrongCount = newWrongSpell)
                        viewModelScope.launch {
                            // v1.9.5 每日计划：本批已背完 → 标记今日完成，供下一天自动推进
                            clearSessionState()
                            markDailyPlanDone()
                        }
                    }
                } else {
                    val nextIdx = s.currentWordIndex.coerceAtMost(newSpelling.size - 1)
                    _state.value = s.copy(wordProgress = newProgress, spellingWords = newSpelling, choiceWords = newChoiceDone,
                        currentWordIndex = nextIdx, passedCount = newPassed,
                        spellingResult = SpellingResult.NONE, spellingConsecutiveWrong = 0,
                        spellingWrongCount = newWrongSpell)
                }
            } else {
                // 错误 ≥3 次：拼对也不通过，送回选义（重置该词选义点数）
                newSpelling.removeAt(s.currentWordIndex)
                val newChoiceBack = s.choiceWords.toMutableList().also { it.add(word) }
                val newProgress = s.wordProgress.toMutableMap().also { it[word.id] = 0 }
                val newRounds = s.wordRounds.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
                val newWrong = s.wordWrongCount.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
                val newWrongSpell = s.spellingWrongCount.toMutableMap().also { it.remove(word.id) }

                _state.value = s.copy(
                    wordProgress = newProgress, spellingWords = newSpelling, choiceWords = newChoiceBack,
                    currentPhase = StudyPhase.CHOICE, currentWordIndex = 0,
                    spellingResult = SpellingResult.NONE, spellingConsecutiveWrong = 0,
                    choiceResult = ChoiceResult.NONE, choiceSelectedIndex = -1,
                    wordRounds = newRounds, wordWrongCount = newWrong, spellingWrongCount = newWrongSpell
                )
                initChoiceOptions()
            }
        } else {
            _state.value = s.copy(
                spellingResult = SpellingResult.WRONG,
                spellingConsecutiveWrong = s.spellingConsecutiveWrong + 1,
                spellingWrongCount = s.spellingWrongCount.toMutableMap().also { it[word.id] = (it[word.id] ?: 0) + 1 }
            )
        }
    }

    // ===== 收藏 =====
    // 收藏状态由 init 中的观察器实时同步，这里只改 DB
    fun toggleFavoriteFromTitleBar() {
        val word = currentWord ?: return
        viewModelScope.launch {
            val s = _state.value
            if (word.id in s.favoriteWordIds) savedWordRepository.removeByWordId(word.id)
            else savedWordRepository.add(word.word, word.phonetic, word.definition, word.id, bookId = null)
        }
    }

    fun toggleFavorite(wordId: Long, word: String, phonetic: String, definition: String) {
        viewModelScope.launch {
            val s = _state.value
            if (wordId in s.favoriteWordIds) savedWordRepository.removeByWordId(wordId)
            else savedWordRepository.add(word, phonetic, definition, wordId, bookId = null)
        }
    }

    // ===== 会话状态持久化 =====

    /** 保存当前进度到DB（退出学习时调用，不累加学习记录） */
    fun saveProgress() {
        viewModelScope.launch {
            val s = _state.value; val book = repository.getActiveBook() ?: return@launch
            val settings = getSettings()
            repository.saveProgress(bookId = book.id, currentGroupIndex = s.startGroup + s.currentGroupIndex,
                mode = settings.studyMode, totalGroups = book.totalGroups)
            // 保存完整会话状态
            val json = serializeSessionState(s)
            settingsRepository.setSessionState(json)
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
            // v1.9.5 每日计划：本批已背完 → 标记今日完成，供下一天自动推进
            if (s.isFinished) {
                val settings = getSettings()
                settingsRepository.setDailyPlanStart(settings.dailyPlanStart, settings.dailyPlanDay, done = true)
            }
            clearSessionState()
            _state.value = _state.value.copy(isFinished = true)
        }
    }

    private suspend fun clearSessionState() {
        settingsRepository.setSessionState(null)
    }

    /** v1.9.5 每日计划：标记今日批次已背完（供下一天自动推进），仅在学习批次真正完成时调用。 */
    private suspend fun markDailyPlanDone() {
        if (!getSettings().weeklyPlanEnabled) return
        val s = getSettings()
        settingsRepository.setDailyPlanStart(s.dailyPlanStart, s.dailyPlanDay, done = true)
    }

    private fun serializeSessionState(s: StudyUiState): String {
        val o = JSONObject()
        o.put("selectedMode", s.selectedMode)
        o.put("currentGroupIndex", s.currentGroupIndex)
        o.put("startGroup", s.startGroup)
        o.put("studyUnit", s.studyUnit)
        o.put("highlightMainWord", s.highlightMainWord)
        o.put("shuffleReading", s.shuffleReading)
        o.put("currentPhase", s.currentPhase.name)
        o.put("currentWordIndex", s.currentWordIndex)
        o.put("passedCount", s.passedCount)
        o.put("totalCount", s.totalCount)
        o.put("spellingConsecutiveWrong", s.spellingConsecutiveWrong)

        // 组ID列表（恢复 groups 用）
        val gids = JSONArray()
        s.groups.forEach { gids.put(it.groupId) }
        o.put("groupIds", gids)

        // 单词ID列表
        o.put("knowWords", JSONArray(s.knowWords.map { it.id }))
        o.put("knowIndex", s.knowIndex)
        o.put("choiceWords", JSONArray(s.choiceWords.map { it.id }))
        o.put("spellingWords", JSONArray(s.spellingWords.map { it.id }))

        // 进度 map
        val wp = JSONObject()
        s.wordProgress.forEach { (k, v) -> wp.put(k.toString(), v) }
        o.put("wordProgress", wp)

        val wd = JSONObject()
        s.wordRounds.forEach { (k, v) -> wd.put(k.toString(), v) }
        o.put("wordRounds", wd)

        val ww = JSONObject()
        s.wordWrongCount.forEach { (k, v) -> ww.put(k.toString(), v) }
        o.put("wordWrongCount", ww)

        // 每词拼写累计错误次数（≥3 次送回选义，需持久化以支持中断恢复）
        val sww = JSONObject()
        s.spellingWrongCount.forEach { (k, v) -> sww.put(k.toString(), v) }
        o.put("spellingWrongCount", sww)

        return o.toString()
    }

    private suspend fun restoreSessionState(json: String, bookName: String, totalGroupsInBook: Int): StudyUiState? {
        return try {
            val o = JSONObject(json)
            val book = repository.getActiveBook() ?: return null
            val groupIds = o.getJSONArray("groupIds")
            val startGroup = o.optInt("startGroup", 0)

            // 根据 groupIds 恢复 groups
            val groups = mutableListOf<StudyGroup>()
            for (i in 0 until groupIds.length()) {
                val gid = groupIds.getLong(i)
                val entries = repository.getWordEntriesByGroupId(gid)
                if (entries.isNotEmpty()) {
                    groups.add(StudyGroup(groupId = gid, groupIndex = i, entries = entries))
                }
            }
            if (groups.isEmpty()) return null

            // 恢复单词列表（B1 修复：按保存时的顺序恢复，而非 filter 去重导致顺序丢失）
            val allWords = groups.flatMap { it.entries }
            val idToWord = allWords.associateBy { it.id }

            // 用 `associateBy` 按保存顺序恢复单词；仅保留还在词书中的词（词可能被删）
            fun restoreWords(arr: JSONArray): List<WordEntryEntity> =
                (0 until arr.length())
                    .mapNotNull { idToWord[arr.getLong(it)] }

            val wpJson = o.getJSONObject("wordProgress")
            val wordProgress = mutableMapOf<Long, Int>()
            for (k in wpJson.keys()) wordProgress[k.toLong()] = wpJson.getInt(k)

            val wrJson = o.optJSONObject("wordRounds") ?: JSONObject()
            val wordRounds = mutableMapOf<Long, Int>()
            for (k in wrJson.keys()) wordRounds[k.toLong()] = wrJson.getInt(k)

            val wwJson = o.optJSONObject("wordWrongCount") ?: JSONObject()
            val wordWrongCount = mutableMapOf<Long, Int>()
            for (k in wwJson.keys()) wordWrongCount[k.toLong()] = wwJson.getInt(k)

            // 恢复每词拼写累计错误次数（≥3 次送回选义）
            val swwJson = o.optJSONObject("spellingWrongCount") ?: JSONObject()
            val spellingWrongCount = mutableMapOf<Long, Int>()
            for (k in swwJson.keys()) spellingWrongCount[k.toLong()] = swwJson.getInt(k)

            val bookDefinitions = repository.getAllDefinitions(book.id)

            val restoredPhase = try { StudyPhase.valueOf(o.getString("currentPhase")) } catch (_: Exception) { StudyPhase.READING }

            StudyUiState(
                groups = groups,
                currentGroupIndex = o.optInt("currentGroupIndex", 0),
                isLoading = false,
                noBook = false,
                isFinished = false,
                bookName = bookName,
                // favoriteWordIds 由 init 观察器实时维护
                startGroup = startGroup,
                totalGroupsInBook = totalGroupsInBook,
                studyUnit = o.optString("studyUnit", "group"),
                highlightMainWord = o.optBoolean("highlightMainWord", true),
                shuffleReading = o.optBoolean("shuffleReading", false),
                preferSynonym = o.optBoolean("preferSynonym", false),
                selectedMode = o.optInt("selectedMode", 0),
                currentPhase = restoredPhase,
                knowWords = restoreWords(o.optJSONArray("knowWords") ?: JSONArray()),
                knowIndex = o.optInt("knowIndex", 0),
                choiceOptions = emptyList(),
                choiceCorrectIndex = 0,
                choiceResult = ChoiceResult.NONE,
                choiceSelectedIndex = -1,
                spellingResult = SpellingResult.NONE,
                spellingConsecutiveWrong = o.optInt("spellingConsecutiveWrong", 0),
                wordProgress = wordProgress,
                choiceWords = restoreWords(o.optJSONArray("choiceWords") ?: JSONArray()),
                spellingWords = restoreWords(o.optJSONArray("spellingWords") ?: JSONArray()),
                currentWordIndex = o.optInt("currentWordIndex", 0),
                passedCount = o.optInt("passedCount", 0),
                totalCount = o.optInt("totalCount", allWords.size),
                wordRounds = wordRounds,
                wordWrongCount = wordWrongCount,
                spellingWrongCount = spellingWrongCount,
                bookDefinitions = bookDefinitions
            )
        } catch (_: Exception) {
            null
        }
    }
}
