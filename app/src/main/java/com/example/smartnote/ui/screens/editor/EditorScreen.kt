package com.example.smartnote.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.LabelChip
import com.example.smartnote.ui.components.LeaveDialog
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.PickCategorySheet
import com.example.smartnote.ui.components.PickTagsSheet
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.DarkBlue
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.toComposeColor

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    noteId: Long?,
    onBack: () -> Unit
) {
    LaunchedEffect(noteId) { viewModel.start(noteId) }

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    var showCategorySheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }

    // Back hệ thống đi qua cùng đường với mũi tên: kiểm tra thay đổi chưa lưu
    BackHandler { viewModel.onBackRequested(onBack) }

    // App xuống nền (Home, chuyển app...): lưu ngay để không mất chữ
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.flush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                // Thanh tiêu đề: Back + tên màn và trạng thái lưu + nút Lưu
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { viewModel.onBackRequested(onBack) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = DarkBlue)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (noteId == null) "Ghi chú mới" else "Sửa ghi chú",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkBlue
                        )
                        SaveStatusText(viewModel)
                    }
                    Button(
                        onClick = { viewModel.saveAndExit(onBack) },
                        enabled = viewModel.saveStatus != SaveStatus.SAVING &&
                                viewModel.uiState is UiState.Content,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) { Text("Lưu") }
                }

                when (val s = viewModel.uiState) {
                    UiState.Loading -> LoadingSkeleton()
                    is UiState.Error -> StateMessage("Không mở được ghi chú", s.message, "Quay lại", onBack)
                    else -> {
                        val category = categories.firstOrNull { it.id == viewModel.categoryId }
                        MetaRow(
                            categoryName = category?.name,
                            categoryColor = category?.color?.toComposeColor(),
                            tagNames = tags.filter { it.id in viewModel.tagIds }.map { it.name },
                            onCategoryClick = { showCategorySheet = true },
                            onTagsClick = { showTagSheet = true }
                        )
                        EditorFields(viewModel, Modifier.weight(1f))
                    }
                }
            }
        }

        if (viewModel.showLeaveDialog) {
            LeaveDialog(
                onSaveAndExit = { viewModel.saveAndExit(onBack) },
                onDiscard = { viewModel.discardAndExit(onBack) },
                onContinue = viewModel::continueEditing
            )
        }

        if (showCategorySheet) {
            PickCategorySheet(
                categories = categories,
                selectedId = viewModel.categoryId,
                onSelect = viewModel::onCategorySelected,
                onDismiss = { showCategorySheet = false }
            )
        }

        if (showTagSheet) {
            PickTagsSheet(
                tags = tags,
                selectedIds = viewModel.tagIds,
                onConfirm = viewModel::onTagsSelected,
                onDismiss = { showTagSheet = false }
            )
        }
    }
}

@Composable
private fun SaveStatusText(viewModel: EditorViewModel) {
    when (viewModel.saveStatus) {
        SaveStatus.IDLE -> Text("", fontSize = 12.sp)      // giữ chiều cao để tiêu đề không nhảy
        SaveStatus.SAVING -> Text("Đang lưu...", fontSize = 12.sp, color = SecondaryText)
        SaveStatus.SAVED -> Text("Đã lưu", fontSize = 12.sp, color = Color(0xFF16A34A))
        SaveStatus.ERROR -> Text(
            "Lưu lỗi. Chạm để thử lại",
            fontSize = 12.sp,
            color = ErrorRed,
            modifier = Modifier.clickable { viewModel.retrySave() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaRow(
    categoryName: String?,
    categoryColor: Color?,
    tagNames: List<String>,
    onCategoryClick: () -> Unit,
    onTagsClick: () -> Unit
) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TappableChip(onCategoryClick) {
            LabelChip(
                text = categoryName ?: "Chọn danh mục",
                dotColor = categoryColor,
                highlighted = categoryName != null
            )
        }
        tagNames.forEach { name ->
            TappableChip(onTagsClick) { LabelChip(name, highlighted = true) }
        }
        TappableChip(onTagsClick) { LabelChip("+ Thẻ") }
    }
}

@Composable
private fun TappableChip(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .minimumInteractiveComponentSize()      // vùng chạm tối thiểu 48dp
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) { content() }
}

@Composable
private fun EditorFields(viewModel: EditorViewModel, modifier: Modifier = Modifier) {
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )
    Column(modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        TextField(
            value = viewModel.title,
            onValueChange = viewModel::onTitleChange,
            placeholder = { Text("Tiêu đề", fontSize = 22.sp, color = SecondaryText) },
            textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MainText),
            singleLine = false,
            maxLines = 3,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            value = viewModel.content,
            onValueChange = viewModel::onContentChange,
            placeholder = { Text("Viết ghi chú của bạn...", color = SecondaryText) },
            textStyle = TextStyle(fontSize = 16.sp, color = MainText),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}