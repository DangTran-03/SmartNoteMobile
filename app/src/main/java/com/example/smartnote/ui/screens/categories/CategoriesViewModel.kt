package com.example.smartnote.ui.screens.categories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.local.relation.TagWithCount
import com.example.smartnote.data.repository.CategoryRepository
import com.example.smartnote.data.repository.TagRepository
import com.example.smartnote.ui.common.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class ManageData(
    val categories: List<CategoryWithCount>,
    val tags: List<TagWithCount>
)

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<UiState<ManageData>> = retryTrigger
        .flatMapLatest {
            combine(
                categoryRepository.observeWithCounts(),
                tagRepository.observeWithCounts()
            ) { cats, tags ->
                val s: UiState<ManageData> = UiState.Content(ManageData(cats, tags))
                s
            }
                .onStart { emit(UiState.Loading) }
                .catch { emit(UiState.Error(it.message ?: "Đã có lỗi xảy ra")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() { retryTrigger.value += 1 }

    // ----- Dialog nhập tên -----
    var formError by mutableStateOf<String?>(null)
        private set
    var working by mutableStateOf(false)
        private set

    fun clearError() { formError = null }

    /** id = null là tạo mới. Thành công thì gọi onSuccess (màn hình đóng dialog). */
    fun submitCategory(id: Long?, name: String, color: String, onSuccess: () -> Unit) =
        submit(onSuccess) {
            if (id == null) categoryRepository.create(name, color)
            else categoryRepository.update(id, name, color)
        }

    fun submitTag(id: Long?, name: String, onSuccess: () -> Unit) =
        submit(onSuccess) {
            if (id == null) tagRepository.create(name) else tagRepository.rename(id, name)
        }

    private fun submit(onSuccess: () -> Unit, block: suspend () -> String?) {
        if (working) return
        working = true
        formError = null
        viewModelScope.launch {
            try {
                val error = block()
                if (error == null) onSuccess() else formError = error
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                formError = "Không lưu được. Thử lại."
            } finally {
                working = false
            }
        }
    }

    // ----- Xóa -----
    fun deleteCategory(id: Long) = viewModelScope.launch { categoryRepository.delete(id) }

    fun deleteTag(id: Long) = viewModelScope.launch { tagRepository.delete(id) }
}