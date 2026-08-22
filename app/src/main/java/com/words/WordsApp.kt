package com.words

import android.app.Application
import com.words.data.local.AppDatabase

/**
 * Words 应用入口。
 * 负责初始化 Room 数据库。
 */
class WordsApp : Application() {

    companion object {
        lateinit var instance: WordsApp
            private set
        lateinit var database: AppDatabase
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AppDatabase.getInstance(this)
    }
}
