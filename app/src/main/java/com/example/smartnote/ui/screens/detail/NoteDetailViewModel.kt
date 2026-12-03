package com.example.smartnote.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.ChecklistItemEntity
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import  com.example.smartnote.ui.components.LockMode

/** Ghi chú + tên danh mục + tên các thẻ + checklist, gom sẵn để màn hình chỉ việc vẽ. */
data class NoteDetail(
    val note: NoteEntity,
    val categoryName: String?,
    val tags: List<String>,
    val checklist: List<ChecklistItemEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDetailViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val noteId = MutableStateFlow<Long?>(null)

    // Trạng thái mở khóa của RIÊNG màn này, nằm trong bộ nhớ: rời màn (ViewModel bị hủy) thì khóa lại
    var isUnlocked by mutableStateOf(false)
        private set
    var lockError by mutableStateOf<String?>(null)
        private set
    var lockWorking by mutableStateOf(false)
        private set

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
                    categoryRepository.observeWithCounts(),   // đợi dữ liệu thật, tránh nháy "Chưa phân loại"
                    noteRepository.observeChecklist(id)
                ) { note, tags, cats, checklist -> buildState(note, tags, cats, checklist) }
            }
            .catch { emit(UiState.Error("Không mở được ghi chú.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Gọi một lần khi mở màn hình. */
    fun start(id: Long) {
        if (noteId.value != id) noteId.value = id
    }

    /** Kiểm tra mật khẩu rồi mở khóa màn này. Sai thì đặt lockError để dialog hiện thông báo. */
    fun unlock(password: String) {
        val id = noteId.value ?: return
        if (lockWorking) return
        lockError = null
        lockWorking = true
        viewModelScope.launch {
            val ok = try {
                noteRepository.verifyPassword(id, password)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            lockWorking = false
            if (ok) isUnlocked = true else lockError = "Sai mật khẩu."
        }
    }

    fun clearLockError() { lockError = null }

    /**
     * SET dùng newPassword; CHANGE dùng cả hai; REMOVE dùng current.
     * SET/CHANGE thành công -> giữ trạng thái đã mở khóa để không hỏi lại ngay.
     */
    fun submitLock(
        note: NoteEntity,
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
                    LockMode.SET -> {
                        isUnlocked = true   // đặt trước để Flow phát lockHash mới không làm nháy hộp thoại mở khóa
                        noteRepository.lockNote(note.id, newPassword)
                        true
                    }
                    LockMode.CHANGE -> {
                        val r = noteRepository.changeLockPassword(note.id, current, newPassword)
                        if (r) isUnlocked = true
                        r
                    }
                    LockMode.REMOVE -> noteRepository.removeLock(note.id, current)
                    LockMode.UNLOCK -> false   // đã có hàm unlock() riêng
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

    private fun buildState(
        note: NoteEntity?,
        tags: List<TagEntity>,
        categories: List<CategoryWithCount>,
        checklist: List<ChecklistItemEntity>
    ): UiState<NoteDetail> = when {
        note == null -> UiState.Error("Không tìm thấy ghi chú này.")
        // Vừa chuyển vào thùng rác: để trống (màn hình đang quay về), không nháy thông báo lỗi
        note.deletedAt != null -> UiState.Empty()
        else -> UiState.Content(
            NoteDetail(
                note = note,
                categoryName = categories.firstOrNull { it.id == note.categoryId }?.name,
                tags = tags.map { it.name },
                checklist = checklist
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

    /** Tick/bỏ tick một mục checklist. Cố ý không đổi updated_at. */
    fun toggleChecklistItem(item: ChecklistItemEntity) = viewModelScope.launch {
        noteRepository.setChecklistItemDone(item.id, !item.isCompleted)
    }

    /** Chuyển vào thùng rác xong thì gọi onDone (quay về màn trước). */
    fun moveToTrash(note: NoteEntity, onDone: () -> Unit) = viewModelScope.launch {
        noteRepository.moveToTrash(note.id)
        onDone()
    }
}