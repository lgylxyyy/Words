package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.WordMasteryEntity
import com.words.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 复习页状态。
 */
data class ReviewUiState(
    val isLoading: Boolean = true,
    val isEmpty: Boolean = false,          // 无到期词（复习队列为空）
    val isFinished: Boolean = false,       // 本次复习完成
    // 当前待复习词
    val current: ReviewItem? = null,
    val revealDefinition: Boolean = false, // 词义是否已展示（先看词→再选认识/不认识）
    val reviewedCount: Int = 0,            // 已复习数量
    val dueCount: Int = 0                  // 本轮到期总数
)

/**
 * 一条复习项。
 */
data class ReviewItem(
    val wordId: Long,
    val word: String,
    val phonetic: String,
    val definition: String,
    val mastery: WordMasteryEntity
)

/**
 * 复习 ViewModel：加载到期艾宾浩斯队列，认识/不认识按算法更新掌握度。
 */
class ReviewViewModel(
    private val repository: StudyRepository,
    private val getReviewCount: suspend () -> Int
) : ViewModel() {

    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state

    private var queue: List<ReviewItem> = emptyList()
    private var cursor = 0

    /** 加载到期复习队列。 */
    fun loadReview() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isEmpty = false, isFinished = false)
            val book = repository.getActiveBook()
            if (book == null) {
                _state.value = _state.value.copy(isLoading = false, isEmpty = true)
                return@launch
            }
            val limit = getReviewCount()
            val due = repository.getDueReviews(book.id, limit, System.currentTimeMillis())
            if (due.isEmpty()) {
                _state.value = _state.value.copy(isLoading = false, isEmpty = true)
                return@launch
            }
            // 组装复习项：从 word_entries 取名、音标、释义
            queue = due.mapNotNull { m ->
                val entry = repository.getEntryById(m.wordId)
                if (entry == null) null
                else ReviewItem(
                    wordId = m.wordId,
                    word = entry.word,
                    phonetic = entry.phonetic,
                    definition = entry.definition,
                    mastery = m
                )
            }
            cursor = 0
            _state.value = _state.value.copy(
                isLoading = false,
                dueCount = queue.size,
                current = queue.firstOrNull(),
                revealDefinition = false,
                reviewedCount = 0
            )
        }
    }

    /** 显示释义（复习流程第二步）。 */
    fun reveal() {
        _state.value = _state.value.copy(revealDefinition = true)
    }

    /** 认识：stage+1，下次间隔拉长。 */
    fun rateKnown() = advance(known = true)

    /** 不认识：stage 归零，错误+1，下次间隔缩短。 */
    fun rateUnknown() = advance(known = false)

    /** 通用推进：按认识/不认识更新掌握度写回 DB，前进一条。 */
    private fun advance(known: Boolean) {
        val item = _state.value.current ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = if (known) {
                StudyRepository.advanceStageOnCorrect(item.mastery, now)
            } else {
                StudyRepository.resetStageOnWrong(item.mastery, now)
            }
            repository.upsertMastery(updated)

            cursor++
            val s = _state.value
            val next = queue.getOrNull(cursor)
            if (next == null) {
                _state.value = s.copy(isFinished = true, current = null, reviewedCount = s.reviewedCount + 1)
            } else {
                _state.value = s.copy(
                    current = next,
                    revealDefinition = false,
                    reviewedCount = s.reviewedCount + 1
                )
            }
        }
    }
}