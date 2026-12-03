package com.example.smartnote.ui.screens.allnotes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import com.example.smartnote.model.NoteScope
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.FilterSheet
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.NoteActionsSheet
import com.example.smartnote.ui.components.NoteCard
import com.example.smartnote.ui.components.SortMenu
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.ui.components.PickCategorySheet
import com.example.smartnote.ui.components.LockDialog
import com.example.smartnote.ui.components.LockMode
@Composable
fun AllNotesScreen(
    viewModel: AllNotesViewModel,
    onNoteClick: (Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val scope by viewModel.scope.collectAsStateWithLifecycle()
    val categoryId by viewModel.categoryId.collectAsStateWithLifecycle()
    val tagIds by viewModel.tagIds.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val isFiltering = categoryId != null || tagIds.isNotEmpty()

    var sortMenuOpen by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var selectedNote by remember { mutableStateOf<NoteListItem?>(null) }
    var categoryPickNote by remember { mutableStateOf<NoteListItem?>(null) }
    var lockTarget by remember { mutableStateOf<Pair<NoteListItem, LockMode>?>(null) }
    val openLock: (NoteListItem, LockMode) -> Unit = { n, m ->
        viewModel.clearLockError()
        lockTarget = n to m
    }
    val snackbarHostState = remember { SnackbarHostState() }

    // Nghe sự kiện "đã chuyển vào thùng rác" -> hiện Snackbar có nút Hoàn tác
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = "Hoàn tác",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoTrash(event.noteId)
            }
        }
    }

    val title = when (scope) {
        NoteScope.FAVORITES -> "Yêu thích"
        NoteScope.ARCHIVED -> "Lưu trữ"
        else -> "Ghi chú"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = MainText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { filterOpen = true }) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = "Bộ lọc",
                        tint = if (isFiltering) PrimaryBlue else SecondaryText
                    )
                }
                IconButton(onClick = viewModel::toggleViewMode) {
                    Icon(
                        imageVector = if (viewMode == ViewMode.LIST) Icons.Outlined.GridView
                        else Icons.Outlined.ViewAgenda,
                        contentDescription = "Đổi kiểu hiển thị",
                        tint = PrimaryBlue
                    )
                }
                Box {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(Icons.AutoMirrored.Outlined.Sort, "Sắp xếp", tint = PrimaryBlue)
                    }
                    SortMenu(
                        expanded = sortMenuOpen,
                        current = sort,
                        onSelect = viewModel::setSort,
                        onDismiss = { sortMenuOpen = false }
                    )
                }
            }

            when (val s = state) {
                is UiState.Loading -> LoadingSkeleton()
                is UiState.Empty -> if (s.isFiltered) {
                    StateMessage(
                        title = "Không có ghi chú phù hợp",
                        message = "Thử bỏ bớt điều kiện lọc.",
                        buttonText = "Xóa bộ lọc",
                        onButtonClick = viewModel::clearFilters
                    )
                } else {
                    StateMessage(
                        title = when (scope) {
                            NoteScope.FAVORITES -> "Chưa có ghi chú yêu thích"
                            NoteScope.ARCHIVED -> "Chưa có ghi chú lưu trữ"
                            else -> "Chưa có ghi chú nào"
                        },
                        message = when (scope) {
                            NoteScope.FAVORITES -> "Mở menu ⋯ của một ghi chú để thêm vào yêu thích."
                            NoteScope.ARCHIVED -> "Ghi chú bạn lưu trữ sẽ hiện ở đây."
                            else -> "Bấm nút + để tạo ghi chú đầu tiên."
                        }
                    )
                }
                is UiState.Error -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StateMessage(
                        title = "Không tải được ghi chú",
                        message = s.message
                    )
                    Button(
                        onClick = viewModel::retry,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Thử lại") }
                }
                is UiState.Content -> NoteListContent(
                    notes = s.data,
                    viewMode = viewMode,
                    onNoteClick = onNoteClick,
                    onMoreClick = { selectedNote = it }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    selectedNote?.let { note ->
        NoteActionsSheet(
            note = note,
            isArchivedView = scope == NoteScope.ARCHIVED,
            onTogglePin = { viewModel.togglePinned(note) },
            onToggleFavorite = { viewModel.toggleFavorite(note) },
            onChangeCategory = { categoryPickNote = note },
            onToggleArchive = { viewModel.toggleArchived(note) },
            onTrash = { viewModel.moveToTrash(note) },
            onLock = { openLock(note, LockMode.SET) },
            onChangePassword = { openLock(note, LockMode.CHANGE) },
            onRemoveLock = { openLock(note, LockMode.REMOVE) },
            onDismiss = { selectedNote = null }
        )
    }

    categoryPickNote?.let { note ->
        PickCategorySheet(
            categories = categories,
            selectedId = note.categoryId,
            onSelect = { id -> viewModel.changeCategory(note, id) },
            onDismiss = { categoryPickNote = null }
        )
    }

    lockTarget?.let { (note, mode) ->
        LockDialog(
            mode = mode,
            errorMessage = viewModel.lockError,
            isWorking = viewModel.lockWorking,
            onConfirm = { current, new ->
                viewModel.submitLock(note, mode, current, new) { lockTarget = null }
            },
            onDismiss = {
                viewModel.clearLockError()
                lockTarget = null
            }
        )
    }

    if (filterOpen) {
        FilterSheet(
            categories = categories,
            tags = tags,
            initialCategoryId = categoryId,
            initialTagIds = tagIds,
            onApply = { c, t -> viewModel.applyFilters(c, t); filterOpen = false },
            onDismiss = { filterOpen = false }
        )
    }
}

@Composable
private fun NoteListContent(
    notes: List<NoteListItem>,
    viewMode: ViewMode,
    onNoteClick: (Long) -> Unit,
    onMoreClick: (NoteListItem) -> Unit
) {
    val padding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    if (viewMode == ViewMode.LIST) {
        LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(notes, key = { it.id }) { note ->
                NoteItem(note, onClick = { onNoteClick(note.id) }, onMore = { onMoreClick(note) })
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            gridItems(notes, key = { it.id }) { note ->
                NoteItem(note, onClick = { onNoteClick(note.id) }, onMore = { onMoreClick(note) })
            }
        }
    }
}

/** Thẻ ghi chú + nút ⋯ đặt chồng ở góc trên phải. */
@Composable
private fun NoteItem(note: NoteListItem, onClick: () -> Unit, onMore: () -> Unit) {
    Box {
        NoteCard(note = note, onClick = onClick)
        IconButton(onClick = onMore, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Tùy chọn", tint = SecondaryText)
        }
    }
}