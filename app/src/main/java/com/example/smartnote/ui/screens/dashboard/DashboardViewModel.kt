package com.example.smartnote.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.model.*
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class DashboardData(
    val counts: NoteCounts,
    val categories: List<CategoryWithCount>,
    val recent: List<NoteListItem>
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val noteRepository: NoteRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<UiState<DashboardData>> = retryTrigger
        .flatMapLatest { load() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() { retryTrigger.value++ }

    private fun load(): Flow<UiState<DashboardData>> = combine(
        noteRepository.observeCounts(),
        categoryRepository.observeWithCounts(),
        noteRepository.observeNotes(NoteQuery(scope = NoteScope.ALL, limit = 5))
    ) { counts, categories, recent ->
        val state: UiState<DashboardData> =
            if (counts.isEverythingEmpty) UiState.Empty()
            else UiState.Content(DashboardData(counts, categories, recent))
        state
    }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.message ?: "Đã có lỗi khi đọc dữ liệu")) }
}