package com.example.smartnote.ui.screens.editor

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.TagRepository
import com.example.smartnote.model.ChecklistEntry
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.example.smartnote.data.local.entity.NoteEntity
import com.example.smartnote.data.ai.AiRepository
import com.example.smartnote.data.ai.AiResult
import com.example.smartnote.data.local.entity.AttachmentEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.io.File

enum class SaveStatus { IDLE, SAVING, SAVED, ERROR }

/** Một mục checklist đang soạn; key chỉ để Compose phân biệt các dòng, không lưu vào DB. */
data class ChecklistDraft(val key: Long, val text: String, val done: Boolean)
class EditorViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    // Dữ liệu cho các sheet chọn
    val categories: StateFlow<List<CategoryWithCount>> =
        categoryRepository.observeWithCounts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tags: StateFlow<List<TagEntity>> =
        tagRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var title by mutableStateOf("")
        private set
    var content by mutableStateOf("")
        private set
    var categoryId by mutableStateOf<Long?>(null)
        private set
    var tagIds by mutableStateOf<Set<Long>>(emptySet())
        private set
    var noteColor by mutableStateOf<String?>(null)      // "#RRGGBB" hoặc null (không màu)
        private set
    var checklist by mutableStateOf<List<ChecklistDraft>>(emptyList())
        private set
    var uiState by mutableStateOf<UiState<Unit>>(UiState.Content(Unit))
        private set
    var saveStatus by mutableStateOf(SaveStatus.IDLE)
        private set
    var showLeaveDialog by mutableStateOf(false)
        private set

    // Ghi chú khóa: chưa mở khóa thì chưa nạp nội dung vào state
    var needsUnlock by mutableStateOf(false)
        private set
    var lockError by mutableStateOf<String?>(null)
        private set
    var lockWorking by mutableStateOf(false)
        private set

    private var noteId: Long? by mutableStateOf<Long?>(null)   // null = chưa có dòng trong DB
    private var started = false
    private var closing = false           // đã quyết định rời màn hình: không tự lưu nữa

    // Bản đã nằm trong DB, dùng để biết còn thay đổi chưa lưu hay không
    private var savedTitle = ""
    private var savedContent = ""
    private var savedCategoryId: Long? = null
    private var savedTagIds: Set<Long> = emptySet()
    private var savedNoteColor: String? = null
    private var savedChecklist: List<ChecklistEntry> = emptyList()
    private var nextKey = 0L
    private val saveMutex = Mutex()       // chỉ cho một lần lưu chạy tại một thời điểm
    private var debounceJob: Job? = null

    // Ảnh đính kèm: chỉ nạp khi màn đã sẵn sàng và (nếu khóa) đã mở khóa
    @OptIn(ExperimentalCoroutinesApi::class)
    val attachments: StateFlow<List<AttachmentEntity>> =
        snapshotFlow { if (uiState is UiState.Content && !needsUnlock) noteId else null }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id == null) flowOf(emptyList()) else noteRepository.observeAttachments(id)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Gọi một lần khi mở màn hình. id = null nghĩa là tạo ghi chú mới. */
    fun start(id: Long?) {
        if (started) return
        started = true
        noteId = id
        if (id == null) return
        uiState = UiState.Loading
        viewModelScope.launch {
            try {
                val note = noteRepository.getNote(id)
                if (note == null || note.deletedAt != null) {
                    uiState = UiState.Error("Không tìm thấy ghi chú này.")
                } else if (note.lockHash != null) {
                    // Chưa nạp gì cả: chờ người dùng nhập mật khẩu
                    needsUnlock = true
                } else {
                    applyNote(note, id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = UiState.Error("Không mở được ghi chú.")
            }
        }
    }

    fun onTitleChange(value: String) {
        if (value.length > 200) return          // giới hạn tiêu đề 200 ký tự
        title = value
        scheduleAutoSave()
    }

    fun onContentChange(value: String) {
        content = value
        scheduleAutoSave()
    }

    fun onCategorySelected(id: Long?) {
        categoryId = id
        scheduleAutoSave()
    }

    fun onTagsSelected(ids: Set<Long>) {
        tagIds = ids
        scheduleAutoSave()
    }

    fun onColorSelected(hex: String?) {
        noteColor = hex
        scheduleAutoSave()
    }

    // ---------- Checklist ----------

    fun addChecklistItem() {
        checklist = checklist + ChecklistDraft(nextKey++, "", false)   // mục trống: chưa cần lưu
    }

    fun onChecklistTextChange(key: Long, text: String) {
        if (text.length > 200) return
        checklist = checklist.map { if (it.key == key) it.copy(text = text) else it }
        scheduleAutoSave()
    }

    fun onChecklistToggle(key: Long) {
        checklist = checklist.map { if (it.key == key) it.copy(done = !it.done) else it }
        scheduleAutoSave()
    }

    fun removeChecklistItem(key: Long) {
        checklist = checklist.filter { it.key != key }
        scheduleAutoSave()
    }

    /** Bản chuẩn hóa để so sánh/lưu: bỏ mục trống, trim chữ. */
    private fun currentChecklist(): List<ChecklistEntry> =
        checklist.filter { it.text.isNotBlank() }.map { ChecklistEntry(it.text.trim(), it.done) }

    // ---------- Tự lưu ----------

    private fun scheduleAutoSave() {
        if (closing) return
        saveStatus = SaveStatus.IDLE
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(AUTO_SAVE_DELAY_MS)
            persist()
        }
    }

    /** Nạp dữ liệu ghi chú vào state và đánh dấu đây là bản đã lưu. */
    private suspend fun applyNote(note: NoteEntity, id: Long) {
        val loadedTagIds = noteRepository.getTagIds(id).toSet()
        val loadedChecklist = noteRepository.getChecklist(id)
        title = note.title
        content = note.content
        categoryId = note.categoryId
        tagIds = loadedTagIds
        noteColor = note.noteColor
        checklist = loadedChecklist.map { ChecklistDraft(nextKey++, it.content, it.isCompleted) }
        savedTitle = note.title.trim()
        savedContent = note.content
        savedCategoryId = note.categoryId
        savedTagIds = loadedTagIds
        savedNoteColor = note.noteColor
        savedChecklist = loadedChecklist.map { ChecklistEntry(it.content, it.isCompleted) }
        isLockedNote = note.lockHash != null
        needsUnlock = false
        uiState = UiState.Content(Unit)
    }

    /** Kiểm tra mật khẩu; đúng thì mới nạp nội dung. */
    fun unlock(password: String) {
        val id = noteId ?: return
        if (lockWorking || !needsUnlock) return
        lockError = null
        lockWorking = true
        viewModelScope.launch {
            try {
                if (noteRepository.verifyPassword(id, password)) {
                    val note = noteRepository.getNote(id)
                    if (note == null || note.deletedAt != null) {
                        needsUnlock = false
                        uiState = UiState.Error("Không tìm thấy ghi chú này.")
                    } else {
                        applyNote(note, id)
                    }
                } else {
                    lockError = "Sai mật khẩu."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lockError = "Không mở khóa được. Thử lại."
            } finally {
                lockWorking = false
            }
        }
    }

    /** Hủy hộp thoại mở khóa: rời màn hình, không lưu gì. */
    fun leaveWithoutUnlock(onLeave: () -> Unit) {
        closing = true
        debounceJob?.cancel()
        onLeave()
    }

    /** Lưu ngay (gọi khi app xuống nền). */
    fun flush() {
        if (closing) return
        debounceJob?.cancel()
        viewModelScope.launch { persist() }
    }

    /** Chạm vào dòng "Lưu lỗi" để thử lại. */
    fun retrySave() {
        viewModelScope.launch { persist() }
    }

    private fun hasUnsavedChanges(): Boolean {
        val ck = currentChecklist()
        // Ghi chú mới mà chưa có chữ (kể cả checklist) thì không có gì để lưu
        if (noteId == null && title.isBlank() && content.isBlank() && ck.isEmpty()) return false
        return title.trim() != savedTitle ||
                content != savedContent ||
                categoryId != savedCategoryId ||
                tagIds != savedTagIds ||
                noteColor != savedNoteColor ||
                ck != savedChecklist
    }

    /** Ghi vào DB nếu có thay đổi. Trả về true nếu thành công hoặc không có gì để lưu. */
    private suspend fun persist(allowEmpty: Boolean = false): Boolean = withContext(NonCancellable) {        saveMutex.withLock {
            if (needsUnlock) return@withLock true   // ghi chú khóa chưa mở: state còn trống, tuyệt đối không ghi
            val t = title.trim()
            val c = content
            val cat = categoryId
            val tg = tagIds
            val col = noteColor
            val ck = currentChecklist()
        val unchanged = t == savedTitle && c == savedContent &&
                cat == savedCategoryId && tg == savedTagIds && col == savedNoteColor &&
                ck == savedChecklist
        val id = noteId
        val forceCreate = allowEmpty && id == null
        if (unchanged && !forceCreate) return@withLock true
        if (id == null && t.isBlank() && c.isBlank() && ck.isEmpty() && !forceCreate) return@withLock true

            saveStatus = SaveStatus.SAVING
            try {
                if (id == null) {
                    noteId = noteRepository.createNote(t, c, cat, col, tg, ck)
                } else {
                    noteRepository.updateNote(id, t, c, cat, col, tg, ck)
                }
                savedTitle = t
                savedContent = c
                savedCategoryId = cat
                savedTagIds = tg
                savedNoteColor = col
                savedChecklist = ck
                // Nếu trong lúc lưu người dùng lại sửa tiếp thì chưa gọi là "Đã lưu"
                val stillSame = title.trim() == t && content == c &&
                        categoryId == cat && tagIds == tg && noteColor == col &&
                        currentChecklist() == ck
                saveStatus = if (stillSame) SaveStatus.SAVED else SaveStatus.IDLE
                true
            } catch (e: Exception) {
                saveStatus = SaveStatus.ERROR
                false
            }
        }
    }

    // ---------- AI (GĐ7c) ----------

    var isLockedNote by mutableStateOf(false)
        private set
    var aiState by mutableStateOf<EditorAiState>(EditorAiState.Idle)
        private set
    var aiNotice by mutableStateOf<String?>(null)
        private set
    private var aiJob: Job? = null

    /** Gợi ý thẻ: không cần id, chỉ cần ghi chú không khóa và đủ 20 ký tự. */
    val canSuggestTags: Boolean
        get() = !isLockedNote && !needsUnlock &&
                aiState == EditorAiState.Idle && content.trim().length >= 20

    /** Tóm tắt ghi thẳng DB theo id nên cần ghi chú đã được tạo. */
    val canSummarize: Boolean
        get() = canSuggestTags && noteId != null

    fun requestSummary() {
        if (!canSummarize) return
        aiState = EditorAiState.Confirm(AiKind.SUMMARY)
    }

    fun requestTags() {
        if (!canSuggestTags) return
        aiState = EditorAiState.Confirm(AiKind.TAGS)
    }

    /** Người dùng bấm "Gửi" ở hộp xác nhận. */
    fun confirmAi() {
        val kind = (aiState as? EditorAiState.Confirm)?.kind ?: return
        if (isLockedNote || needsUnlock) {            // không bao giờ gửi ghi chú khóa
            aiState = EditorAiState.Idle
            return
        }
        aiState = EditorAiState.Loading(kind)
        val t = title.trim()
        val c = content
        val existing = tags.value.map { it.name }.take(50)
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            try {
                when (kind) {
                    AiKind.SUMMARY -> {
                        val r = aiRepository.summarize(t, c)
                        ensureActive()
                        aiState = when (r) {
                            is AiResult.Success -> EditorAiState.SummaryPreview(r.value)
                            is AiResult.Failure -> EditorAiState.Failed(kind, r.message)
                        }
                    }
                    AiKind.TAGS -> {
                        val r = aiRepository.suggestTags(t, c, existing)
                        ensureActive()
                        aiState = when (r) {
                            is AiResult.Success ->
                                if (r.value.isEmpty()) EditorAiState.Failed(kind, "AI chưa gợi ý được thẻ nào.")
                                else EditorAiState.TagsPreview(r.value)
                            is AiResult.Failure -> EditorAiState.Failed(kind, r.message)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiState = EditorAiState.Failed(kind, "Có lỗi xảy ra. Thử lại.")
            }
        }
    }

    /** Hủy hộp xác nhận, hủy khi đang chờ, hoặc đóng xem trước: không đổi gì. */
    fun dismissAi() {
        aiJob?.cancel()
        aiState = EditorAiState.Idle
    }

    /** "Thử lại" ở hộp lỗi: quay về hộp xác nhận. */
    fun retryAi() {
        val kind = (aiState as? EditorAiState.Failed)?.kind ?: return
        aiState = EditorAiState.Confirm(kind)
    }

    fun saveSummary(text: String) {
        val id = noteId ?: return
        if (isLockedNote) return
        aiState = EditorAiState.Idle
        viewModelScope.launch {
            try {
                noteRepository.setSummary(id, text)
                aiNotice = "Đã lưu tóm tắt."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiState = EditorAiState.Failed(AiKind.SUMMARY, "Không lưu được tóm tắt.")
            }
        }
    }

    /** Thẻ trùng tên thì dùng lại, chưa có thì tạo; rồi thêm vào nháp, lưu bằng tự lưu. */
    fun applyTags(names: List<String>) {
        aiState = EditorAiState.Idle
        viewModelScope.launch {
            try {
                val ids = names.mapNotNull { tagRepository.findOrCreateId(it) }
                if (ids.isNotEmpty()) {
                    tagIds = tagIds + ids
                    scheduleAutoSave()
                    aiNotice = "Đã thêm ${ids.size} thẻ."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiState = EditorAiState.Failed(AiKind.TAGS, "Không thêm được thẻ.")
            }
        }
    }

    fun consumeAiNotice() {
        aiNotice = null
    }

    // ---------- Ảnh đính kèm (8b) ----------

    /** Cần ghi chú đã có id (ghi chú mới phải chờ tự lưu) và đã mở khóa nếu có khóa. */
    val canAddAttachment: Boolean
        get() = noteId != null && !needsUnlock && uiState is UiState.Content

    fun attachmentFile(a: AttachmentEntity): File = noteRepository.attachmentFile(a)

    fun addAttachment(uri: Uri) {
        val id = noteId ?: return
        if (needsUnlock) return
        viewModelScope.launch {
            val error = try {
                noteRepository.addAttachment(id, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Không thêm được ảnh."
            }
            aiNotice = error ?: "Đã thêm ảnh."
        }
    }

    fun removeAttachment(id: Long) {
        viewModelScope.launch {
            try {
                noteRepository.removeAttachment(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiNotice = "Không xóa được ảnh."
            }
        }
    }

    /** Bấm nút ảnh: nếu ghi chú mới chưa có id thì tạo ngay (kể cả chưa có chữ), rồi mở Photo Picker. */
    fun prepareAddImage(onReady: () -> Unit) {
        if (needsUnlock || uiState !is UiState.Content) return
        viewModelScope.launch {
            if (noteId == null) {
                debounceJob?.cancel()
                persist(allowEmpty = true)
            }
            if (noteId != null) {
                onReady()
            } else {
                aiNotice = "Không lưu được ghi chú để thêm ảnh. Thử lại."
            }
        }
    }

    // ---------- Rời màn hình ----------
    /** Back (mũi tên hoặc nút hệ thống). Chỉ hiện Leave dialog khi còn thay đổi chưa lưu. */
    fun onBackRequested(onLeave: () -> Unit) {
        if (closing) return
        debounceJob?.cancel()
        viewModelScope.launch {
            saveMutex.withLock { }
            if (hasUnsavedChanges()) {
                showLeaveDialog = true
            } else {
                closing = true
                onLeave()
            }
        }
    }

    /** Nút "Lưu" trên thanh tiêu đề và nút "Lưu và thoát" trong dialog. */
    fun saveAndExit(onLeave: () -> Unit) {
        if (closing) return
        debounceJob?.cancel()
        viewModelScope.launch {
            showLeaveDialog = false
            if (persist()) {
                closing = true
                onLeave()
            }
            // Nếu lưu lỗi: ở lại màn hình, dòng trạng thái hiện "Lưu lỗi"
        }
    }

    fun discardAndExit(onLeave: () -> Unit) {
        if (closing) return
        closing = true
        debounceJob?.cancel()
        showLeaveDialog = false
        onLeave()
    }

    fun continueEditing() {
        showLeaveDialog = false
    }

    private companion object {
        const val AUTO_SAVE_DELAY_MS = 10000L
    }
}