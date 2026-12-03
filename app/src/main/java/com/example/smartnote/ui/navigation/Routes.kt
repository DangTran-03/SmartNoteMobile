package com.example.smartnote.ui.navigation

import com.example.smartnote.model.NoteScope

object Routes {
    const val HOME = "home"
    const val NOTES = "notes"
    const val SEARCH = "search"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val TRASH = "trash"
    const val EDITOR = "editor"
    const val DETAIL = "detail"

    const val DETAIL_PATTERN = "detail/{noteId}"
    fun detailRoute(noteId: Long): String = "$DETAIL/$noteId"
    const val EDITOR_PATTERN = "editor?noteId={noteId}"
    fun editorRoute(noteId: Long? = null): String =
        if (noteId == null) EDITOR else "$EDITOR?noteId=$noteId"
    const val NOTES_PATTERN = "notes?scope={scope}"
    fun notesRoute(scope: NoteScope) = "notes?scope=${scope.name}"
}