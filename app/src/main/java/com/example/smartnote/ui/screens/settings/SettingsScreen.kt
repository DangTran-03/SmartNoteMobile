package com.example.smartnote.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.ui.components.ConfirmDialog
import com.example.smartnote.ui.theme.BorderColor
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.SecondaryText

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val gridView by viewModel.gridView.collectAsStateWithLifecycle()
    var showConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val versionName = remember { appVersionName(context) }

    LaunchedEffect(viewModel.message) {
        val text = viewModel.message ?: return@LaunchedEffect
        viewModel.consumeMessage()
        snackbarHostState.showSnackbar(text)
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Cài đặt", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MainText)

            SettingsSection("Hiển thị") {
                Text("Chế độ xem ghi chú", fontSize = 14.sp, color = SecondaryText)
                ModeRow("Danh sách", selected = !gridView) { viewModel.setGridView(false) }
                ModeRow("Lưới", selected = gridView) { viewModel.setGridView(true) }
            }

            SettingsSection("Dữ liệu") {
                Text(
                    "Xóa mọi ghi chú, danh mục, thẻ và lịch sử tìm kiếm trên máy này.",
                    fontSize = 14.sp, color = SecondaryText
                )
                Button(
                    onClick = { showConfirm = true },
                    enabled = !viewModel.clearing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(if (viewModel.clearing) "Đang xóa..." else "Xóa toàn bộ dữ liệu") }
            }

            Text(
                "Phiên bản ứng dụng: $versionName",
                fontSize = 13.sp, color = SecondaryText,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Xóa toàn bộ dữ liệu?",
            message = "Mọi ghi chú (kể cả trong Lưu trữ, Thùng rác và ghi chú đã khóa), danh mục, thẻ và lịch sử tìm kiếm sẽ bị xóa vĩnh viễn, không thể khôi phục. Dữ liệu mẫu cũng sẽ không được nạp lại.",
            confirmText = "Xóa tất cả",
            onConfirm = {
                showConfirm = false
                viewModel.clearAllData()
            },
            onDismiss = { showConfirm = false },
            isDestructive = true
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, BorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MainText)
            content()
        }
    }
}

@Composable
private fun ModeRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 15.sp, color = MainText)
    }
}

private fun appVersionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "—"
} catch (e: Exception) {
    "—"
}