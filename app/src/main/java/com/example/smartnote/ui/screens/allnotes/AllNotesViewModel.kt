package com.example.smartnote.ui.screens.allnotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.TagRepository
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.model.NoteQuery
import com.example.smartnote.model.NoteScope
import com.example.smartnote.model.SortOption
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.smartnote.ui.components.LockMode
import kotlin.coroutines.cancellation.CancellationException
import com.example.smartnote.data.repository.SettingsRepository
enum class ViewMode { LIST, GRID }

/** Sự kiện "vừa chuyển vào thùng rác" để màn hình hiện Snackbar Hoàn tác. */
data class TrashEvent(val noteId: Long, val message: String)

@OptIn(ExperimentalCoroutinesApi::class)
class AllNotesViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository,
    tagRepository: TagRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _scope = MutableStateFlow(NoteScope.ALL)
    val scope: StateFlow<NoteScope> = _scope.asStateFlow()

    private val _sort = MutableStateFlow(SortOption())
    val sort: StateFlow<SortOption> = _sort.asStateFlow()

    /** Lấy từ DataStore (nguồn duy nhất), mặc định LIST cho tới khi đọc xong. */
    val viewMode: StateFlow<ViewMode> = settingsRepository.gridView
        .map { grid -> if (grid) ViewMode.GRID else ViewMode.LIST }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ViewMode.LIST)

    private val retryTrigger = MutableStateFlow(0)

    // ----- Bộ lọc (danh mục chọn 1 + thẻ khớp bất kỳ) -----
    private val _categoryId = MutableStateFlow<Long?>(null)
    val categoryId: StateFlow<Long?> = _categoryId.asStateFlow()

    private val _tagIds = MutableStateFlow<Set<Long>>(emptySet())
    val tagIds: StateFlow<Set<Long>> = _tagIds.asStateFlow()

    /** Dữ liệu để vẽ FilterSheet. */
    val categories: StateFlow<List<CategoryWithCount>> = categoryRepository.observeWithCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tags: StateFlow<List<TagEntity>> = tagRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<TrashEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<TrashEvent> = _events.asSharedFlow()

    val uiState: StateFlow<UiState<List<NoteListItem>>> =
        combine(_scope, _sort, _categoryId, _tagIds, retryTrigger) { scope, sort, cat, tags, _ ->
            NoteQuery(scope = scope, categoryId = cat, sort = sort, tagIds = tags)
        }
            .flatMapLatest { query ->
                val filtered = query.categoryId != null || query.tagIds.isNotEmpty()
                noteRepository
                    .observeNotes(query)
                    .map<List<NoteListItem>, UiState<List<NoteListItem>>> { list ->
                        if (list.isEmpty()) UiState.Empty(isFiltered = filtered)
                        else UiState.Content(list)
                    }
                    .onStart { emit(UiState.Loading) }
                    .catch { emit(UiState.Error(it.message ?: "Đã có lỗi xảy ra")) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Nhận chuỗi từ route; giá trị lạ hoặc TRASH (có màn riêng) thì quay về ALL. */
    fun setScope(name: String?) {
        val parsed = runCatching { NoteScope.valueOf(name ?: "ALL") }.getOrDefault(NoteScope.ALL)
        val newScope = if (parsed == NoteScope.TRASH) NoteScope.ALL else parsed
        if (newScope != _scope.value) clearFilters()   // đổi scope thật sự thì bỏ bộ lọc cũ
        _scope.value = newScope
    }

    fun setSort(option: SortOption) { _sort.value = option }

    fun toggleViewMode() {
        viewModelScope.launch {
            settingsRepository.setGridView(viewMode.value == ViewMode.LIST)
        }
    }

    fun retry() { retryTrigger.value += 1 }

    fun applyFilters(categoryId: Long?, tagIds: Set<Long>) {
        _categoryId.value = categoryId
        _tagIds.value = tagIds
    }

    fun clearFilters() {
        _categoryId.value = null
        _tagIds.value = emptySet()
    }

    // ----- Khóa ghi chú (4e-2b) -----
    var lockError by mutableStateOf<String?>(null)
        private set
    var lockWorking by mutableStateOf(false)
        private set

    fun clearLockError() { lockError = null }

    /**
     * SET dùng newPassword; CHANGE dùng cả hai; REMOVE dùng current.
     * Thành công -> gọi onSuccess (màn hình đóng dialog). Sai mật khẩu -> lockError.
     */
    fun submitLock(
        note: NoteListItem,
        mode: LockMode,
        current: String,
        newPassword: String,
        onSuccess: () -> Unit
    ) {
        if (lockWorking) return
        lockWorking = true
        lockError = null
        viewModelScope.launch {
            try {
                val ok = when (mode) {
                    LockMode.SET -> { noteRepository.lockNote(note.id, newPassword); true }
                    LockMode.CHANGE -> noteRepository.changeLockPassword(note.id, current, newPassword)
                    LockMode.REMOVE -> noteRepository.removeLock(note.id, current)
                    LockMode.UNLOCK -> false   // không dùng ở danh sách
                }
                if (ok) onSuccess() else lockError = "Sai mật khẩu."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lockError = e.message ?: "Không thực hiện được. Thử lại."
            } finally {
                lockWorking = false
            }
        }
    }

    // ----- Note actions -----
    fun togglePinned(note: NoteListItem) = viewModelScope.launch {
        noteRepository.setPinned(note.id, !note.isPinned)
    }

    fun toggleFavorite(note: NoteListItem) = viewModelScope.launch {
        noteRepository.setFavorite(note.id, !note.isFavorite)
    }

    /** Đổi danh mục từ menu ⋯ (không đổi updated_at). categoryId = null nghĩa là bỏ danh mục. */
    fun changeCategory(note: NoteListItem, categoryId: Long?) = viewModelScope.launch {
        noteRepository.setCategory(note.id, categoryId)
    }

    /** Đang xem mục Lưu trữ thì bỏ lưu trữ, ngược lại thì lưu trữ. */
    fun toggleArchived(note: NoteListItem) = viewModelScope.launch {
        noteRepository.setArchived(note.id, _scope.value != NoteScope.ARCHIVED)
    }

    fun moveToTrash(note: NoteListItem) = viewModelScope.launch {
        noteRepository.moveToTrash(note.id)
        _events.emit(TrashEvent(note.id, "Đã chuyển vào thùng rác"))
    }

    fun undoTrash(noteId: Long) = viewModelScope.launch {
        noteRepository.restore(noteId)
    }
}