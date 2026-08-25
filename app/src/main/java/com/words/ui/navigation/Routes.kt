package com.words.ui.navigation

/**
 * 统一页面路由表（v4，见设计文档 6.13）。
 */
object Routes {
    const val HOME = "home"
    const val STATISTICS = "statistics"
    const val SETTINGS = "settings"

    // 设置页二级/三级页面
    const val BOOK_DETAIL = "book_detail"                        // 词书详情（四级）
    const val SETTINGS_WORD_BOOK = "settings/wordbook"           // 词书管理（三级）
    const val SETTINGS_STUDY = "settings/study"                  // 学习设置（二级）
    const val SETTINGS_THEME = "settings/theme"                  // 深色模式（二级）
    const val SETTINGS_ABOUT = "settings/about"                  // 关于（二级）
    const val SETTINGS_NOTIFICATION = "settings/notification"     // 通知管理（二级）

    // 学习相关
    const val STUDY = "study"                                    // 学习页（起始组 + 模式）
    const val REVIEW = "review"                                  // 复习页
    const val RECITE = "recite"                                  // 背诵生词页
    const val SAVED_WORDS = "saved_words"                        // 生词本页面
    const val WORD_DETAIL = "word_detail/{wordId}"               // 单词详情
}

/**
 * 底部导航三个 Tab。
 */
enum class BottomTab(val route: String, val label: String) {
    HOME(Routes.HOME, "首页"),
    STATISTICS(Routes.STATISTICS, "统计"),
    SETTINGS(Routes.SETTINGS, "设置")
}
