package com.example.smartnote.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.smartnote.model.NoteListItem
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.SecondaryText
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteActionsSheet(
    note: NoteListItem,
    isArchivedView: Boolean,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeCategory: () -> Unit,
    onToggleArchive: () -> Unit,
    onTrash: () -> Unit,
    onDismiss: () -> Unit,
    // 4e-2b: null = không hiện dòng tương ứng (Detail chưa truyền thì không đổi gì)
    onLock: (() -> Unit)? = null,
    onChangePassword: (() -> Unit)? = null,
    onRemoveLock: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                color = SecondaryText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            ActionRow(
                icon = Icons.Outlined.PushPin,
                label = if (note.isPinned) "Bỏ ghim" else "Ghim"
            ) { onTogglePin(); onDismiss() }
            ActionRow(
                icon = if (note.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                label = if (note.isFavorite) "Bỏ yêu thích" else "Yêu thích"
            ) { onToggleFavorite(); onDismiss() }
            ActionRow(
                icon = Icons.Outlined.Folder,
                label = "Đổi danh mục"
            ) { onChangeCategory(); onDismiss() }
            ActionRow(
                icon = if (isArchivedView) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                label = if (isArchivedView) "Bỏ lưu trữ" else "Lưu trữ"
            ) { onToggleArchive(); onDismiss() }

            if (note.isLocked) {
                if (onChangePassword != null) {
                    ActionRow(icon = Icons.Outlined.Lock, label = "Đổi mật khẩu") {
                        onChangePassword(); onDismiss()
                    }
                }
                if (onRemoveLock != null) {
                    ActionRow(icon = Icons.Outlined.LockOpen, label = "Gỡ khóa") {
                        onRemoveLock(); onDismiss()
                    }
                }
            } else if (onLock != null) {
                ActionRow(icon = Icons.Outlined.Lock, label = "Khóa ghi chú") {
                    onLock(); onDismiss()
                }
            }

            ActionRow(
                icon = Icons.Outlined.Delete,
                label = "Chuyển vào thùng rác",
                color = ErrorRed
            ) { onTrash(); onDismiss() }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    color: Color = MainText,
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
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(16.dp))
        Text(label, color = color)
    }
}