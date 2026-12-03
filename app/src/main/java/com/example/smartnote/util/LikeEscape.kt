package com.example.smartnote.util

object LikeEscape {
    /** Thoát \ % _ để dùng với LIKE ... ESCAPE '\'. */
    fun escape(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}