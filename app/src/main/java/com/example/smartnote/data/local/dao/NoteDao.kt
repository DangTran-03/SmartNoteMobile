package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.smartnote.data.local.entity.*
import com.example.smartnote.data.local.relation.NoteListRow
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    // SQL được Repository dựng sẵn; observedEntities cho Room biết bảng nào thay đổi thì phát lại Flow.
    @RawQuery(observedEntities = [NoteEntity::class, CategoryEntity::class, TagEntity::class, NoteTagCrossRef::class])
    fun observeList(query: SupportSQLiteQuery): Flow<List<NoteListRow>>

    @RawQuery(observedEntities = [NoteEntity::class])
    fun observeCount(query: SupportSQLiteQuery): Flow<Int>

    @Query("UPDATE notes SET is_pinned = :value WHERE id = :id")
    suspend fun setPinned(id: Long, value: Boolean)

    @Query("UPDATE notes SET is_favorite = :value WHERE id = :id")
    suspend fun setFavorite(id: Long, value: Boolean)

    @Query("UPDATE notes SET is_archived = :value WHERE id = :id")
    suspend fun setArchived(id: Long, value: Boolean)

    @Query("UPDATE notes SET deleted_at = :deletedAt WHERE id = :id")
    suspend fun setDeletedAt(id: Long, deletedAt: Long?)

    @Query("DELETE FROM notes WHERE id = :id AND deleted_at IS NOT NULL")
    suspend fun deleteTrashedById(id: Long)

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL")
    suspend fun deleteAllTrashed()

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    // Chỉ cập nhật 3 cột cần thiết để không ghi đè nhầm các cột khác (khóa, màu, ghim...)
    @Query("UPDATE notes SET title = :title, content = :content, updated_at = :updatedAt WHERE id = :id AND deleted_at IS NULL")
    suspend fun updateTitleContent(id: Long, title: String, content: String, updatedAt: Long)

    @Insert suspend fun insert(note: NoteEntity): Long
    @Insert suspend fun insertTagLinks(links: List<NoteTagCrossRef>)
}