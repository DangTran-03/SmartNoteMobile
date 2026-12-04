package com.example.smartnote.ui.screens.detail

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.LabelChip
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.NoteActionsSheet
import com.example.smartnote.ui.components.PickCategorySheet
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.DarkBlue
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.formatUpdatedAt
import com.example.smartnote.util.toComposeColor
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.ui.text.style.TextDecoration
import com.example.smartnote.data.local.entity.ChecklistItemEntity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.example.smartnote.data.local.entity.AttachmentEntity
import com.example.smartnote.ui.components.ConfirmDialog
import com.example.smartnote.ui.components.LockDialog
import com.example.smartnote.ui.components.LockMode
import com.example.smartnote.ui.theme.CardBackground
import java.io.File

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun NoteDetailScreen(
    viewModel: NoteDetailViewModel,
    noteId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    LaunchedEffect(noteId) { viewModel.start(noteId) }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    var showActions by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var lockMode by remember { mutableStateOf<LockMode?>(null) }
    var showAiConsent by remember { mutableStateOf(false) }
    var showDeleteSummary by remember { mutableStateOf(false) }

    val detail: NoteDetail? = when (val s = state) {
        is UiState.Content -> s.data
        else -> null
    }

    // Ghi chú khóa mà chưa mở khóa: không được vẽ nội dung, thẻ, tóm tắt, checklist
    val isLockedNow = detail?.note?.lockHash != null && !viewModel.isUnlocked

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                DetailTopBar(
                    detail = detail,
                    onBack = onBack,
                    onToggleFavorite = { detail?.let { viewModel.toggleFavorite(it.note) } },
                    onTogglePin = { detail?.let { viewModel.togglePinned(it.note) } },
                    onMore = { showActions = true }
                )
                when (val s = state) {
                    UiState.Loading -> LoadingSkeleton()
                    is UiState.Empty -> Box(Modifier.fillMaxSize())
                    is UiState.Error -> StateMessage("Không mở được ghi chú", s.message, "Quay lại", onBack)
                    is UiState.Content -> {
                        if (isLockedNow) {
                            LockedNoteBody(
                                title = s.data.note.title,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            DetailBody(
                                data = s.data,
                                onEdit = { onEdit(noteId) },
                                onToggleChecklist = viewModel::toggleChecklistItem,
                                onRegenerateSummary = { showAiConsent = true },
                                onDeleteSummary = { showDeleteSummary = true },
                                attachments = attachments,
                                fileOf = viewModel::attachmentFile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (isLockedNow) {
            LockDialog(
                mode = LockMode.UNLOCK,
                errorMessage = viewModel.lockError,
                isWorking = viewModel.lockWorking,
                onConfirm = { current, _ -> viewModel.unlock(current) },
                onDismiss = onBack          // hủy mở khóa thì quay về màn trước
            )
        }

        detail?.let { d ->
            val note = d.note
            if (showActions) {
                NoteActionsSheet(
                    note = d.toListItem(),
                    isArchivedView = note.isArchived,
                    onTogglePin = { viewModel.togglePinned(note) },
                    onToggleFavorite = { viewModel.toggleFavorite(note) },
                    onChangeCategory = { showCategoryPicker = true },
                    onToggleArchive = { viewModel.toggleArchived(note) },
                    onTrash = { viewModel.moveToTrash(note, onDone = onBack) },
                    onLock = { viewModel.clearLockError(); lockMode = LockMode.SET },
                    onChangePassword = { viewModel.clearLockError(); lockMode = LockMode.CHANGE },
                    onRemoveLock = { viewModel.clearLockError(); lockMode = LockMode.REMOVE },
                    onDismiss = { showActions = false }
                )
            }
            if (showCategoryPicker) {
                PickCategorySheet(
                    categories = categories,
                    selectedId = note.categoryId,
                    onSelect = { id -> viewModel.changeCategory(note, id) },
                    onDismiss = { showCategoryPicker = false }
                )
            }

            lockMode?.let { mode ->
                LockDialog(
                    mode = mode,
                    errorMessage = viewModel.lockError,
                    isWorking = viewModel.lockWorking,
                    onConfirm = { current, new ->
                        viewModel.submitLock(note, mode, current, new) { lockMode = null }
                    },
                    onDismiss = {
                        viewModel.clearLockError()
                        lockMode = null
                    }
                )
            }

            if (showAiConsent) {
                ConfirmDialog(
                    title = "Gửi nội dung tới AI?",
                    message = "Tiêu đề và nội dung ghi chú này sẽ được gửi tới dịch vụ AI bên ngoài (Google Gemini) để tạo tóm tắt. Ghi chú gốc không bị thay đổi.",
                    confirmText = "Gửi",
                    onConfirm = {
                        showAiConsent = false
                        viewModel.generateSummary(note)
                    },
                    onDismiss = { showAiConsent = false }
                )
            }

            if (showDeleteSummary) {
                ConfirmDialog(
                    title = "Xóa tóm tắt?",
                    message = "Chỉ tóm tắt AI bị xóa, nội dung ghi chú giữ nguyên.",
                    confirmText = "Xóa",
                    onConfirm = {
                        showDeleteSummary = false
                        viewModel.clearSummary(note)
                    },
                    onDismiss = { showDeleteSummary = false },
                    isDestructive = true
                )
            }

            when (val ai = viewModel.summaryAi) {
                SummaryAiState.Idle -> Unit
                SummaryAiState.Loading -> AlertDialog(
                    onDismissRequest = {},   // không đóng khi chạm ngoài; chỉ nút Hủy
                    containerColor = CardBackground,
                    shape = RoundedCornerShape(18.dp),
                    title = { Text("Đang tạo tóm tắt...") },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Vui lòng đợi trong giây lát.")
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = viewModel::cancelSummary) { Text("Hủy") } }
                )
                is SummaryAiState.Preview -> AlertDialog(
                    onDismissRequest = viewModel::dismissSummary,
                    containerColor = CardBackground,
                    shape = RoundedCornerShape(18.dp),
                    title = { Text("Tóm tắt do AI tạo") },
                    text = {
                        Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                            Text(ai.text)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.saveSummary(note.id, ai.text) }) {
                            Text(if (note.summary.isNullOrBlank()) "Lưu tóm tắt" else "Thay tóm tắt")
                        }
                    },
                    dismissButton = { TextButton(onClick = viewModel::dismissSummary) { Text("Hủy") } }
                )
                is SummaryAiState.Failed -> AlertDialog(
                    onDismissRequest = viewModel::dismissSummary,
                    containerColor = CardBackground,
                    shape = RoundedCornerShape(18.dp),
                    title = { Text("Không tạo được tóm tắt") },
                    text = { Text(ai.message) },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.dismissSummary()
                            showAiConsent = true   // gửi lại thì hỏi đồng ý lại
                        }) { Text("Thử lại") }
                    },
                    dismissButton = { TextButton(onClick = viewModel::dismissSummary) { Text("Đóng") } }
                )
            }
        }
    }
}

