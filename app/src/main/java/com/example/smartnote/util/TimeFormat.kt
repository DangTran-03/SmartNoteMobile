package com.example.smartnote.util

import android.os.Build
import androidx.annotation.RequiresApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@RequiresApi(Build.VERSION_CODES.O)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
@RequiresApi(Build.VERSION_CODES.O)
private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** Epoch mili-giây -> "hôm nay 09:15", "hôm qua 21:40" hoặc "05/12/2026 08:00". */
@RequiresApi(Build.VERSION_CODES.O)
fun formatUpdatedAt(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone)
    val today = LocalDate.now(zone)
    return when (dateTime.toLocalDate()) {
        today -> "hôm nay ${dateTime.format(timeFormatter)}"
        today.minusDays(1) -> "hôm qua ${dateTime.format(timeFormatter)}"
        else -> dateTime.format(dateTimeFormatter)
    }
}