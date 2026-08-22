package com.words.data

import com.words.data.local.entity.WordBookEntity
import com.words.data.local.entity.WordEntryEntity
import com.words.data.local.entity.WordGroupEntity
import org.apache.poi.ss.usermodel.DataFormatter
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
 * Excel 词书解析器。
 *
 * 基于 v4.2 第九章，修复两个真实 Bug：
 * - Bug A：用 DataFormatter 读取序号，避免数字单元格返回 "1.0" 导致误判
 * - Bug B：表头行关键字匹配跳过，每组开始时清空派生词列表
 *
 * 解析全程不抛异常（解析失败返回 null），由调用方展示降级提示。
 */
object ExcelParser {

    private val headerKeywords = setOf(
        "序号", "单词", "音标", "释义",
        "no.", "word", "phonetic", "definition", "no", "words"
    )

    /**
     * 解析 Excel 输入流为词书数据。失败返回 null。
     */
    fun parse(inputStream: InputStream, bookName: String): ParsedWordBook? {
        return try {
            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)
            val formatter = DataFormatter()

            // 主键自增计数器
            var nextGroupId = 1L
            var nextEntryId = 1L

            val groups = mutableListOf<WordGroupEntity>()
            val entries = mutableListOf<WordEntryEntity>()
            var currentGroupId: Long = 0L
            var currentGroupIndex = -1
            var currentSeq = 0
            var hasMainWord = false

            for (row in sheet) {
                val seqText = formatter.formatCellValue(row.getCell(0)).trim()
                val word = formatter.formatCellValue(row.getCell(1)).trim()
                val phonetic = formatter.formatCellValue(row.getCell(2)).trim()
                val definition = formatter.formatCellValue(row.getCell(3)).trim()

                // 跳过表头行（Bug B）
                if (seqText.lowercase() in headerKeywords || word.lowercase() in headerKeywords) continue
                if (word.isEmpty()) continue

                if (seqText.isNotEmpty() && seqText.all { it.isDigit() }) {
                    // 有编号 -> 主词，新组开始（Bug B：新组必然清空派生词）
                    currentGroupIndex++
                    currentSeq = seqText.toInt()
                    currentGroupId = nextGroupId++
                    groups.add(
                        WordGroupEntity(
                            id = currentGroupId,
                            bookId = 0L, // 导入时填充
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
                    // 无编号且有主词 -> 派生词（首个主词之前的孤立行跳过）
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

            if (groups.isEmpty()) return null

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
        } catch (_: Exception) {
            null
        }
    }

    private fun generateBookId(name: String): Long {
        var h = 1125899906842597L
        for (c in name) { h = 31 * h + c.code }
        return h and Long.MAX_VALUE
    }
}
