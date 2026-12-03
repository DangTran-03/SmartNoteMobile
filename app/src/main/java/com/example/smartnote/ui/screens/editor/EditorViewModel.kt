package com.example.smartnote.ui.screens.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.NoteRepository
import com.example.smartnote.data.repository.TagRepository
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

enum class SaveStatus { IDLE, SAVING, SAVED, ERROR }

class EditorViewModel(
    private val noteRepository: NoteRepository,
    categoryRepository: CategoryRepository,
    tagRepository: TagRepository
) : ViewModel() {

    // Dữ liệu cho hai sheet chọn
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
    var uiState by mutableStateOf<UiState<Unit>>(UiState.Content(Unit))
        private set
    var saveStatus by mutableStateOf(SaveStatus.IDLE)
        private set
    var showLeaveDialog by mutableStateOf(false)
        private set

    private var noteId: Long? = null      // null = chưa có dòng trong DB
    private var started = false
    private var closing = false           // đã quyết định rời màn hình: không tự lưu nữa

    // Bản đã nằm trong DB, dùng để biết còn thay đổi chưa lưu hay không
    private var savedTitle = ""
    private var savedContent = ""
    private var savedCategoryId: Long? = null
    private var savedTagIds: Set<Long> = emptySet()

    private val saveMutex = Mutex()       // chỉ cho một lần lưu chạy tại một thời điểm
    private var debounceJob: Job? = null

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
                } else {
                    val loadedTagIds = noteRepository.getTagIds(id).toSet()
                    title = note.title
                    content = note.content
                    categoryId = note.categoryId
                    tagIds = loadedTagIds
                    savedTitle = note.title.trim()
                    savedContent = note.content
                    savedCategoryId = note.categoryId
                    savedTagIds = loadedTagIds
                    uiState = UiState.Content(Unit)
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
        // Ghi chú mới mà chưa có chữ thì không có gì để lưu
        if (noteId == null && title.isBlank() && content.isBlank()) return false
        return title.trim() != savedTitle ||
                content != savedContent ||
                categoryId != savedCategoryId ||
                tagIds != savedTagIds
    }

    /** Ghi vào DB nếu có thay đổi. Trả về true nếu thành công hoặc không có gì để lưu. */
    private suspend fun persist(): Boolean = withContext(NonCancellable) {
        saveMutex.withLock {
            val t = title.trim()
            val c = content
            val cat = categoryId
            val tg = tagIds
            val unchanged = t == savedTitle && c == savedContent &&
                    cat == savedCategoryId && tg == savedTagIds
            if (unchanged) return@withLock true
            val id = noteId
            if (id == null && t.isBlank() && c.isBlank()) return@withLock true

            saveStatus = SaveStatus.SAVING
            try {
                if (id == null) {
                    noteId = noteRepository.createNote(t, c, cat, tg)
                } else {
                    noteRepository.updateNote(id, t, c, cat, tg)
                }
                savedTitle = t
                savedContent = c
                savedCategoryId = cat
                savedTagIds = tg
                // Nếu trong lúc lưu người dùng lại sửa tiếp thì chưa gọi là "Đã lưu"
                val stillSame = title.trim() == t && content == c &&
                        categoryId == cat && tagIds == tg
                saveStatus = if (stillSame) SaveStatus.SAVED else SaveStatus.IDLE
                true
            } catch (e: Exception) {
                saveStatus = SaveStatus.ERROR
                false
            }
        }
    }

    // ---------- Rời màn hình ----------

    /** Back (mũi tên hoặc nút hệ thống). Chỉ hiện Leave dialog khi còn thay đổi chưa lưu. */
    fun onBackRequested(onLeave: () -> Unit) {
        if (closing) return
        debounceJob?.cancel()
        viewModelScope.launch {
            saveMutex.withLock { }                 // chờ lần lưu đang chạy (nếu có) xong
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
        const val AUTO_SAVE_DELAY_MS = 1200L
    }
}