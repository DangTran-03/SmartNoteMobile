package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.smartnote.data.local.entity.CategoryEntity
import com.example.smartnote.data.local.entity.NoteEntity
import com.example.smartnote.data.local.entity.NoteTagCrossRef
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.NoteListRow
import kotlinx.coroutines.flow.Flow

@Dao
abstract class NoteDao {
    // SQL được Repository dựng sẵn; observedEntities cho Room biết bảng nào thay đổi thì phát lại Flow.
    @RawQuery(observedEntities = [NoteEntity::class, CategoryEntity::class, TagEntity::class, NoteTagCrossRef::class])
    abstract fun observeList(query: SupportSQLiteQuery): Flow<List<NoteListRow>>

    @RawQuery(observedEntities = [NoteEntity::class])
    abstract fun observeCount(query: SupportSQLiteQuery): Flow<Int>

    @Query("UPDATE notes SET is_pinned = :value WHERE id = :id")
    abstract suspend fun setPinned(id: Long, value: Boolean)

    @Query("UPDATE notes SET is_favorite = :value WHERE id = :id")
    abstract suspend fun setFavorite(id: Long, value: Boolean)

    @Query("UPDATE notes SET is_archived = :value WHERE id = :id")
    abstract suspend fun setArchived(id: Long, value: Boolean)

    @Query("UPDATE notes SET deleted_at = :deletedAt WHERE id = :id")
    abstract suspend fun setDeletedAt(id: Long, deletedAt: Long?)

    @Query("DELETE FROM notes WHERE id = :id AND deleted_at IS NOT NULL")
    abstract suspend fun deleteTrashedById(id: Long)

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL")
    abstract suspend fun deleteAllTrashed()

    @Insert
    abstract suspend fun insert(note: NoteEntity): Long

    @Insert
    abstract suspend fun insertTagLinks(links: List<NoteTagCrossRef>)

    // ---- Giai đoạn 4 ----

    @Query("SELECT * FROM notes WHERE id = :id")
    abstract suspend fun getById(id: Long): NoteEntity?

    @Query("SELECT tag_id FROM note_tags WHERE note_id = :noteId")
    abstract suspend fun getTagIds(noteId: Long): List<Long>

    @Query("DELETE FROM note_tags WHERE note_id = :noteId")
    abstract suspend fun clearTagLinks(noteId: Long)

    @Query("SELECT * FROM notes WHERE id = :id")
    abstract fun observeById(id: Long): Flow<NoteEntity?>

    @Query(
        "SELECT t.* FROM tags t INNER JOIN note_tags nt ON nt.tag_id = t.id " +
                "WHERE nt.note_id = :noteId ORDER BY t.name_key"
    )
    abstract fun observeTagsOfNote(noteId: Long): Flow<List<TagEntity>>

    // Đổi danh mục từ menu: cố ý KHÔNG đổi updated_at (giống ghim, yêu thích, lưu trữ)
    @Query("UPDATE notes SET category_id = :categoryId WHERE id = :id AND deleted_at IS NULL")
    abstract suspend fun setCategory(id: Long, categoryId: Long?)

    // Cập nhật nội dung + danh mục; không đụng tới các cột khác (khóa, màu, ghim...)
    @Query(
        "UPDATE notes SET title = :title, content = :content, category_id = :categoryId, " +
                "updated_at = :updatedAt WHERE id = :id AND deleted_at IS NULL"
    )
    abstract suspend fun updateFields(
        id: Long, title: String, content: String, categoryId: Long?, updatedAt: Long
    )

    // Tạo ghi chú + liên kết thẻ trong MỘT giao dịch: hoặc cả hai thành công, hoặc không gì được ghi
    @Transaction
    open suspend fun insertWithTags(note: NoteEntity, tagIds: List<Long>): Long {
        val id = insert(note)
        if (tagIds.isNotEmpty()) insertTagLinks(tagIds.map { NoteTagCrossRef(id, it) })
        return id
    }

    // Sửa ghi chú + thay toàn bộ liên kết thẻ trong MỘT giao dịch
    @Transaction
    open suspend fun updateWithTags(
        id: Long, title: String, content: String, categoryId: Long?,
        updatedAt: Long, tagIds: List<Long>
    ) {
        updateFields(id, title, content, categoryId, updatedAt)
        clearTagLinks(id)
        if (tagIds.isNotEmpty()) insertTagLinks(tagIds.map { NoteTagCrossRef(id, it) })
    }
}