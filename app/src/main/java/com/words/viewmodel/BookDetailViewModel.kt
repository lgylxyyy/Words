package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.local.entity.GroupWithEntries
import com.words.data.local.entity.WordEntryEntity
import com.words.data.repository.SavedWordRepository
import com.words.data.repository.WordBookRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest

/**
 * 词书详情页状态。
 */
data class BookDetailUiState(
    val bookId: Long = -1,
    val bookName: String = "",
    val groups: List<GroupWithEntries> = emptyList(),
    val favoriteWordIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false
)

class BookDetailViewModel(
    private val wordBookRepository: WordBookRepository,
    private val savedWordRepository: SavedWordRepository
) : ViewModel() {

    private val _state = MutableStateFlow(BookDetailUiState())
    val state: StateFlow<BookDetailUiState> = _state.asStateFlow()

    init {
        // 实时观察生词本：收藏状态 = 生词本实时内容（跨词书，不按 bookId 过滤）
        // 这样无论从哪里收藏/取消，详情页收藏标记始终与生词本一致
        viewModelScope.launch {
            savedWordRepository.observeSavedWordIds().collectLatest { ids ->
                _state.value = _state.value.copy(favoriteWordIds = ids)
            }
        }
    }

    fun load(bookId: Long) {
        viewModelScope.launch {
            val book = wordBookRepository.getBook(bookId)
            if (book == null) {
                _state.value = _state.value.copy(isLoading = false, isDeleted = true)
                return@launch
            }
            val groups = wordBookRepository.getGroupsWithEntries(bookId)
            // 组内主词在前
            val ordered = groups.map { g ->
                g.copy(entries = g.entries.sortedBy { !it.isMainWord })
            }
            // favoriteWordIds 由 init 中的观察器实时维护，这里不再手动取
            _state.value = _state.value.copy(
                bookId = bookId,
                bookName = book.name,
                groups = ordered,
                isLoading = false
            )
        }
    }

    fun rename(newName: String) {
        val s = _state.value
        if (newName.isBlank() || newName == s.bookName) return
        viewModelScope.launch {
            wordBookRepository.renameBook(s.bookId, newName.trim())
            _state.value = _state.value.copy(bookName = newName.trim())
        }
    }

    fun setCurrent() {
        viewModelScope.launch { wordBookRepository.setCurrentBook(_state.value.bookId) }
    }

    fun deleteProgress() {
        viewModelScope.launch { wordBookRepository.deleteProgress(_state.value.bookId) }
    }

    fun deleteBook() {
        viewModelScope.launch {
            wordBookRepository.deleteBook(_state.value.bookId)
            _state.value = _state.value.copy(isDeleted = true)
        }
    }

    /** 切换某单词的收藏状态。收藏状态由 init 观察器实时同步，这里只改 DB。 */
    fun toggleFavorite(entry: WordEntryEntity) {
        val s = _state.value
        viewModelScope.launch {
            val isFav = entry.id in s.favoriteWordIds
            if (isFav) {
                savedWordRepository.removeByWordId(entry.id)
            } else {
                savedWordRepository.add(
                    word = entry.word,
                    phonetic = entry.phonetic,
                    definition = entry.definition,
                    wordId = entry.id,
                    bookId = s.bookId
                )
            }
            // favoriteWordIds 由观察器自动更新，无需手动回写
        }
    }

    /** 导出词书为 .xlsx 字节流。 */
    fun exportBook(onResult: (ByteArray) -> Unit) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                wordBookRepository.exportBook(_state.value.bookId)
            }
            onResult(bytes)
        }
    }
}
