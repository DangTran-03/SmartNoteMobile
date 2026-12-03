package com.example.smartnote.data.local.relation

import androidx.room.ColumnInfo

data class NoteListRow(
    val id: Long,
    val title: String,
    val preview: String,
    @ColumnInfo(name = "category_name") val categoryName: String?,
    @ColumnInfo(name = "tag_names") val tagNames: String?,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "is_locked") val isLocked: Boolean,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    @ColumnInfo(name = "note_color") val noteColor: String?
)

data class CategoryWithCount(
    val id: Long,
    val name: String,
    val color: String,
    @ColumnInfo(name = "note_count") val noteCount: Int
)