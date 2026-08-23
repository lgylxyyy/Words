package com.words.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.words.data.ExcelParser
import com.words.data.local.entity.WordBookEntity
import com.words.data.repository.WordBookRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream

/**
 * 词书管理 ViewModel。
 */
class WordBookViewModel(
    private val wordBookRepository: WordBookRepository
) : ViewModel() {

    val books: StateFlow<List<WordBookEntity>> = wordBookRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 词书统计：bookId → (组数, 词数) */
    data class BookStat(val groups: Int, val words: Int)

    private val _bookStats = MutableStateFlow<Map<Long, BookStat>>(emptyMap())
    val bookStats: StateFlow<Map<Long, BookStat>> = _bookStats.asStateFlow()

    init {
        viewModelScope.launch {
            books.collect { list ->
                val stats = list.associate { book ->
                    val words = wordBookRepository.countWords(book.id)
                    book.id to BookStat(book.totalGroups, words)
                }
                _bookStats.value = stats
            }
        }
    }

    // 导入状态：idle / importing / success / error
    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    sealed interface ImportState {
        data object Idle : ImportState
        data object Importing : ImportState
        data class Success(val bookName: String) : ImportState
        data object Error : ImportState
    }

    /**
     * 解析并导入词书（IO 线程）。
     * 新导入统一命名为「新词书」（重名自动加序号），并设为当前词书。
     */
    fun importExcel(bytes: ByteArray) {
        _importState.value = ImportState.Importing
        viewModelScope.launch {
            val existingNames = books.value.map { it.name }.toSet()
            val newName = generateUniqueName("新词书", existingNames)
            val result = withContext(Dispatchers.IO) {
                ExcelParser.parse(ByteArrayInputStream(bytes), newName)
            }
            if (result == null) {
                _importState.value = ImportState.Error
            } else {
                try {
                    wordBookRepository.importBook(result.book, result.groups, result.entries)
                    wordBookRepository.setCurrentBook(result.book.id)
                    _importState.value = ImportState.Success(newName)
                } catch (e: Exception) {
                    _importState.value = ImportState.Error
                }
            }
        }
    }

    fun resetImportState() {
        _importState.value = ImportState.Idle
    }

    fun setCurrent(bookId: Long) {
        viewModelScope.launch { wordBookRepository.setCurrentBook(bookId) }
    }

    fun rename(bookId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { wordBookRepository.renameBook(bookId, newName.trim()) }
    }

    fun delete(bookId: Long) {
        viewModelScope.launch { wordBookRepository.deleteBook(bookId) }
    }

    fun deleteProgress(bookId: Long) {
        viewModelScope.launch { wordBookRepository.deleteProgress(bookId) }
    }

    /** 生成不重复的名称：base、base2、base3… */
    private fun generateUniqueName(base: String, existing: Set<String>): String {
        if (base !in existing) return base
        var i = 2
        while ("$base$i" in existing) i++
        return "$base$i"
    }
}
