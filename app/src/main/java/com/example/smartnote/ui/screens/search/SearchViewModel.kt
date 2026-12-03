package com.example.smartnote.ui.screens.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.SearchHistoryEntity
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.SearchRepository
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.model.NoteQuery
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    noteRepository: NoteRepository,
    private val searchRepository: SearchRepository
) : ViewModel() {

    var query by mutableStateOf("")
        private set
    private val queryFlow = MutableStateFlow("")

    val history: StateFlow<List<SearchHistoryEntity>> = searchRepository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<UiState<List<NoteListItem>>> = queryFlow
        .debounce(300)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isEmpty()) {
                flowOf<UiState<List<NoteListItem>>>(UiState.Empty())
            } else {
                noteRepository.observeNotes(NoteQuery(search = q))
                    .map<List<NoteListItem>, UiState<List<NoteListItem>>> { list ->
                        if (list.isEmpty()) UiState.Empty(isFiltered = true) else UiState.Content(list)
                    }
                    .onStart { emit(UiState.Loading) }
                    .catch { emit(UiState.Error(it.message ?: "Đã có lỗi xảy ra")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Empty())

    fun onQueryChange(value: String) {
        if (value.length > 100) return
        query = value
        queryFlow.value = value
    }

    fun clearQuery() = onQueryChange("")

    /** Bấm tìm trên bàn phím hoặc bấm một kết quả: ghi lịch sử. */
    fun recordCurrent() {
        val q = query
        viewModelScope.launch { searchRepository.record(q) }
    }

    fun pickHistory(text: String) {
        onQueryChange(text)
        viewModelScope.launch { searchRepository.record(text) }
    }

    fun deleteHistory(id: Long) = viewModelScope.launch { searchRepository.delete(id) }

    fun clearHistory() = viewModelScope.launch { searchRepository.clear() }
}