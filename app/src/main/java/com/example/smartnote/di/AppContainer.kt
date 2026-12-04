package com.example.smartnote.di

import android.content.Context
import com.example.smartnote.data.ai.AiRepository
import com.example.smartnote.data.local.AppDatabase
import com.example.smartnote.data.local.DatabaseSeeder
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.DataRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.TagRepository
import com.example.smartnote.data.repository.SearchRepository
import com.example.smartnote.data.repository.SettingsRepository
import com.example.smartnote.BuildConfig
import com.example.smartnote.data.storage.AttachmentStorage

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.create(appContext)
    val attachmentStorage = AttachmentStorage(appContext)
    val noteRepository = NoteRepository(database.noteDao(), database.attachmentDao(), attachmentStorage)
    val categoryRepository = CategoryRepository(database.categoryDao())
    val seeder = DatabaseSeeder(appContext, database)
    val tagRepository = TagRepository(database.tagDao())
    val searchRepository = SearchRepository(database.searchHistoryDao())
    val settingsRepository = SettingsRepository(appContext)
    val dataRepository = DataRepository(database, attachmentStorage)
    val aiRepository = AiRepository(BuildConfig.GEMINI_API_KEY)

}