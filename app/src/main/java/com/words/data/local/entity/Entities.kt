package com.words.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * 一组单词及其全部条目（主词 + 派生词），用于词书详情页展示。
 */
data class GroupWithEntries(
    @Embedded val group: WordGroupEntity,
    @Relation(parentColumn = "id", entityColumn = "groupId")
    val entries: List<WordEntryEntity>
)

/**
 * 词书表
 */
@Entity(tableName = "word_books")
data class WordBookEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val totalGroups: Int,
    val importTime: Long,
    val isCurrent: Boolean = false  // 是否为当前学习词书
)

/**
 * 单词组表（一组 = 主词 + 派生词列表）
 */
@Entity(tableName = "word_groups")
data class WordGroupEntity(
    @PrimaryKey val id: Long,
    val bookId: Long,
    val groupId: Int,          // Excel 中的序号
    val groupIndex: Int        // 在数据库中的排序索引（从 0 开始）
)

/**
 * 单词条目表
 */
@Entity(tableName = "word_entries")
data class WordEntryEntity(
    @PrimaryKey val id: Long,
    val groupId: Long,
    val word: String,
    val phonetic: String,
    val definition: String,
    val isMainWord: Boolean    // true = 有编号的主词；false = 派生词
)

/**
 * 单词掌握度表（核心：错误次数 + 两模式通过状态，复习算法的数据基础）
 *
 * v4.1 修复：移除 isOfficiallyPassed 存储字段，统一使用派生属性 isOfficial，
 * 避免 choicePassed/spellingPassed 更新后忘记同步的风险。
 *
 * WordMastery 记录在单词首次在选义或拼写模式被实际作答时创建（阅读模式纯浏览不创建）。
 */
@Entity(tableName = "word_mastery")
data class WordMasteryEntity(
    @PrimaryKey val wordId: Long,        // 关联 word_entries.id
    val bookId: Long,
    val errorCount: Int = 0,             // 历史累计错误次数（选义+拼写合计）
    val choiceConsecutivePass: Int = 0,  // 选义模式当前连续通过次数
    val choicePassed: Boolean = false,   // 选义模式是否已通过（连续 3 次）
    val spellingPassed: Boolean = false, // 拼写模式是否已通过（拼对 1 次）
    val reviewStage: Int = 0,            // 艾宾浩斯复习阶段索引
    val nextReviewTime: Long = 0L,       // 下次复习时间戳
    val lastReviewTime: Long = 0L        // 上次复习时间戳
) {
    val isOfficial: Boolean get() = choicePassed && spellingPassed
}

/**
 * 学习进度表
 */
@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val bookId: Long,
    val currentGroupIndex: Int,
    // v4.1 移除 reviewQueue 字段：复习队列现由 buildReviewQueue() 从 word_mastery 表动态计算
    val lastStudyTime: Long,
    val isCompleted: Boolean,
    val studyMode: String = "reading"  // reading / choice / spelling
)

/**
 * 生词本表（word 加唯一索引防重复加入）
 */
@Entity(
    tableName = "saved_words",
    indices = [Index(value = ["word"], unique = true)]
)
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String,
    val definition: String,        // 可能为空：查询面板加入且不在词书中的单词
    val wordId: Long? = null,      // 关联 word_entries.id（不在任何词书中时为 null）
    val bookId: Long? = null,      // 关联 word_books.id（不在任何词书中时为 null）
    val savedTime: Long,
    val consecutivePassCount: Int = 0  // 背诵连续成功次数（达到 2 自动移除）
)

/**
 * 查询历史表
 */
@Entity(tableName = "query_history")
data class QueryHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val queryTime: Long
)

/**
 * 学习设置表（单例行 id=0）
 */
@Entity(tableName = "study_settings")
data class StudySettingsEntity(
    @PrimaryKey val id: Int = 0,
    val groupsPerSession: Int = 20,     // 每次学习组数
    val studyMode: String = "reading",  // 默认学习模式
    val autoPronounce: Boolean = true,  // 自动发音
    val accent: String = "american",    // 美式 / 英式
    val themeMode: String = "system",    // system / light / dark
    val studyUnit: String = "group",     // "group" 按组 / "word" 按词
    val reviewCount: Int = 20,           // 每次复习组数或单词量
    val sessionState: String? = null,    // JSON: 会话状态
    val highlightMainWord: Boolean = true, // 按组阅读时主词加粗突出；按词模式下无效
    val shuffleReading: Boolean = false,  // 按词阅读时打乱顺序；按组模式下无效
    val preferSynonym: Boolean = false,  // 选义干扰项优先用同组派生词释义
    // v1.9.5 每日学习计划（按星期自动更新范围）
    val weeklyPlanEnabled: Boolean = false, // 是否启用每日计划（开启后按星期自动推进学习范围）
    val studyWeekdayStart: Int = 1,          // 星期几开始背（1=周一…7=周日）
    val studyWeekdayEnd: Int = 7,            // 星期几结束背（1=周一…7=周日）
    val dailyPlanStart: Int = 0,             // 今日计划起始组索引（0 基），跨天自动推进
    val dailyPlanDay: Int = 0,               // 最近一次自动推进时的 epoch 日（Unix 天数）
    val dailyPlanDone: Boolean = true,       // 今日批次是否已背完（推进前检查，未背完则先提醒）
    // v1.9.6 通知管理（学习提醒）
    val notificationEnabled: Boolean = false, // 是否开启每日学习提醒通知
    val notificationHour: Int = 20,           // 提醒小时（0-23）
    val notificationMinute: Int = 0           // 提醒分钟（0-59）
)

/**
 * 学习记录表（统计页数据源，按天一条）
 */
@Entity(tableName = "study_records")
data class StudyRecordEntity(
    @PrimaryKey val date: String,          // yyyy-MM-dd（按天一条）
    val newGroups: Int = 0,                // 当日新学组数
    val newWords: Int = 0,                 // 当日新学单词数
    val reviewedWords: Int = 0,            // 当日复习/背诵单词数
    val studyDuration: Long = 0L           // 当日学习时长（毫秒）
)
