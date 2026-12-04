package com.example.smartnote.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartnote.data.repository.DataRepository
import com.example.smartnote.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val data: DataRepository
) : ViewModel() {

    val gridView: StateFlow<Boolean> = settings.gridView
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    var clearing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun setGridView(grid: Boolean) {
        viewModelScope.launch { settings.setGridView(grid) }
    }

    fun clearAllData() {
        if (clearing) return
        clearing = true
        viewModelScope.launch {
            try {
                data.clearAll()
                message = "Đã xóa toàn bộ dữ liệu."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Không xóa được dữ liệu. Hãy thử lại."
            } finally {
                clearing = false
            }
        }
    }

    fun consumeMessage() { message = null }
}