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
            val favorites = savedWordRepository.getSavedWordIdsByBook(bookId)
            _state.value = _state.value.copy(
                bookId = bookId,
                bookName = book.name,
                groups = ordered,
                favoriteWordIds = favorites,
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

    /** 切换某单词的收藏状态。 */
    fun toggleFavorite(entry: WordEntryEntity) {
        val s = _state.value
        viewModelScope.launch {
            val isFav = entry.id in s.favoriteWordIds
            if (isFav) {
                savedWordRepository.removeByWordId(entry.id)
                _state.value = _state.value.copy(
                    favoriteWordIds = s.favoriteWordIds - entry.id
                )
            } else {
                savedWordRepository.add(
                    word = entry.word,
                    phonetic = entry.phonetic,
                    definition = entry.definition,
                    wordId = entry.id,
                    bookId = s.bookId
                )
                _state.value = _state.value.copy(
                    favoriteWordIds = s.favoriteWordIds + entry.id
                )
            }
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
