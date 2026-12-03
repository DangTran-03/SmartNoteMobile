package com.example.smartnote.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.PasswordHasher

enum class LockMode { SET, CHANGE, REMOVE, UNLOCK }

/**
 * Hộp thoại mật khẩu dùng chung cho 4 chế độ.
 * - SET: mật khẩu mới + nhập lại
 * - CHANGE: mật khẩu hiện tại + mật khẩu mới + nhập lại
 * - REMOVE / UNLOCK: mật khẩu hiện tại
 * Kiểm tra định dạng (độ dài, khớp nhau) làm tại đây; kiểm tra ĐÚNG/SAI mật khẩu do ViewModel làm
 * rồi trả về errorMessage.
 */
@Composable
fun LockDialog(
    mode: LockMode,
    errorMessage: String?,
    isWorking: Boolean,
    onConfirm: (current: String, new: String) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember(mode) { mutableStateOf("") }
    var newPass by remember(mode) { mutableStateOf("") }
    var confirm by remember(mode) { mutableStateOf("") }
    var localError by remember(mode) { mutableStateOf<String?>(null) }

    val needsCurrent = mode != LockMode.SET
    val needsNew = mode == LockMode.SET || mode == LockMode.CHANGE
    val title = when (mode) {
        LockMode.SET -> "Khóa ghi chú"
        LockMode.CHANGE -> "Đổi mật khẩu"
        LockMode.REMOVE -> "Gỡ khóa"
        LockMode.UNLOCK -> "Ghi chú đã khóa"
    }
    val confirmText = when (mode) {
        LockMode.SET -> "Đặt khóa"
        LockMode.CHANGE -> "Đổi mật khẩu"
        LockMode.REMOVE -> "Gỡ khóa"
        LockMode.UNLOCK -> "Mở khóa"
    }

    fun submit() {
        if (needsCurrent && current.isEmpty()) {
            localError = "Hãy nhập mật khẩu."
            return
        }
        if (needsNew) {
            if (newPass.length !in PasswordHasher.MIN_PASSWORD_LENGTH..PasswordHasher.MAX_PASSWORD_LENGTH) {
                localError = "Mật khẩu phải từ ${PasswordHasher.MIN_PASSWORD_LENGTH} " +
                        "đến ${PasswordHasher.MAX_PASSWORD_LENGTH} ký tự."
                return
            }
            if (newPass != confirm) {
                localError = "Hai mật khẩu không khớp."
                return
            }
        }
        localError = null
        onConfirm(current, newPass)
    }

    AlertDialog(
        // Chạm ra ngoài không đóng, tránh thoát nhầm khi đang nhập mật khẩu
        onDismissRequest = { if (!isWorking) onDismiss() },
        properties = DialogProperties(dismissOnClickOutside = false),
        shape = RoundedCornerShape(18.dp),
        containerColor = CardBackground,
        title = { Text(title, fontWeight = FontWeight.SemiBold, color = MainText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == LockMode.UNLOCK) {
                    Text("Nhập mật khẩu để xem ghi chú.", fontSize = 14.sp, color = SecondaryText)
                }
                if (needsCurrent) {
                    PasswordField(
                        value = current,
                        onValueChange = { current = it; localError = null },
                        label = if (mode == LockMode.CHANGE) "Mật khẩu hiện tại" else "Mật khẩu"
                    )
                }
                if (needsNew) {
                    PasswordField(
                        value = newPass,
                        onValueChange = { newPass = it; localError = null },
                        label = if (mode == LockMode.CHANGE) "Mật khẩu mới" else "Mật khẩu"
                    )
                    PasswordField(
                        value = confirm,
                        onValueChange = { confirm = it; localError = null },
                        label = "Nhập lại mật khẩu"
                    )
                }
                if (mode == LockMode.SET) {
                    Text(
                        "Không có cách khôi phục. Quên mật khẩu thì không mở lại được ghi chú này.",
                        fontSize = 13.sp,
                        color = SecondaryText
                    )
                }
                (localError ?: errorMessage)?.let {
                    Text(it, fontSize = 13.sp, color = ErrorRed)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = ::submit, enabled = !isWorking) {
                Text(confirmText, color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) {
                Text("Hủy", color = SecondaryText)
            }
        }
    )
}

@Composable
private fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}