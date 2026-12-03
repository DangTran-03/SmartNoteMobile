package com.example.smartnote.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.smartnote.data.local.dao.NoteDao
import com.example.smartnote.data.local.entity.NoteEntity
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.NoteListRow
import com.example.smartnote.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class NoteRepository(private val noteDao: NoteDao) {

    suspend fun setPinned(id: Long, value: Boolean) = noteDao.setPinned(id, value)
    suspend fun setFavorite(id: Long, value: Boolean) = noteDao.setFavorite(id, value)
    suspend fun setArchived(id: Long, value: Boolean) = noteDao.setArchived(id, value)
    suspend fun moveToTrash(id: Long) = noteDao.setDeletedAt(id, System.currentTimeMillis())
    suspend fun restore(id: Long) = noteDao.setDeletedAt(id, null)

    suspend fun deleteForever(id: Long) = noteDao.deleteTrashedById(id)

    suspend fun emptyTrash() = noteDao.deleteAllTrashed()

    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)

    fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeById(id)

    fun observeTags(noteId: Long): Flow<List<TagEntity>> = noteDao.observeTagsOfNote(noteId)
    suspend fun getTagIds(noteId: Long): List<Long> = noteDao.getTagIds(noteId)

    suspend fun setCategory(id: Long, categoryId: Long?) = noteDao.setCategory(id, categoryId)

    suspend fun createNote(
        title: String, content: String, categoryId: Long?, tagIds: Set<Long>
    ): Long {
        val now = System.currentTimeMillis()
        return noteDao.insertWithTags(
            NoteEntity(
                title = title, content = content, categoryId = categoryId,
                createdAt = now, updatedAt = now
            ),
            tagIds.toList()
        )
    }

    suspend fun updateNote(
        id: Long, title: String, content: String, categoryId: Long?, tagIds: Set<Long>
    ) {
        noteDao.updateWithTags(
            id, title, content, categoryId, System.currentTimeMillis(), tagIds.toList()
        )
    }

    fun observeNotes(query: NoteQuery): Flow<List<NoteListItem>> =
        noteDao.observeList(buildListQuery(query)).map { rows -> rows.map { it.toItem() } }

    fun observeCount(scope: NoteScope): Flow<Int> =
        noteDao.observeCount(buildCountQuery(NoteQuery(scope = scope)))

    fun observeCounts(): Flow<NoteCounts> = combine(
        observeCount(NoteScope.ALL), observeCount(NoteScope.FAVORITES),
        observeCount(NoteScope.ARCHIVED), observeCount(NoteScope.TRASH)
    ) { all, fav, arch, trash -> NoteCounts(all, fav, arch, trash) }

    // ---- Hàm dựng truy vấn: danh sách và số đếm dùng CHUNG buildWhere ----

    private fun buildWhere(q: NoteQuery, args: MutableList<Any>): String {
        val parts = mutableListOf<String>()
        parts += when (q.scope) {
            NoteScope.ALL -> "n.deleted_at IS NULL AND n.is_archived = 0"
            NoteScope.FAVORITES -> "n.deleted_at IS NULL AND n.is_archived = 0 AND n.is_favorite = 1"
            NoteScope.ARCHIVED -> "n.deleted_at IS NULL AND n.is_archived = 1"
            NoteScope.TRASH -> "n.deleted_at IS NOT NULL"
        }
        q.categoryId?.let { parts += "n.category_id = ?"; args += it } //Them ngay sau dong nay
        if (q.tagIds.isNotEmpty()) {
            val placeholders = q.tagIds.joinToString(",") { "?" }
            // Khớp BẤT KỲ thẻ nào được chọn; ghi chú khóa không khớp theo thẻ (tránh lộ thẻ của ghi chú khóa)
            parts += "n.lock_hash IS NULL AND EXISTS (SELECT 1 FROM note_tags nt2 " +
                    "WHERE nt2.note_id = n.id AND nt2.tag_id IN ($placeholders))"
            args.addAll(q.tagIds)
        }
        return parts.joinToString(" AND ")
    }

    private fun buildCountQuery(q: NoteQuery): SimpleSQLiteQuery {
        val args = mutableListOf<Any>()
        val where = buildWhere(q, args)
        return SimpleSQLiteQuery("SELECT COUNT(*) FROM notes n WHERE $where", args.toTypedArray())
    }

    private fun buildListQuery(q: NoteQuery): SimpleSQLiteQuery {
        val args = mutableListOf<Any>()
        val where = buildWhere(q, args)
        val column = when (q.sort.field) {          // chỉ nhận giá trị từ enum, không ghép chuỗi người dùng nhập
            SortField.UPDATED_AT -> "n.updated_at"
            SortField.CREATED_AT -> "n.created_at"
            SortField.TITLE -> "n.title"
        }
        val direction = if (q.sort.ascending) "ASC" else "DESC"
        val orderBy = if (q.scope == NoteScope.TRASH) "n.deleted_at DESC"
        else "n.is_pinned DESC, $column $direction"
        val limitValue = q.limit
        val limitSql = if (limitValue != null) { args += limitValue; " LIMIT ?" } else ""

        // Ghi chú khóa (lock_hash khác null): preview rỗng, không trả tag.
        val sql = """
            SELECT n.id AS id, n.title AS title,
                   CASE WHEN n.lock_hash IS NULL THEN substr(n.content, 1, 200) ELSE '' END AS preview,
                   c.name AS category_name,
                   n.category_id AS category_id,
                   CASE WHEN n.lock_hash IS NULL THEN
                        (SELECT GROUP_CONCAT(t.name, char(31)) FROM note_tags nt
                         JOIN tags t ON t.id = nt.tag_id WHERE nt.note_id = n.id)
                   END AS tag_names,
                   n.is_pinned AS is_pinned, n.is_favorite AS is_favorite,
                   CASE WHEN n.lock_hash IS NOT NULL THEN 1 ELSE 0 END AS is_locked,
                   n.updated_at AS updated_at
            FROM notes n
            LEFT JOIN categories c ON c.id = n.category_id
            WHERE $where
            ORDER BY $orderBy, n.id DESC$limitSql
        """.trimIndent()
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }

    private fun NoteListRow.toItem() = NoteListItem(
        id = id, title = title, preview = preview, categoryName = categoryName,
        tags = tagNames?.split('\u001F')?.filter { it.isNotBlank() } ?: emptyList(),
        isPinned = isPinned, isFavorite = isFavorite, isLocked = isLocked, updatedAt = updatedAt,
        categoryId = categoryId
    )
}