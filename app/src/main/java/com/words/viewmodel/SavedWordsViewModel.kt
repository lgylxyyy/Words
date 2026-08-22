package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.SavedWordEntity
import com.words.data.repository.SavedWordRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 生词本 ViewModel。
 */
class SavedWordsViewModel(
    private val repository: SavedWordRepository
) : ViewModel() {

    val words: StateFlow<List<SavedWordEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun remove(id: Long) = viewModelScope.launch { repository.remove(id) }
}
