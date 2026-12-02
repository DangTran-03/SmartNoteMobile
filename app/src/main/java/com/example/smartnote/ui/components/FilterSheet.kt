package com.example.smartnote.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    categories: List<CategoryWithCount>,
    tags: List<TagEntity>,
    initialCategoryId: Long?,
    initialTagIds: Set<Long>,
    onApply: (Long?, Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    // Trạng thái NHÁP: chỉ đẩy ra ngoài khi bấm "Áp dụng"
    var categoryId by remember { mutableStateOf(initialCategoryId) }
    var tagIds by remember { mutableStateOf(initialTagIds) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Bộ lọc", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MainText)

            Spacer(Modifier.height(16.dp))
            Text("Danh mục (chọn 1)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = SecondaryText)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    FilterChip(
                        selected = categoryId == c.id,
                        onClick = { categoryId = if (categoryId == c.id) null else c.id },
                        label = { Text(c.name) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Thẻ (khớp bất kỳ)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = SecondaryText)
            Spacer(Modifier.height(8.dp))
            if (tags.isEmpty()) {
                Text("Chưa có thẻ nào", fontSize = 14.sp, color = SecondaryText)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { t ->
                        FilterChip(
                            selected = t.id in tagIds,
                            onClick = { tagIds = if (t.id in tagIds) tagIds - t.id else tagIds + t.id },
                            label = { Text(t.name) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { categoryId = null; tagIds = emptySet() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Xóa bộ lọc") }
                Button(
                    onClick = { onApply(categoryId, tagIds) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Áp dụng") }
            }
        }
    }
}