package com.example.smartnote.data.local.relation

import androidx.room.ColumnInfo

data class TagWithCount(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "note_count") val noteCount: Int
)