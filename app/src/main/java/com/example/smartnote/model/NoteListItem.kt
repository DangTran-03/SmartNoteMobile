package com.example.smartnote.model

data class NoteListItem(
    val id: Long,
    val title: String,
    val preview: String,
    val categoryName: String?,
    val tags: List<String>,
    val isPinned: Boolean,
    val isFavorite: Boolean,
    val isLocked: Boolean,
    val updatedAt: Long,
    val categoryId: Long? = null,
    val noteColor: String? = null      // dùng để đánh dấu ✓ trong sheet Đổi danh mục
)
data class NoteCounts(val all: Int, val favorites: Int, val archived: Int, val trash: Int) {
    val isEverythingEmpty get() = all == 0 && archived == 0 && trash == 0
}