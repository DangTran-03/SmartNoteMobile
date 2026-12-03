package com.example.smartnote.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.NoteEntity
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ghi chú + tên danh mục + tên các thẻ, gom sẵn để màn hình chỉ việc vẽ. */
data class NoteDetail(
    val note: NoteEntity,
    val categoryName: String?,
    val tags: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDetailViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val noteId = MutableStateFlow<Long?>(null)

    /** Danh sách danh mục cho sheet "Đổi danh mục". */
    val categories: StateFlow<List<CategoryWithCount>> =
        categoryRepository.observeWithCounts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<UiState<NoteDetail>> =
        noteId
            .filterNotNull()
            .flatMapLatest { id ->
                combine(
                    noteRepository.observeNote(id),
                    noteRepository.observeTags(id),
                    categoryRepository.observeWithCounts()    // đợi dữ liệu thật, tránh nháy "Chưa phân loại"
                ) { note, tags, cats -> buildState(note, tags, cats) }
            }
            .catch { emit(UiState.Error("Không mở được ghi chú.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Gọi một lần khi mở màn hình. */
    fun start(id: Long) {
        if (noteId.value != id) noteId.value = id
    }

    private fun buildState(
        note: NoteEntity?,
        tags: List<TagEntity>,
        categories: List<CategoryWithCount>
    ): UiState<NoteDetail> = when {
        note == null -> UiState.Error("Không tìm thấy ghi chú này.")
        // Vừa chuyển vào thùng rác: để trống (màn hình đang quay về), không nháy thông báo lỗi
        note.deletedAt != null -> UiState.Empty()
        else -> UiState.Content(
            NoteDetail(
                note = note,
                categoryName = categories.firstOrNull { it.id == note.categoryId }?.name,
                tags = tags.map { it.name }
            )
        )
    }

    // ----- Hành động (không đổi updated_at, giống ở danh sách) -----
    fun toggleFavorite(note: NoteEntity) = viewModelScope.launch {
        noteRepository.setFavorite(note.id, !note.isFavorite)
    }

    fun togglePinned(note: NoteEntity) = viewModelScope.launch {
        noteRepository.setPinned(note.id, !note.isPinned)
    }

    fun toggleArchived(note: NoteEntity) = viewModelScope.launch {
        noteRepository.setArchived(note.id, !note.isArchived)
    }

    fun changeCategory(note: NoteEntity, categoryId: Long?) = viewModelScope.launch {
        noteRepository.setCategory(note.id, categoryId)
    }

    /** Chuyển vào thùng rác xong thì gọi onDone (quay về màn trước). */
    fun moveToTrash(note: NoteEntity, onDone: () -> Unit) = viewModelScope.launch {
        noteRepository.moveToTrash(note.id)
        onDone()
    }
}