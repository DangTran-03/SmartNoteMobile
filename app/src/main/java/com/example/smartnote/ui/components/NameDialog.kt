package com.example.smartnote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.MAX_NAME_LENGTH
import com.example.smartnote.util.toComposeColor

/** Bảng màu cho danh mục. */
val CategoryColorOptions = listOf(
    "#2563EB", "#16A34A", "#F59E0B", "#DC2626",
    "#8B5CF6", "#EC4899", "#0EA5E9", "#64748B"
)

/**
 * Dialog nhập tên (danh mục hoặc thẻ). colorOptions = null thì không có phần chọn màu (dùng cho thẻ).
 * Kiểm tra rỗng/trùng do ViewModel làm rồi trả errorMessage.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NameDialog(
    title: String,
    initialName: String,
    colorOptions: List<String>?,
    initialColor: String?,
    errorMessage: String?,
    isWorking: Boolean,
    onConfirm: (name: String, color: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor ?: colorOptions?.firstOrNull()) }
    // Màu hiện có của danh mục có thể không nằm trong bảng màu: vẫn hiện để không bị mất
    val options = remember {
        if (colorOptions == null) emptyList() else (colorOptions + listOfNotNull(initialColor)).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        containerColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        title = { Text(title, color = MainText) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= MAX_NAME_LENGTH) name = it },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = { Text(errorMessage ?: "${name.length}/$MAX_NAME_LENGTH") },
                    shape = RoundedCornerShape(12.dp)
                )
                if (options.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Màu", color = SecondaryText)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        options.forEach { hex ->
                            val selected = hex == color
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(hex.toComposeColor())
                                    .then(
                                        if (selected) Modifier.border(BorderStroke(2.dp, PrimaryBlue), CircleShape)
                                        else Modifier
                                    )
                                    .clickable { color = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Đang chọn", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, color) }, enabled = !isWorking) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy", color = SecondaryText) }
        }
    )
}