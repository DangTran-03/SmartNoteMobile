package com.example.smartnote.ui.screens.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.model.NoteQuery
import com.example.smartnote.model.NoteScope
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    /** Thông báo ngắn (khôi phục / xóa vĩnh viễn / dọn sạch) để màn hình hiện Snackbar. */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<UiState<List<NoteListItem>>> =
        retryTrigger
            .flatMapLatest {
                noteRepository
                    .observeNotes(NoteQuery(scope = NoteScope.TRASH))
                    .map<List<NoteListItem>, UiState<List<NoteListItem>>> { list ->
                        if (list.isEmpty()) UiState.Empty(isFiltered = false)
                        else UiState.Content(list)
                    }
                    .onStart { emit(UiState.Loading) }
                    .catch { emit(UiState.Error(it.message ?: "Đã có lỗi xảy ra")) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() { retryTrigger.value += 1 }

    fun restore(note: NoteListItem) = viewModelScope.launch {
        noteRepository.restore(note.id)
        _messages.emit("Đã khôi phục ghi chú")
    }

    fun deleteForever(note: NoteListItem) = viewModelScope.launch {
        noteRepository.deleteForever(note.id)
        _messages.emit("Đã xóa vĩnh viễn")
    }

    fun emptyTrash() = viewModelScope.launch {
        noteRepository.emptyTrash()
        _messages.emit("Đã dọn sạch thùng rác")
    }
}