package com.example.smartnote.util

/** Đếm từ bằng cách tách theo khoảng trắng (tiếng Việt: mỗi âm tiết cách nhau một dấu cách). */
fun countWords(text: String): Int =
    if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size