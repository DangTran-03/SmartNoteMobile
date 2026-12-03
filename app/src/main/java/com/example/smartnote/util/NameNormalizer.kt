package com.example.smartnote.util

import java.text.Normalizer
import java.util.Locale

const val MAX_NAME_LENGTH = 30

/** Tên để hiển thị: trim, gộp khoảng trắng, NFC. */
fun cleanName(name: String): String =
    Normalizer.normalize(name.trim().replace(Regex("\\s+"), " "), Normalizer.Form.NFC)

/** Khóa để so trùng (name_key). */
fun normalizeName(name: String): String = cleanName(name).lowercase(Locale.ROOT)

/** Trả về câu báo lỗi, hoặc null nếu tên hợp lệ. Truyền vào tên đã qua cleanName. */
fun validateName(clean: String): String? = when {
    clean.isEmpty() -> "Tên không được để trống."
    clean.length > MAX_NAME_LENGTH -> "Tên tối đa $MAX_NAME_LENGTH ký tự."
    else -> null
}