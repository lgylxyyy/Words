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
import java.io.InputStream

/**
 * 词书管理 ViewModel。
 */
class WordBookViewModel(
    private val wordBookRepository: WordBookRepository
) : ViewModel() {

    val books: StateFlow<List<WordBookEntity>> = wordBookRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
     *
     * @param bytes 已完整读出的文件字节（防止调用方关闭流后异步解析失败）
     */
    fun importExcel(bytes: ByteArray, bookName: String) {
        _importState.value = ImportState.Importing
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcelParser.parse(ByteArrayInputStream(bytes), bookName)
            }
            if (result == null) {
                _importState.value = ImportState.Error
            } else {
                try {
                    wordBookRepository.importBook(result.book, result.groups, result.entries)
                    _importState.value = ImportState.Success(result.book.name)
                } catch (e: Exception) {
                    // 同名词书重复导入（主键冲突）等异常
                    _importState.value = ImportState.Error
                }
            }
        }
    }

    fun resetImportState() {
        _importState.value = ImportState.Idle
    }
}
