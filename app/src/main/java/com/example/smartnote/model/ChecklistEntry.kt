package com.example.smartnote.model

/** Một mục checklist đã chuẩn hóa (đã trim, không rỗng) để truyền xuống tầng dữ liệu. */
data class ChecklistEntry(val content: String, val isCompleted: Boolean)