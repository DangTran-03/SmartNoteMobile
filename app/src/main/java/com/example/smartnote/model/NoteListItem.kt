package com.example.smartnote.model

data class NoteListItem(
    val id: Long,
    val title: String,
    val preview: String,          // rỗng nếu ghi chú bị khóa
    val categoryName: String?,
    val tags: List<String>,       // rỗng nếu ghi chú bị khóa
    val isPinned: Boolean,
    val isFavorite: Boolean,
    val isLocked: Boolean,
    val updatedAt: Long
)

data class NoteCounts(val all: Int, val favorites: Int, val archived: Int, val trash: Int) {
    val isEverythingEmpty get() = all == 0 && archived == 0 && trash == 0
}