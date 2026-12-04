package com.example.smartnote.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.smartnote.data.local.entity.AttachmentEntity
import com.example.smartnote.ui.components.ConfirmDialog
import java.io.File

@Composable
fun AttachmentStrip(
    items: List<AttachmentEntity>,
    fileOf: (AttachmentEntity) -> File,
    onRemove: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingRemove by remember { mutableStateOf<Long?>(null) }

    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.id }) { a ->
            Box(Modifier.size(72.dp)) {
                AsyncImage(
                    model = fileOf(a),
                    contentDescription = "Ảnh đính kèm",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(40.dp)
                        .clickable { pendingRemove = a.id },
                    contentAlignment = Alignment.TopEnd
                ) {
                    Box(
                        Modifier
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0x99000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Xóa ảnh", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }

    pendingRemove?.let { id ->
        ConfirmDialog(
            title = "Xóa ảnh?",
            message = "Ảnh sẽ bị xóa khỏi ghi chú và không khôi phục được.",
            confirmText = "Xóa",
            onConfirm = { onRemove(id); pendingRemove = null },
            onDismiss = { pendingRemove = null },
            isDestructive = true
        )
    }
}