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

    /** Số danh mục khác (id != excludeId) đang dùng name_key này. Tạo mới thì truyền excludeId = 0. */
    @Query("SELECT COUNT(*) FROM categories WHERE name_key = :key AND id != :excludeId")
    suspend fun countByKey(key: String, excludeId: Long): Int

    @Query("UPDATE categories SET name = :name, name_key = :key, color = :color WHERE id = :id")
    suspend fun updateFields(id: Long, name: String, key: String, color: String)

    // notes.category_id là FK SET NULL: ghi chú giữ nguyên, về "Chưa phân loại"
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}