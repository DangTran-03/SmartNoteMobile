package com.example.smartnote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.toComposeColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickCategorySheet(
    categories: List<CategoryWithCount>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            Text(
                "Chọn danh mục",
                color = SecondaryText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            CategoryRow(
                name = "Không có danh mục",
                color = null,
                selected = selectedId == null
            ) { onSelect(null); onDismiss() }
            categories.forEach { c ->
                CategoryRow(
                    name = c.name,
                    color = c.color.toComposeColor(),
                    selected = c.id == selectedId
                ) { onSelect(c.id); onDismiss() }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    name: String,
    color: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (color != null) {
            Box(Modifier.size(12.dp).background(color, CircleShape))
        } else {
            Spacer(Modifier.size(12.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(name, color = MainText, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, contentDescription = "Đang chọn", tint = PrimaryBlue)
    }
}