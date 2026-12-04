package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.TagWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Insert suspend fun insert(tag: TagEntity): Long

    @Query("SELECT * FROM tags ORDER BY name_key ASC")
    fun observeAll(): Flow<List<TagEntity>>

    // Không đếm ghi chú đã xóa hoặc đã khóa (khớp bộ lọc theo thẻ)
    @Query("""
        SELECT t.id AS id, t.name AS name, COUNT(n.id) AS note_count
        FROM tags t
        LEFT JOIN note_tags nt ON nt.tag_id = t.id
        LEFT JOIN notes n ON n.id = nt.note_id AND n.deleted_at IS NULL AND n.lock_hash IS NULL
        GROUP BY t.id
        ORDER BY t.name_key ASC
    """)
    fun observeWithCounts(): Flow<List<TagWithCount>>

    @Query("SELECT COUNT(*) FROM tags WHERE name_key = :key AND id != :excludeId")
    suspend fun countByKey(key: String, excludeId: Long): Int

    @Query("UPDATE tags SET name = :name, name_key = :key WHERE id = :id")
    suspend fun updateFields(id: Long, name: String, key: String)

    // note_tags có CASCADE: thẻ tự được gỡ khỏi mọi ghi chú
    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT id FROM tags WHERE name_key = :key LIMIT 1")
    suspend fun findIdByKey(key: String): Long?
}