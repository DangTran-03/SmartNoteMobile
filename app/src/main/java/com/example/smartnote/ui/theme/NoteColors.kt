package com.example.smartnote.ui.theme

/** Một lựa chọn màu ghi chú. hex = null nghĩa là "Không màu" (nền thẻ mặc định). */
data class NoteColorOption(val name: String, val hex: String?)

val NoteColorOptions = listOf(
    NoteColorOption("Không màu", null),
    NoteColorOption("Vàng", "#FEF3C7"),
    NoteColorOption("Hồng", "#FCE7F3"),
    NoteColorOption("Xanh lá", "#DCFCE7"),
    NoteColorOption("Xanh dương", "#DBEAFE"),
    NoteColorOption("Tím", "#EDE9FE"),
    NoteColorOption("Cam", "#FFEDD5")
)

/** Tên màu để hiện trên chip; trả về null nếu không màu. */
fun noteColorName(hex: String?): String? =
    if (hex == null) null else NoteColorOptions.firstOrNull { it.hex == hex }?.name