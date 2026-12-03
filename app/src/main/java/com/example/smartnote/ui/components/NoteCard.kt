package com.example.smartnote.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.toComposeColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(note: NoteListItem, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = note.noteColor?.toComposeColor() ?: CardBackground
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                note.title.ifBlank { "Untitled" },
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MainText,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (note.isLocked) {
                Spacer(Modifier.height(8.dp))
                LabelChip("Đã khóa", highlighted = true)      // ghi chú khóa: chỉ tiêu đề + nhãn
            } else {
                if (note.preview.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(note.preview, fontSize = 14.sp, color = SecondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val labels = listOfNotNull(note.categoryName) + note.tags
                if (labels.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        labels.forEach { LabelChip(it) }
                    }
                }
            }
        }
    }
}