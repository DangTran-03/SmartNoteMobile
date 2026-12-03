package com.example.smartnote.data.local.relation

import androidx.room.ColumnInfo

/** Hai cột khóa của một ghi chú, đọc riêng để không kéo cả nội dung ra. */
data class LockInfo(
    @ColumnInfo(name = "lock_hash") val lockHash: String?,
    @ColumnInfo(name = "lock_salt") val lockSalt: String?
)