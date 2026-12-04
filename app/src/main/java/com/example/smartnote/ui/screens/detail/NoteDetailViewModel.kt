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
import com.example.smartnote.data.ai.AiRepository
import com.example.smartnote.data.ai.AiResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import androidx.compose.runtime.snapshotFlow
import com.example.smartnote.data.local.entity.AttachmentEntity
import java.io.File

/** Ghi chú + tên danh mục + tên các thẻ + checklist, gom sẵn để màn hình chỉ việc vẽ. */
data class NoteDetail(
    val note: NoteEntity,
    val categoryName: String?,
    val tags: List<String>,
    val checklist: List<ChecklistItemEntity>
)

/** Trạng thái luồng tạo tóm tắt bằng AI ở màn Chi tiết. */
sealed interface SummaryAiState {
    data object Idle : SummaryAiState
    data object Loading : SummaryAiState
    data class Preview(val text: String) : SummaryAiState
    data class Failed(val message: String) : SummaryAiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDetailViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository,
    private val aiRepository: AiRepository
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

    /** Ảnh chỉ được nạp khi ghi chú không khóa, hoặc đã mở khóa ở màn này. */
    val attachments: StateFlow<List<AttachmentEntity>> =
        noteId
            .filterNotNull()
            .flatMapLatest { id ->
                combine(
                    noteRepository.observeNote(id),
                    noteRepository.observeAttachments(id),
                    snapshotFlow { isUnlocked }
                ) { note, list, unlocked ->
                    if (note == null || note.deletedAt != null || (note.lockHash != null && !unlocked)) emptyList()
                    else list
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun attachmentFile(a: AttachmentEntity): File = noteRepository.attachmentFile(a)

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

    // ----- Tóm tắt AI (7b) -----
    var summaryAi by mutableStateOf<SummaryAiState>(SummaryAiState.Idle)
        private set
    private var summaryJob: Job? = null

    /** Gọi AI tạo tóm tắt. Chỉ được gọi sau khi người dùng đã bấm "Gửi" ở hộp xác nhận. */
    fun generateSummary(note: NoteEntity) {
        if (note.lockHash != null) {   // KHÔNG BAO GIỜ gửi ghi chú đã khóa
            summaryAi = SummaryAiState.Failed("Không dùng AI cho ghi chú đã khóa.")
            return
        }
        if (summaryAi is SummaryAiState.Loading) return
        summaryAi = SummaryAiState.Loading
        summaryJob = viewModelScope.launch {
            val result = aiRepository.summarize(note.title, note.content)
            ensureActive()   // đã hủy thì không hiện kết quả muộn
            summaryAi = when (result) {
                is AiResult.Success -> SummaryAiState.Preview(result.value)
                is AiResult.Failure -> SummaryAiState.Failed(result.message)
            }
        }
    }

    /** Hủy khi đang chờ AI. */
    fun cancelSummary() {
        summaryJob?.cancel()
        summaryAi = SummaryAiState.Idle
    }

    /** Đóng bản xem trước hoặc thông báo lỗi. */
    fun dismissSummary() { summaryAi = SummaryAiState.Idle }

    /** Người dùng đã xác nhận bản xem trước. Không đổi updated_at. */
    fun saveSummary(noteId: Long, text: String) {
        summaryAi = SummaryAiState.Idle
        viewModelScope.launch { noteRepository.setSummary(noteId, text) }
    }

    fun clearSummary(note: NoteEntity) {
        viewModelScope.launch { noteRepository.setSummary(note.id, null) }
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