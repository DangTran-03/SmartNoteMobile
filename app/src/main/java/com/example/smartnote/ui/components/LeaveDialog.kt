package com.example.smartnote.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText

@Composable
fun LeaveDialog(
    onSaveAndExit: () -> Unit,
    onDiscard: () -> Unit,
    onContinue: () -> Unit
) {
    // Chạm ngoài dialog hoặc bấm Back = Tiếp tục sửa (lựa chọn an toàn nhất)
    Dialog(onDismissRequest = onContinue) {
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Lưu thay đổi?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MainText)
                Text(
                    "Bạn có thay đổi chưa được lưu. Bạn muốn làm gì?",
                    fontSize = 14.sp, color = SecondaryText
                )
                Spacer(Modifier.padding(top = 6.dp))
                Button(
                    onClick = onSaveAndExit,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Lưu và thoát") }
                TextButton(
                    onClick = onDiscard,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Bỏ thay đổi", color = ErrorRed) }
                TextButton(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Tiếp tục sửa") }
            }
        }
    }
}