package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.WordBookEntity
import com.words.data.repository.SavedWordRepository
import com.words.data.repository.WordBookRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * 首页 ViewModel：展示词书列表、学习/复习入口、生词本数量。
 */
class HomeViewModel(
    private val wordBookRepository: WordBookRepository,
    private val savedWordRepository: SavedWordRepository
) : ViewModel() {

    val books: StateFlow<List<WordBookEntity>> = wordBookRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedWordCount: StateFlow<Int> = savedWordRepository.observeAll()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun startLearning() {
        // Phase 2 实现：进入阅读模式学习
    }

    fun startReview() {
        // Phase 3 实现：进入复习队列
    }
}
