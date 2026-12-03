package com.example.smartnote.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.model.NoteScope
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.LabelChip
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.NoteCard
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.BorderColor
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.DarkBlue
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.toComposeColor

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onOpenNotes: (NoteScope) -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onCreateNote: () -> Unit = {},
    onNoteClick: (Long) -> Unit = {},
    onSearchClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onCreateNote,
                    containerColor = PrimaryBlue, contentColor = Color.White
                ) { Text("+", fontSize = 28.sp) }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (val s = state) {
                    UiState.Loading -> LoadingSkeleton()
                    is UiState.Empty -> StateMessage(
                        "Chưa có ghi chú nào", "Chạm nút + để viết ghi chú đầu tiên của bạn."
                    )
                    is UiState.Error -> StateMessage(
                        "Không tải được ghi chú", s.message, "Thử lại", viewModel::retry
                    )
                    is UiState.Content -> DashboardContent(
                        s.data, onOpenNotes, onOpenTrash, onNoteClick, onSearchClick
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardContent(
    data: DashboardData,
    onOpenNotes: (NoteScope) -> Unit,
    onOpenTrash: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onSearchClick: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Smart Note", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
            Text("Giúp ý tưởng của bạn đơn giản hóa và nhanh hơn!.", fontSize = 14.sp, color = SecondaryText)
        }

        // Ô tìm kiếm: bấm vào thì chuyển sang tab Tìm
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onSearchClick)
                .background(Color.White)
                .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) { Text("Tìm ghi chú...", color = SecondaryText, fontSize = 15.sp) }

        SectionCard("Truy cập nhanh") {
            ClickableChip(onClick = { onOpenNotes(NoteScope.ALL) }) {
                LabelChip("Tất cả ${data.counts.all}")
            }
            ClickableChip(onClick = { onOpenNotes(NoteScope.FAVORITES) }) {
                LabelChip("Yêu thích ${data.counts.favorites}")
            }
            ClickableChip(onClick = { onOpenNotes(NoteScope.ALL) }) {
                LabelChip("Gần đây")
            }
            ClickableChip(onClick = { onOpenNotes(NoteScope.ARCHIVED) }) {
                LabelChip("Lưu trữ ${data.counts.archived}")
            }
            ClickableChip(onClick = onOpenTrash) {
                LabelChip("Thùng rác ${data.counts.trash}")
            }
        }

        SectionCard("Danh mục") {
            data.categories.forEach {
                LabelChip("${it.name} ${it.noteCount}", dotColor = it.color.toComposeColor())
            }
        }

        Text("Ghi chú gần đây", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SecondaryText)
        data.recent.forEach { note ->
            NoteCard(note, onClick = { onNoteClick(note.id) })
        }
        Spacer(Modifier.height(72.dp))     // chừa chỗ cho nút +
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MainText)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ClickableChip(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) { content() }
}