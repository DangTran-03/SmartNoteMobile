package com.example.smartnote.ui.screens.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.smartnote.ui.components.ConfirmDialog
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.SecondaryText

enum class AiKind { SUMMARY, TAGS }

sealed interface EditorAiState {
    data object Idle : EditorAiState
    data class Confirm(val kind: AiKind) : EditorAiState
    data class Loading(val kind: AiKind) : EditorAiState
    data class SummaryPreview(val text: String) : EditorAiState
    data class TagsPreview(val tags: List<String>) : EditorAiState
    data class Failed(val kind: AiKind, val message: String) : EditorAiState
}

private val AiPurple = Color(0xFF7C3AED)
private val AiPurpleBg = Color(0xFFF5F3FF)
private val AiPurpleBorder = Color(0xFFDDD6FE)

@Composable
fun AiChipsRow(
    canSummarize: Boolean,
    canSuggestTags: Boolean,
    onSummary: () -> Unit,
    onTags: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AiChip("✨ Tóm tắt AI", canSummarize, onSummary)
        AiChip("🏷 Gợi ý thẻ", canSuggestTags, onTags)
    }
}

@Composable
private fun AiChip(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) AiPurpleBg else Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, if (enabled) AiPurpleBorder else Color(0xFFE2E8F0)),
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                color = if (enabled) AiPurple else SecondaryText,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorAiDialogs(
    state: EditorAiState,
    onConfirmSend: () -> Unit,
    onDismiss: () -> Unit,
    onSaveSummary: (String) -> Unit,
    onApplyTags: (List<String>) -> Unit,
    onRetry: () -> Unit
) {
    when (state) {
        EditorAiState.Idle -> Unit

        is EditorAiState.Confirm -> ConfirmDialog(
            title = "Gửi nội dung tới AI?",
            message = if (state.kind == AiKind.SUMMARY)
                "Tiêu đề và nội dung ghi chú này sẽ được gửi tới dịch vụ AI để tạo bản tóm tắt."
            else
                "Tiêu đề, nội dung ghi chú này và tên các thẻ có sẵn sẽ được gửi tới dịch vụ AI để gợi ý thẻ.",
            confirmText = "Gửi",
            onConfirm = onConfirmSend,
            onDismiss = onDismiss
        )

        is EditorAiState.Loading -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(if (state.kind == AiKind.SUMMARY) "Đang tạo tóm tắt..." else "Đang gợi ý thẻ...") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = AiPurple, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Vui lòng chờ", color = SecondaryText)
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp)
        )

        is EditorAiState.SummaryPreview -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Bản tóm tắt AI") },
            text = {
                Column2 {
                    Text(state.text, color = MainText)
                    Spacer(Modifier.size(12.dp))
                    Text(
                        "Nếu ghi chú đã có tóm tắt, bản này sẽ thay thế bản cũ.",
                        color = SecondaryText
                    )
                }
            },
            confirmButton = { TextButton(onClick = { onSaveSummary(state.text) }) { Text("Lưu tóm tắt") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp)
        )

        is EditorAiState.TagsPreview -> {
            var picked by remember(state) { mutableStateOf(state.tags.toSet()) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Thẻ gợi ý") },
                text = {
                    Column2 {
                        Text("Chọn các thẻ muốn thêm:", color = SecondaryText)
                        Spacer(Modifier.size(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.tags.forEach { name ->
                                FilterChip(
                                    selected = name in picked,
                                    onClick = { picked = if (name in picked) picked - name else picked + name },
                                    label = { Text(name) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = picked.isNotEmpty(),
                        onClick = { onApplyTags(state.tags.filter { it in picked }) }
                    ) { Text("Thêm thẻ") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
                containerColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            )
        }

        is EditorAiState.Failed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Không thực hiện được") },
            text = { Text(state.message, color = MainText) },
            confirmButton = { TextButton(onClick = onRetry) { Text("Thử lại") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp)
        )
    }
}

/** Cột cuộn được, dùng trong nội dung hộp thoại (bản xem trước có thể dài). */
@Composable
private fun Column2(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(
        Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())
    ) { content() }
}