/** NoteActionsSheet nhận NoteListItem nên dựng một bản từ dữ liệu của màn chi tiết. */
private fun NoteDetail.toListItem() = NoteListItem(
    id = note.id,
    title = note.title,
    preview = "",
    categoryName = categoryName,
    tags = if (note.lockHash != null) emptyList() else tags,
    isPinned = note.isPinned,
    isFavorite = note.isFavorite,
    isLocked = note.lockHash != null,
    updatedAt = note.updatedAt,
    categoryId = note.categoryId
)

@Composable
private fun DetailTopBar(
    detail: NoteDetail?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onMore: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = DarkBlue)
        }
        Spacer(Modifier.weight(1f))
        if (detail != null) {
            val note = detail.note
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (note.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (note.isFavorite) "Bỏ yêu thích" else "Yêu thích",
                    tint = if (note.isFavorite) PrimaryBlue else SecondaryText
                )
            }
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (note.isPinned) "Bỏ ghim" else "Ghim",
                    tint = if (note.isPinned) PrimaryBlue else SecondaryText
                )
            }
            IconButton(onClick = onMore) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Tùy chọn khác", tint = SecondaryText)
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBody(
    data: NoteDetail,
    onEdit: () -> Unit,
    onToggleChecklist: (ChecklistItemEntity) -> Unit,
    onRegenerateSummary: () -> Unit,
    onDeleteSummary: () -> Unit,
    attachments: List<AttachmentEntity>,
    fileOf: (AttachmentEntity) -> File,
    modifier: Modifier = Modifier
) {
    val note = data.note
    Column(modifier) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MainText
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${data.categoryName ?: "Chưa phân loại"} · Cập nhật ${formatUpdatedAt(note.updatedAt)}",
                fontSize = 13.sp,
                color = SecondaryText
            )
            if (data.tags.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    data.tags.forEach { LabelChip(it) }
                }
            }
            // Chỉ hiển thị; nút "Tạo lại" / "Xóa tóm tắt" làm ở Giai đoạn 7
            // Ghi chú đã khóa (kể cả khi đã mở khóa) không dùng AI
            val aiAllowed = note.lockHash == null
            val summary = note.summary
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                SummaryCard(
                    summary = summary,
                    aiAllowed = aiAllowed,
                    onRegenerate = onRegenerateSummary,
                    onDelete = onDeleteSummary
                )
            } else if (aiAllowed && note.content.trim().length >= 20) {   // 20 = ngưỡng tối thiểu của AiRepository
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onRegenerateSummary,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFDDD6FE)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7C3AED))
                ) { Text("Tóm tắt bằng AI") }
            }

            Spacer(Modifier.height(18.dp))
            val tint = note.noteColor?.toComposeColor()
            // Ghi chú chỉ có checklist (không có chữ) thì không hiện dòng "chưa có nội dung"
            val showBody = note.content.isNotBlank() || data.checklist.isEmpty()
            if (showBody) {
                if (tint != null) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(tint, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) { NoteBodyText(note.content) }
                } else {
                    NoteBodyText(note.content)
                }
            }
            if (data.checklist.isNotEmpty()) {
                if (showBody) Spacer(Modifier.height(20.dp))
                ChecklistSection(data.checklist, onToggleChecklist)
            }

            if (attachments.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("Ảnh · ${attachments.size}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MainText)
                Spacer(Modifier.height(8.dp))
                AttachmentGallery(items = attachments, fileOf = fileOf)
            }

            Spacer(Modifier.height(24.dp))
        }
        Button(
            onClick = onEdit,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .heightIn(min = 52.dp)
        ) { Text("Sửa ghi chú") }
    }
}

