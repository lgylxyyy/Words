package com.words.di

import com.words.WordsApp
import com.words.data.local.AppDatabase
import com.words.data.repository.*
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.words.viewmodel.BookDetailViewModel
import com.words.viewmodel.HomeViewModel
import com.words.viewmodel.ReviewViewModel
import com.words.viewmodel.SavedWordsViewModel
import com.words.viewmodel.StudySettingsViewModel
import com.words.viewmodel.StudyViewModel
import com.words.viewmodel.StatsViewModel
import com.words.viewmodel.WordBookViewModel

/**
 * 手动依赖注入容器（轻量，避免引入 Hilt）。
 */
class AppContainer(private val app: WordsApp) {

    private val database: AppDatabase by lazy { WordsApp.database }

    val studySettingsRepository: StudySettingsRepository by lazy {
        StudySettingsRepository(database.studySettingsDao())
    }

    val wordBookRepository: WordBookRepository by lazy {
        WordBookRepository(
            database,
            database.wordBookDao(),
            database.wordGroupDao(),
            database.wordEntryDao(),
            database.wordMasteryDao(),
            database.learningProgressDao(),
            database.savedWordDao(),
            database.studySettingsDao()
        )
    }

    val savedWordRepository: SavedWordRepository by lazy {
        SavedWordRepository(database.savedWordDao())
    }

    val studyRecordRepository: StudyRecordRepository by lazy {
        StudyRecordRepository(database.studyRecordDao())
    }

    val studyRepository: StudyRepository by lazy {
        StudyRepository(
            database.wordBookDao(),
            database.wordGroupDao(),
            database.wordEntryDao(),
            database.learningProgressDao(),
            database.studyRecordDao(),
            database.wordMasteryDao()
        )
    }
}

/**
 * 统一 ViewModel 工厂。
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        val app = WordsApp.instance
        val container = AppContainer(app)

        initializer {
            StudySettingsViewModel(container.studySettingsRepository)
        }
        initializer {
            HomeViewModel(container.wordBookRepository, container.savedWordRepository)
        }
        initializer {
            WordBookViewModel(container.wordBookRepository)
        }
        initializer {
            SavedWordsViewModel(container.savedWordRepository)
        }
        initializer {
            StudyViewModel(
                container.studyRepository,
                container.savedWordRepository,
                container.studySettingsRepository,
                getSettings = { container.studySettingsRepository.getSettings() }
            )
        }
        initializer {
            BookDetailViewModel(container.wordBookRepository, container.savedWordRepository)
        }
        initializer {
            ReviewViewModel(
                container.studyRepository,
                getReviewCount = { container.studySettingsRepository.getSettings().reviewCount }
            )
        }
        initializer {
            StatsViewModel(
                container.studyRecordRepository,
                container.studySettingsRepository,
                container.studyRepository,
                getSettings = { container.studySettingsRepository.getSettings() }
            )
        }
    }
}
