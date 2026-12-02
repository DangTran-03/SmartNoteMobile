package com.example.smartnote.ui.common

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Empty(val isFiltered: Boolean = false) : UiState<Nothing>  // isFiltered: để hiện nút "Xóa bộ lọc"
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}