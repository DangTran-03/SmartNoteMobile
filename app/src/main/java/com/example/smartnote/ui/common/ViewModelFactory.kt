package com.example.smartnote.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.smartnote.di.AppContainer
import com.example.smartnote.ui.screens.allnotes.AllNotesViewModel
import com.example.smartnote.ui.screens.categories.CategoriesViewModel
import com.example.smartnote.ui.screens.dashboard.DashboardViewModel
import com.example.smartnote.ui.screens.detail.NoteDetailViewModel
import com.example.smartnote.ui.screens.editor.EditorViewModel
import com.example.smartnote.ui.screens.search.SearchViewModel
import com.example.smartnote.ui.screens.settings.SettingsViewModel
import com.example.smartnote.ui.screens.trash.TrashViewModel

class ViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AllNotesViewModel::class.java) ->
            AllNotesViewModel(
                container.noteRepository,
                container.categoryRepository,
                container.tagRepository,
                container.settingsRepository
            ) as T

        modelClass.isAssignableFrom(TrashViewModel::class.java) ->
            TrashViewModel(container.noteRepository) as T

        modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
            DashboardViewModel(container.noteRepository, container.categoryRepository) as T

        modelClass.isAssignableFrom(EditorViewModel::class.java) ->
            EditorViewModel(
                container.noteRepository,
                container.categoryRepository,
                container.tagRepository,
                container.aiRepository
            ) as T

        modelClass.isAssignableFrom(NoteDetailViewModel::class.java) ->
            NoteDetailViewModel(
                container.noteRepository,
                container.categoryRepository,
                container.aiRepository
            ) as T

        modelClass.isAssignableFrom(SearchViewModel::class.java) ->
            SearchViewModel(container.noteRepository, container.searchRepository) as T

        modelClass.isAssignableFrom(CategoriesViewModel::class.java) ->
            CategoriesViewModel(container.categoryRepository, container.tagRepository) as T

        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(container.settingsRepository, container.dataRepository) as T

        else -> throw IllegalArgumentException("Chưa đăng ký ViewModel: ${modelClass.name}")
    }
}