package com.example.smartnote.model

enum class NoteScope { ALL, FAVORITES, ARCHIVED, TRASH }
enum class SortField { UPDATED_AT, CREATED_AT, TITLE }

data class SortOption(val field: SortField = SortField.UPDATED_AT, val ascending: Boolean = false)

data class NoteQuery(
    val tagIds: Set<Long> = emptySet(),
    val scope: NoteScope = NoteScope.ALL,
    val categoryId: Long? = null,
    val sort: SortOption = SortOption(),
    val limit: Int? = null,
    val search: String = ""
)