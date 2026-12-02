package com.example.smartnote.ui.components

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import com.example.smartnote.model.SortField
import com.example.smartnote.model.SortOption
import com.example.smartnote.ui.theme.PrimaryBlue

private data class SortChoice(val label: String, val option: SortOption)

private val sortChoices = listOf(
    SortChoice("Mới cập nhật", SortOption(SortField.UPDATED_AT, ascending = false)),
    SortChoice("Mới tạo", SortOption(SortField.CREATED_AT, ascending = false)),
    SortChoice("Cũ nhất", SortOption(SortField.CREATED_AT, ascending = true)),
    SortChoice("Tiêu đề A → Z", SortOption(SortField.TITLE, ascending = true)),
    SortChoice("Tiêu đề Z → A", SortOption(SortField.TITLE, ascending = false))
)

@Composable
fun SortMenu(
    expanded: Boolean,
    current: SortOption,
    onSelect: (SortOption) -> Unit,
    onDismiss: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        sortChoices.forEach { choice ->
            DropdownMenuItem(
                text = { Text(choice.label) },
                trailingIcon = {
                    if (choice.option == current) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryBlue)
                    }
                },
                onClick = {
                    onSelect(choice.option)
                    onDismiss()
                }
            )
        }
    }
}