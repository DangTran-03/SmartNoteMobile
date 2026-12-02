package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.smartnote.data.local.entity.CategoryEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Insert suspend fun insert(category: CategoryEntity): Long

    // Điều kiện đếm giống scope ALL của NoteQuery (chưa xóa, chưa lưu trữ) để số khớp danh sách.
    @Query("""
        SELECT c.id AS id, c.name AS name, c.color AS color, COUNT(n.id) AS note_count
        FROM categories c
        LEFT JOIN notes n ON n.category_id = c.id AND n.deleted_at IS NULL AND n.is_archived = 0
        GROUP BY c.id
        ORDER BY c.id
    """)
    fun observeWithCounts(): Flow<List<CategoryWithCount>>
}