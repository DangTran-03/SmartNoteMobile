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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
import com.example.smartnote.ui.components.PickColorSheet
import com.example.smartnote.ui.components.PickTagsSheet
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.DarkBlue
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.ui.theme.noteColorName
import com.example.smartnote.util.countWords
import com.example.smartnote.util.toComposeColor
import androidx.compose.foundation.layout.imePadding
import com.example.smartnote.ui.components.LockDialog
import com.example.smartnote.ui.components.LockMode
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.example.smartnote.data.ai.AiRepository
import com.example.smartnote.data.ai.AiResult
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.smartnote.data.repository.NoteRepository
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    noteId: Long?,
    onBack: () -> Unit
) {
    LaunchedEffect(noteId) { viewModel.start(noteId) }
    val context = LocalContext.current
    LaunchedEffect(viewModel.aiNotice) {
        viewModel.aiNotice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.consumeAiNotice()
        }
    }
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.addAttachment(uri)
    }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }

    BackHandler { viewModel.onBackRequested(onBack) }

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
            Column(Modifier.padding(padding).fillMaxSize().imePadding()) {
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
                        val tint = viewModel.noteColor?.toComposeColor()
                        MetaRow(
                            categoryName = category?.name,
                            categoryColor = category?.color?.toComposeColor(),
                            tagNames = tags.filter { it.id in viewModel.tagIds }.map { it.name },
                            colorName = noteColorName(viewModel.noteColor),
                            colorDot = tint,
                            onCategoryClick = { showCategorySheet = true },
                            onTagsClick = { showTagSheet = true },
                            onColorClick = { showColorSheet = true }
                        )
                        AiChipsRow(
                            canSummarize = viewModel.canSummarize,
                            canSuggestTags = viewModel.canSuggestTags,
                            onSummary = { viewModel.requestSummary() },
                            onTags = { viewModel.requestTags() },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        EditorFields(viewModel, Modifier.weight(1f), contentTint = tint)
                        if (viewModel.checklist.isNotEmpty()) ChecklistEditor(viewModel)
                        if (attachments.isNotEmpty()) {
                            AttachmentStrip(
                                items = attachments,
                                fileOf = viewModel::attachmentFile,
                                onRemove = viewModel::removeAttachment,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                        EditorBottomBar(
                            content = viewModel.content,
                            onAddChecklist = viewModel::addChecklistItem,
                            imageCount = attachments.size,
                            canAddImage = viewModel.uiState is UiState.Content && !viewModel.needsUnlock,
                            onAddImage = {
                                viewModel.prepareAddImage {
                                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            }
                        )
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

        EditorAiDialogs(
            state = viewModel.aiState,
            onConfirmSend = { viewModel.confirmAi() },
            onDismiss = { viewModel.dismissAi() },
            onSaveSummary = { viewModel.saveSummary(it) },
            onApplyTags = { viewModel.applyTags(it) },
            onRetry = { viewModel.retryAi() }
        )

        if (viewModel.needsUnlock) {
            LockDialog(
                mode = LockMode.UNLOCK,
                errorMessage = viewModel.lockError,
                isWorking = viewModel.lockWorking,
                onConfirm = { current, _ -> viewModel.unlock(current) },
                onDismiss = { viewModel.leaveWithoutUnlock(onBack) }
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

        if (showColorSheet) {
            PickColorSheet(
                selectedHex = viewModel.noteColor,
                onSelect = viewModel::onColorSelected,
                onDismiss = { showColorSheet = false }
            )
        }
    }
}

@Composable
private fun SaveStatusText(viewModel: EditorViewModel) {
    when (viewModel.saveStatus) {
        SaveStatus.IDLE -> Text("", fontSize = 12.sp)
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
    colorName: String?,
    colorDot: Color?,
    onCategoryClick: () -> Unit,
    onTagsClick: () -> Unit,
    onColorClick: () -> Unit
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
        TappableChip(onColorClick) {
            LabelChip(
                text = colorName ?: "Màu",
                dotColor = colorDot,
                highlighted = colorName != null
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
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) { content() }
}

@Composable
private fun EditorFields(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
    contentTint: Color? = null
) {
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
        val contentModifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .let { base ->
                if (contentTint != null) base.background(contentTint, RoundedCornerShape(14.dp)) else base
            }
        TextField(
            value = viewModel.content,
            onValueChange = viewModel::onContentChange,
            placeholder = { Text("Viết ghi chú của bạn...", color = SecondaryText) },
            textStyle = TextStyle(fontSize = 16.sp, color = MainText),
            colors = fieldColors,
            modifier = contentModifier
        )
    }
}
@Composable
private fun ChecklistEditor(viewModel: EditorViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Text("Checklist", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SecondaryText)
        viewModel.checklist.forEach { item ->
            key(item.key) {
                ChecklistRow(
                    item = item,
                    onToggle = { viewModel.onChecklistToggle(item.key) },
                    onTextChange = { viewModel.onChecklistTextChange(item.key, it) },
                    onRemove = { viewModel.removeChecklistItem(item.key) }
                )
            }
        }
        TextButton(onClick = viewModel::addChecklistItem) { Text("+ Thêm mục", color = PrimaryBlue) }
    }
}
@Composable
private fun ChecklistRow(
    item: ChecklistDraft,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (item.text.isEmpty()) focusRequester.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = item.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
        )
        TextField(
            value = item.text,
            onValueChange = onTextChange,
            singleLine = true,
            placeholder = { Text("Mục mới", color = SecondaryText) },
            textStyle = TextStyle(
                fontSize = 16.sp,
                color = if (item.done) SecondaryText else MainText,
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.weight(1f).focusRequester(focusRequester)
        )
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "Xóa mục", tint = SecondaryText)
        }
    }
}
@Composable
private fun EditorBottomBar(
    content: String,
    onAddChecklist: () -> Unit,
    imageCount: Int,
    canAddImage: Boolean,
    onAddImage: () -> Unit
) {
    val words = remember(content) { countWords(content) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onAddChecklist) { Text("☐ Checklist", color = PrimaryBlue) }
        TextButton(
            onClick = onAddImage,
            enabled = canAddImage && imageCount < NoteRepository.MAX_ATTACHMENTS
        ) { Text("🖼 Ảnh ($imageCount/${NoteRepository.MAX_ATTACHMENTS})", color = PrimaryBlue) }
        Spacer(Modifier.weight(1f))
        Text("$words từ", fontSize = 12.sp, color = SecondaryText)
    }
}