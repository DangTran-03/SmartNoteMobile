package com.example.smartnote.ui.screens.trash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.smartnote.ui.components.ConfirmDialog
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.NoteCard
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText

@Composable
fun TrashScreen(
    viewModel: TrashViewModel,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var noteToDelete by remember { mutableStateOf<NoteListItem?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val hasNotes = state is UiState.Content

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = MainText)
                }
                Text(
                    text = "Thùng rác",
                    color = MainText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (hasNotes) {
                    TextButton(onClick = { confirmEmpty = true }) {
                        Text("Dọn sạch", color = ErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (val s = state) {
                is UiState.Loading -> LoadingSkeleton()
                is UiState.Empty -> StateMessage(
                    title = "Thùng rác trống",
                    message = "Ghi chú bạn xóa sẽ nằm ở đây để có thể khôi phục."
                )
                is UiState.Error -> StateMessage(
                    title = "Không tải được thùng rác",
                    message = s.message,
                    buttonText = "Thử lại",
                    onButtonClick = viewModel::retry
                )
                is UiState.Content -> LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp, end = 20.dp, bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(s.data, key = { it.id }) { note ->
                        TrashItem(
                            note = note,
                            onRestore = { viewModel.restore(note) },
                            onDeleteForever = { noteToDelete = note }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    noteToDelete?.let { note ->
        ConfirmDialog(
            title = "Xóa vĩnh viễn?",
            message = "Ghi chú \"${note.title.ifBlank { "Untitled" }}\" sẽ bị xóa hẳn cùng checklist, thẻ, ảnh và lời nhắc. Không thể hoàn tác.",
            confirmText = "Xóa vĩnh viễn",
            isDestructive = true,
            onConfirm = { viewModel.deleteForever(note); noteToDelete = null },
            onDismiss = { noteToDelete = null }
        )
    }

    if (confirmEmpty) {
        ConfirmDialog(
            title = "Dọn sạch thùng rác?",
            message = "Tất cả ghi chú trong thùng rác sẽ bị xóa vĩnh viễn. Không thể hoàn tác.",
            confirmText = "Dọn sạch",
            isDestructive = true,
            onConfirm = { viewModel.emptyTrash(); confirmEmpty = false },
            onDismiss = { confirmEmpty = false }
        )
    }
}

/** Thẻ ghi chú + hai nút Khôi phục / Xóa vĩnh viễn bên dưới. Ghi chú trong thùng rác không mở để sửa. */
@Composable
private fun TrashItem(
    note: NoteListItem,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    Column {
        NoteCard(note = note)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onRestore) {
                Text("Khôi phục", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onDeleteForever) {
                Text("Xóa vĩnh viễn", color = ErrorRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}