package com.example.smartnote.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText

/** Dialog xác nhận dùng chung. isDestructive = true thì nút xác nhận màu đỏ. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "Hủy",
    isDestructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = CardBackground,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MainText) },
        text = { Text(message, fontSize = 14.sp, color = SecondaryText) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmText,
                    color = if (isDestructive) ErrorRed else PrimaryBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissText, color = SecondaryText) }
        }
    )
}