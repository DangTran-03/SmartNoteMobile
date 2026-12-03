package com.example.smartnote.di

import android.content.Context
import com.example.smartnote.data.local.AppDatabase
import com.example.smartnote.data.local.DatabaseSeeder
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.TagRepository
import com.example.smartnote.data.repository.SearchRepository
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.create(appContext)

    val noteRepository = NoteRepository(database.noteDao())
    val categoryRepository = CategoryRepository(database.categoryDao())
    val seeder = DatabaseSeeder(appContext, database)

    val tagRepository = TagRepository(database.tagDao())

    val searchRepository = SearchRepository(database.searchHistoryDao())

}