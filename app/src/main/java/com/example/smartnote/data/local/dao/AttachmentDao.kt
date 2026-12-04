package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.smartnote.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Insert
    suspend fun insert(attachment: AttachmentEntity): Long

    @Query("SELECT * FROM attachments WHERE note_id = :noteId ORDER BY id")
    fun observeByNote(noteId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT COUNT(*) FROM attachments WHERE note_id = :noteId")
    suspend fun countByNote(noteId: Long): Int

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getById(id: Long): AttachmentEntity?

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: Long)

    // Chỉ trả đường dẫn khi ghi chú đang nằm trong thùng rác (khớp điều kiện của deleteTrashedById)
    @Query(
        "SELECT a.file_path FROM attachments a INNER JOIN notes n ON n.id = a.note_id " +
                "WHERE n.id = :noteId AND n.deleted_at IS NOT NULL"
    )
    suspend fun pathsOfTrashedNote(noteId: Long): List<String>

    @Query(
        "SELECT a.file_path FROM attachments a INNER JOIN notes n ON n.id = a.note_id " +
                "WHERE n.deleted_at IS NOT NULL"
    )
    suspend fun pathsOfAllTrashed(): List<String>
}