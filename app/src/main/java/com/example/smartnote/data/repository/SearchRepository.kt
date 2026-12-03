package com.example.smartnote.data.repository

import com.example.smartnote.data.local.dao.SearchHistoryDao
import com.example.smartnote.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

class SearchRepository(private val dao: SearchHistoryDao) {

    fun observeRecent(): Flow<List<SearchHistoryEntity>> = dao.observeRecent()

    /** Chỉ ghi khi có chữ; cụm quá dài bị cắt còn 100 ký tự. */
    suspend fun record(query: String) {
        val text = query.trim().take(100)
        if (text.isNotEmpty()) dao.record(text, System.currentTimeMillis())
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.clear()
}