@Composable
private fun SummaryCard(
    summary: String,
    aiAllowed: Boolean,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F3FF), shape)
            .border(1.dp, Color(0xFFDDD6FE), shape)
            .padding(14.dp)
    ) {
        Text("Tóm tắt AI", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF6D28D9))
        Spacer(Modifier.height(4.dp))
        Text(summary, fontSize = 14.sp, color = MainText)
        if (aiAllowed) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDelete) { Text("Xóa tóm tắt", color = SecondaryText) }
                TextButton(onClick = onRegenerate) { Text("Tạo lại", color = Color(0xFF6D28D9)) }
            }
        }
    }
}
@Composable
private fun NoteBodyText(content: String) {
    if (content.isBlank()) {
        Text("Ghi chú chưa có nội dung.", fontSize = 15.sp, color = SecondaryText)
    } else {
        Text(content, fontSize = 15.sp, lineHeight = 25.sp, color = MainText)
    }
}

@Composable
private fun ChecklistSection(
    items: List<ChecklistItemEntity>,
    onToggle: (ChecklistItemEntity) -> Unit
) {
    val done = items.count { it.isCompleted }
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = "Checklist · $done/${items.size}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MainText
        )
        items.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = { onToggle(item) },
                    colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
                )
                Text(
                    text = item.content,
                    fontSize = 15.sp,
                    color = if (item.isCompleted) SecondaryText else MainText,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LockedNoteBody(title: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title.ifBlank { "Untitled" },
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MainText
        )
        Spacer(Modifier.height(4.dp))
        Text("Ghi chú đã khóa", fontSize = 14.sp, color = SecondaryText)
    }
}