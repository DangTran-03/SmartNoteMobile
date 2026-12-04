package com.example.smartnote.data.repository

import com.example.smartnote.data.local.AppDatabase
import com.example.smartnote.data.storage.AttachmentStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DataRepository(
    private val db: AppDatabase,
    private val storage: AttachmentStorage
) {
    /** Xóa mọi dòng của cả 8 bảng và toàn bộ file ảnh. KHÔNG đụng cờ seeded_v1 nên không nạp lại dữ liệu mẫu. */
    suspend fun clearAll() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        storage.deleteAll()
    }
}