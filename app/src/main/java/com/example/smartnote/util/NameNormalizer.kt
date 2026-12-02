package com.example.smartnote.util

import java.text.Normalizer
import java.util.Locale

fun normalizeName(name: String): String =
    Normalizer.normalize(name.trim().replace(Regex("\\s+"), " "), Normalizer.Form.NFC)
        .lowercase(Locale.ROOT)