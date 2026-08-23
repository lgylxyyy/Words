package com.words.data

import android.util.Log
import com.words.data.local.entity.WordBookEntity
import com.words.data.local.entity.WordEntryEntity
import com.words.data.local.entity.WordGroupEntity
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.InputStream

/**
 * 解析结果：一本词书的完整数据。
 */
data class ParsedWordBook(
    val book: WordBookEntity,
    val groups: List<WordGroupEntity>,
    val entries: List<WordEntryEntity>
)

/**
 * Excel 词书解析器（健壮版）。
 *
 * 列布局自动检测：
 * - 优先从表头识别「序号 / 单词 / 音标 / 释义」列
 * - 无表头时按默认 0=序号, 1=单词, 2=音标, 3=释义
 * - 支持无序号文件（每行都是主词）
 * - 表头关键字跳过
 *
 * 解析失败返回 null，并记录失败原因日志。
 */
object ExcelParser {
    private const val TAG = "ExcelParser"

    private val headerKeywords = setOf(
        "序号", "单词", "音标", "释义",
        "no.", "word", "phonetic", "definition", "no", "words",
        "序号", "words", "word", "音标", "释义"
    )

    // 列布局：0=序号, 1=单词, 2=音标, 3=释义
    private data class ColumnLayout(
        val seq: Int = 0,
        val word: Int = 1,
        val phonetic: Int = 2,
        val definition: Int = 3,
        val hasSeq: Boolean = true
    )

    /**
     * 解析 Excel 输入流为词书数据。失败返回 null。
     */
    fun parse(inputStream: InputStream, bookName: String): ParsedWordBook? {
        return try {
            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)
            val formatter = DataFormatter()

            val layout = detectLayout(sheet, formatter)

            // 主键自增计数器
            var nextGroupId = 1L
            var nextEntryId = 1L

            val groups = mutableListOf<WordGroupEntity>()
            val entries = mutableListOf<WordEntryEntity>()
            var currentGroupId: Long = 0L
            var currentGroupIndex = -1
            var currentSeq = 0
            var hasMainWord = false
            var dataRows = 0

            for (row in sheet) {
                val seqText = cellText(row, layout.seq, formatter)
                val word = cellText(row, layout.word, formatter)
                val phonetic = cellText(row, layout.phonetic, formatter)
                val definition = cellText(row, layout.definition, formatter)

                // 跳过表头行
                if (seqText.lowercase() in headerKeywords || word.lowercase() in headerKeywords) continue
                if (word.isEmpty()) continue
                dataRows++

                val isSeqNumeric = seqText.isNotEmpty() && seqText.all { it.isDigit() }
                // 有序号：数字序号为主词；无序号：每行都是主词（新组）
                val isNewMainWord = if (layout.hasSeq) isSeqNumeric else true

                if (isNewMainWord) {
                    // 主词，新组开始
                    currentGroupIndex++
                    currentSeq = seqText.toIntOrNull() ?: (currentGroupIndex + 1)
                    currentGroupId = nextGroupId++
                    groups.add(
                        WordGroupEntity(
                            id = currentGroupId,
                            bookId = 0L,
                            groupId = currentSeq,
                            groupIndex = currentGroupIndex
                        )
                    )
                    entries.add(
                        WordEntryEntity(
                            id = nextEntryId++,
                            groupId = currentGroupId,
                            word = word,
                            phonetic = phonetic,
                            definition = definition,
                            isMainWord = true
                        )
                    )
                    hasMainWord = true
                } else if (hasMainWord) {
                    // 派生词
                    entries.add(
                        WordEntryEntity(
                            id = nextEntryId++,
                            groupId = currentGroupId,
                            word = word,
                            phonetic = phonetic,
                            definition = definition,
                            isMainWord = false
                        )
                    )
                }
            }

            if (groups.isEmpty()) {
                Log.w(TAG, "解析失败: 无有效单词组。数据行=$dataRows, 布局=$layout")
                return null
            }

            val book = WordBookEntity(
                id = generateBookId(bookName),
                name = bookName,
                totalGroups = groups.size,
                importTime = System.currentTimeMillis()
            )
            ParsedWordBook(
                book = book,
                groups = groups.map { it.copy(bookId = book.id) },
                entries = entries
            )
        } catch (e: Exception) {
            Log.e(TAG, "解析异常", e)
            null
        }
    }

    /**
     * 检测列布局：扫描表头行（含关键字的行），找到各列位置。
     */
    private fun detectLayout(sheet: org.apache.poi.ss.usermodel.Sheet, formatter: DataFormatter): ColumnLayout {
        for (row in sheet) {
            val firstCell = cellText(row, 0, formatter).lowercase().trim()
            val isHeader = firstCell in headerKeywords || row.any { cellText(row, it.columnIndex, formatter).lowercase().trim() in headerKeywords }
            if (!isHeader) continue
            // 找到表头，确定列
            var seq = 0
            var word = 1
            var phonetic = 2
            var definition = 3
            var hasSeq = true
            val cols = mutableMapOf<String, Int>()
            for (cell in row) {
                val header = formatter.formatCellValue(cell).lowercase().trim()
                when {
                    header == "序号" || header == "no." || header == "no" || header == "序号" -> cols["seq"] = cell.columnIndex
                    header == "单词" || header == "word" || header == "words" -> cols["word"] = cell.columnIndex
                    header == "音标" || header == "phonetic" -> cols["phonetic"] = cell.columnIndex
                    header == "释义" || header == "definition" -> cols["definition"] = cell.columnIndex
                }
            }
            if (cols.containsKey("word")) {
                seq = cols["seq"] ?: 0
                word = cols["word"] ?: 1
                phonetic = cols["phonetic"] ?: 2
                definition = cols["definition"] ?: 3
                hasSeq = cols.containsKey("seq")
            }
            return ColumnLayout(seq, word, phonetic, definition, hasSeq)
        }
        return ColumnLayout()
    }

    private fun cellText(row: Row, index: Int, formatter: DataFormatter): String {
        val cell: Cell? = row.getCell(index)
        return if (cell == null) "" else formatter.formatCellValue(cell).trim()
    }

    private fun generateBookId(name: String): Long {
        var h = 1125899906842597L
        for (c in name) { h = 31 * h + c.code }
        return h and Long.MAX_VALUE
    }
}
