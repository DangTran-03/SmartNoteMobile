package com.example.smartnote.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.data.local.relation.TagWithCount
import com.example.smartnote.ui.common.UiState
import com.example.smartnote.ui.components.CategoryColorOptions
import com.example.smartnote.ui.components.ConfirmDialog
import com.example.smartnote.ui.components.LoadingSkeleton
import com.example.smartnote.ui.components.NameDialog
import com.example.smartnote.ui.components.StateMessage
import com.example.smartnote.ui.theme.CardBackground
import com.example.smartnote.ui.theme.ErrorRed
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.MainText
import com.example.smartnote.ui.theme.PrimaryBlue
import com.example.smartnote.ui.theme.SecondaryText
import com.example.smartnote.util.toComposeColor

/** Form đang mở: item = null là tạo mới. */
private sealed interface Form {
    data class Cat(val item: CategoryWithCount?) : Form
    data class Tag(val item: TagWithCount?) : Form
}

@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var form by remember { mutableStateOf<Form?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryWithCount?>(null) }
    var tagToDelete by remember { mutableStateOf<TagWithCount?>(null) }
    val openForm: (Form) -> Unit = { viewModel.clearError(); form = it }

    Column(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
            .statusBarsPadding()
    ) {
        Text(
            text = "Danh mục & thẻ",
            color = MainText,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        when (val s = state) {
            is UiState.Loading -> LoadingSkeleton()
            is UiState.Empty -> Unit
            is UiState.Error -> StateMessage(
                title = "Không tải được dữ liệu",
                message = s.message,
                buttonText = "Thử lại",
                onButtonClick = viewModel::retry
            )
            is UiState.Content -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "header-cat") {
                    SectionHeader("Danh mục", "Thêm danh mục") { openForm(Form.Cat(null)) }
                }
                if (s.data.categories.isEmpty()) {
                    item(key = "empty-cat") { EmptyHint("Chưa có danh mục nào.") }
                }
                items(s.data.categories, key = { "c${it.id}" }) { c ->
                    ManageRow(
                        dot = c.color.toComposeColor(),
                        name = c.name,
                        count = c.noteCount,
                        onEdit = { openForm(Form.Cat(c)) },
                        onDelete = { categoryToDelete = c }
                    )
                }
                item(key = "header-tag") {
                    SectionHeader("Thẻ", "Thêm thẻ") { openForm(Form.Tag(null)) }
                }
                if (s.data.tags.isEmpty()) {
                    item(key = "empty-tag") { EmptyHint("Chưa có thẻ nào.") }
                }
                items(s.data.tags, key = { "t${it.id}" }) { t ->
                    ManageRow(
                        dot = null,
                        name = t.name,
                        count = t.noteCount,
                        onEdit = { openForm(Form.Tag(t)) },
                        onDelete = { tagToDelete = t }
                    )
                }
            }
        }
    }

    form?.let { f ->
        when (f) {
            is Form.Cat -> NameDialog(
                title = if (f.item == null) "Danh mục mới" else "Sửa danh mục",
                initialName = f.item?.name.orEmpty(),
                colorOptions = CategoryColorOptions,
                initialColor = f.item?.color,
                errorMessage = viewModel.formError,
                isWorking = viewModel.working,
                onConfirm = { name, color ->
                    viewModel.submitCategory(
                        f.item?.id, name, color ?: CategoryColorOptions.first()
                    ) { form = null }
                },
                onDismiss = { viewModel.clearError(); form = null }
            )
            is Form.Tag -> NameDialog(
                title = if (f.item == null) "Thẻ mới" else "Đổi tên thẻ",
                initialName = f.item?.name.orEmpty(),
                colorOptions = null,
                initialColor = null,
                errorMessage = viewModel.formError,
                isWorking = viewModel.working,
                onConfirm = { name, _ ->
                    viewModel.submitTag(f.item?.id, name) { form = null }
                },
                onDismiss = { viewModel.clearError(); form = null }
            )
        }
    }

    categoryToDelete?.let { c ->
        ConfirmDialog(
            title = "Xóa danh mục?",
            message = "Danh mục \"${c.name}\" sẽ bị xóa. Các ghi chú trong đó được giữ nguyên và chuyển về \"Chưa phân loại\".",
            confirmText = "Xóa danh mục",
            isDestructive = true,
            onConfirm = { viewModel.deleteCategory(c.id); categoryToDelete = null },
            onDismiss = { categoryToDelete = null }
        )
    }

    tagToDelete?.let { t ->
        ConfirmDialog(
            title = "Xóa thẻ?",
            message = "Thẻ \"${t.name}\" sẽ bị gỡ khỏi tất cả ghi chú đang dùng nó. Ghi chú vẫn được giữ nguyên.",
            confirmText = "Xóa thẻ",
            isDestructive = true,
            onConfirm = { viewModel.deleteTag(t.id); tagToDelete = null },
            onDismiss = { tagToDelete = null }
        )
    }
}

@Composable
private fun SectionHeader(title: String, addLabel: String, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = SecondaryText,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onAdd) {
            Icon(Icons.Filled.Add, contentDescription = addLabel, tint = PrimaryBlue)
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, color = SecondaryText, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun ManageRow(
    dot: Color?,
    name: String,
    count: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(CardBackground, RoundedCornerShape(14.dp))
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) {
            Box(Modifier.size(12.dp).background(dot, CircleShape))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(name, color = MainText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count ghi chú", color = SecondaryText, fontSize = 12.sp)
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, contentDescription = "Sửa $name", tint = SecondaryText)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, contentDescription = "Xóa $name", tint = ErrorRed)
        }
    }
}