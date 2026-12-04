package com.example.smartnote.data.repository

import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.smartnote.data.local.dao.AttachmentDao
import com.example.smartnote.data.local.dao.NoteDao
import com.example.smartnote.data.local.entity.AttachmentEntity
import com.example.smartnote.data.local.entity.ChecklistItemEntity
import com.example.smartnote.data.local.entity.NoteEntity
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.NoteListRow
import com.example.smartnote.data.storage.AttachmentStorage
import com.example.smartnote.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import com.example.smartnote.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.smartnote.util.LikeEscape
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

class NoteRepository(private val noteDao: NoteDao,
                     private val attachmentDao: AttachmentDao,
                     private val storage: AttachmentStorage
) {
    suspend fun setPinned(id: Long, value: Boolean) = noteDao.setPinned(id, value)
    suspend fun setFavorite(id: Long, value: Boolean) = noteDao.setFavorite(id, value)
    suspend fun setArchived(id: Long, value: Boolean) = noteDao.setArchived(id, value)
    suspend fun moveToTrash(id: Long) = noteDao.setDeletedAt(id, System.currentTimeMillis())
    suspend fun restore(id: Long) = noteDao.setDeletedAt(id, null)
    suspend fun deleteForever(id: Long) {
        val paths = attachmentDao.pathsOfTrashedNote(id)
        noteDao.deleteTrashedById(id)
        paths.forEach(storage::delete)
    }
    suspend fun emptyTrash() {
        val paths = attachmentDao.pathsOfAllTrashed()
        noteDao.deleteAllTrashed()
        paths.forEach(storage::delete)
    }
    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)
    fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeById(id)
    fun observeTags(noteId: Long): Flow<List<TagEntity>> = noteDao.observeTagsOfNote(noteId)
    suspend fun getTagIds(noteId: Long): List<Long> = noteDao.getTagIds(noteId)
    suspend fun setCategory(id: Long, categoryId: Long?) = noteDao.setCategory(id, categoryId)
    // ---- Checklist ----
    fun observeChecklist(noteId: Long): Flow<List<ChecklistItemEntity>> = noteDao.observeChecklist(noteId)
    suspend fun getChecklist(noteId: Long): List<ChecklistItemEntity> = noteDao.getChecklist(noteId)
    suspend fun setChecklistItemDone(id: Long, done: Boolean) = noteDao.setChecklistItemDone(id, done)
    suspend fun createNote(
        title: String, content: String, categoryId: Long?, noteColor: String?, tagIds: Set<Long>,
        checklist: List<ChecklistEntry> = emptyList()
    ): Long {
        val now = System.currentTimeMillis()
        return noteDao.insertWithTags(
            NoteEntity(
                title = title, content = content, categoryId = categoryId, noteColor = noteColor,
                createdAt = now, updatedAt = now
            ),
            tagIds.toList(),
            checklist.toEntities()
        )
    }
    suspend fun updateNote(
        id: Long, title: String, content: String, categoryId: Long?, noteColor: String?, tagIds: Set<Long>,
        checklist: List<ChecklistEntry> = emptyList()
    ) {
        noteDao.updateWithTags(
            id, title, content, categoryId, noteColor, System.currentTimeMillis(),
            tagIds.toList(), checklist.toEntities()
        )
    }

    /** Lưu hoặc xóa (null) tóm tắt AI. Không đổi updated_at; bị bỏ qua nếu ghi chú đã khóa. */
    suspend fun setSummary(id: Long, summary: String?) = noteDao.setSummary(id, summary)

    // ---- Ảnh đính kèm (8b) ----
    private val attachmentMutex = Mutex()

    fun observeAttachments(noteId: Long): Flow<List<AttachmentEntity>> = attachmentDao.observeByNote(noteId)

    fun attachmentFile(a: AttachmentEntity): File = storage.file(a.filePath)

    /** Trả câu báo lỗi, hoặc null nếu thành công. Không đổi updated_at. */
    suspend fun addAttachment(noteId: Long, uri: Uri): String? = attachmentMutex.withLock {
        val note = noteDao.getById(noteId)
        if (note == null || note.deletedAt != null) return@withLock "Không tìm thấy ghi chú."
        if (attachmentDao.countByNote(noteId) >= MAX_ATTACHMENTS) {
            return@withLock "Mỗi ghi chú tối đa $MAX_ATTACHMENTS ảnh."
        }
        val stored = storage.import(uri)
            ?: return@withLock "Không thêm được ảnh (ảnh lỗi hoặc lớn hơn 20 MB)."
        try {
            attachmentDao.insert(
                AttachmentEntity(
                    noteId = noteId, filePath = stored.path, fileType = stored.mime,
                    createdAt = System.currentTimeMillis()
                )
            )
            null
        } catch (e: CancellationException) {
            storage.delete(stored.path)
            throw e
        } catch (e: Exception) {
            storage.delete(stored.path)
            "Không lưu được ảnh."
        }
    }

    suspend fun removeAttachment(id: Long) {
        val a = attachmentDao.getById(id) ?: return
        attachmentDao.deleteById(id)
        storage.delete(a.filePath)
    }

    companion object {
        const val MAX_ATTACHMENTS = 5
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
        val keyword = q.search.trim()
        if (keyword.isNotEmpty()) {
            val pattern = "%" + LikeEscape.escape(keyword) + "%"
            // Ghi chú khóa chỉ khớp theo tiêu đề, không khớp nội dung
            parts += "(n.title LIKE ? ESCAPE '\\' OR (n.lock_hash IS NULL AND n.content LIKE ? ESCAPE '\\'))"
            args += pattern
            args += pattern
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
                   n.note_color AS note_color,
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

    // ---- Khóa ghi chú ----
    private fun requireValidPassword(password: String) {
        require(password.length in PasswordHasher.MIN_PASSWORD_LENGTH..PasswordHasher.MAX_PASSWORD_LENGTH) {
            "Mật khẩu phải từ ${PasswordHasher.MIN_PASSWORD_LENGTH} đến ${PasswordHasher.MAX_PASSWORD_LENGTH} ký tự"
        }
    }

    /** Đặt khóa lần đầu. Ghi chú đã khóa thì phải dùng changeLockPassword (cần mật khẩu cũ). */
    suspend fun lockNote(id: Long, password: String) {
        requireValidPassword(password)
        check(noteDao.getLockInfo(id)?.lockHash == null) { "Ghi chú đã được khóa" }
        val hashed = withContext(Dispatchers.Default) { PasswordHasher.hash(password) }
        noteDao.setLock(id, hashed.hash, hashed.salt)
    }

    /** true nếu mật khẩu đúng. Ghi chú không khóa hoặc không tồn tại thì trả false. */
    suspend fun verifyPassword(id: Long, password: String): Boolean {
        val info = noteDao.getLockInfo(id) ?: return false
        val hash = info.lockHash ?: return false
        val salt = info.lockSalt ?: return false
        return withContext(Dispatchers.Default) { PasswordHasher.verify(password, hash, salt) }
    }

    /** Gỡ khóa: cần mật khẩu hiện tại. Trả true nếu gỡ thành công. */
    suspend fun removeLock(id: Long, password: String): Boolean {
        if (!verifyPassword(id, password)) return false
        noteDao.setLock(id, null, null)
        return true
    }

    /** Đổi mật khẩu: cần mật khẩu cũ. Trả true nếu đổi thành công. */
    suspend fun changeLockPassword(id: Long, oldPassword: String, newPassword: String): Boolean {
        requireValidPassword(newPassword)
        if (!verifyPassword(id, oldPassword)) return false
        val hashed = withContext(Dispatchers.Default) { PasswordHasher.hash(newPassword) }
        noteDao.setLock(id, hashed.hash, hashed.salt)
        return true
    }
    private fun List<ChecklistEntry>.toEntities() = mapIndexed { index, e ->
        ChecklistItemEntity(noteId = 0, content = e.content, isCompleted = e.isCompleted, position = index)
    }
    private fun NoteListRow.toItem() = NoteListItem(
        id = id, title = title, preview = preview, categoryName = categoryName,
        tags = tagNames?.split('\u001F')?.filter { it.isNotBlank() } ?: emptyList(),
        isPinned = isPinned, isFavorite = isFavorite, isLocked = isLocked, updatedAt = updatedAt,
        categoryId = categoryId, noteColor = noteColor
    )
}