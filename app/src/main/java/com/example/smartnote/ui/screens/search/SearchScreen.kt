package com.example.smartnote.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.data.local.entity.SearchHistoryEntity
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.NoteCard
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.SecondaryText

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNoteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val query = viewModel.query

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
            .statusBarsPadding()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Tìm theo tiêu đề hoặc nội dung") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = SecondaryText
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearQuery) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Xóa từ khóa",
                            tint = SecondaryText
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    viewModel.recordCurrent()
                    keyboard?.hide()
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        if (query.isBlank()) {
            HistoryList(
                history = history,
                onPick = viewModel::pickHistory,
                onDelete = { viewModel.deleteHistory(it) },
                onClear = { viewModel.clearHistory() }
            )
        } else {
            when (val s = state) {
                is UiState.Loading -> LoadingSkeleton()
                is UiState.Empty -> StateMessage(
                    title = "Không tìm thấy ghi chú",
                    message = "Thử từ khóa khác. Ghi chú đã khóa chỉ khớp theo tiêu đề."
                )
                is UiState.Error -> StateMessage("Không tìm được", s.message)
                is UiState.Content -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(s.data, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = {
                                viewModel.recordCurrent()
                                onNoteClick(note.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoadingSkeleton() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun HistoryList(
    history: List<SearchHistoryEntity>,
    onPick: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClear: () -> Unit
) {
    if (history.isEmpty()) {
        StateMessage(
            title = "Tìm ghi chú",
            message = "Nhập từ khóa để tìm theo tiêu đề hoặc nội dung."
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Tìm gần đây",
            color = MainText,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onClear) {
            Text(text = "Xóa tất cả", color = ErrorRed)
        }
    }
    LazyColumn {
        items(history, key = { it.id }) { h ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(h.query) }
                    .padding(start = 20.dp, end = 8.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = SecondaryText
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = h.query,
                    color = MainText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { onDelete(h.id) }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Xóa khỏi lịch sử",
                        tint = SecondaryText
                    )
                }
            }
        }
    }
}