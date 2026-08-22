package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.WordBookEntity
import com.words.data.repository.WordBookRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 词书管理 ViewModel。
 */
class WordBookViewModel(
    private val wordBookRepository: WordBookRepository
) : ViewModel() {

    val books: StateFlow<List<WordBookEntity>> = wordBookRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Phase 4 实现：使用系统文件选择器选择 Excel 并导入。
     */
    fun importFromFile() {
        // TODO(Phase 4): 启动 SAF 文件选择器，解析 Excel，调用 repository.importBook()
    }
}
