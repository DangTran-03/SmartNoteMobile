package com.example.smartnote.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.smartnote.data.local.dao.TagDao
import com.example.smartnote.data.local.entity.TagEntity
import com.example.smartnote.data.local.relation.TagWithCount
import com.example.smartnote.util.cleanName
import com.example.smartnote.util.normalizeName
import com.example.smartnote.util.validateName
import kotlinx.coroutines.flow.Flow

class TagRepository(private val tagDao: TagDao) {

    fun observeAll(): Flow<List<TagEntity>> = tagDao.observeAll()

    fun observeWithCounts(): Flow<List<TagWithCount>> = tagDao.observeWithCounts()

    /** Trả về câu báo lỗi, hoặc null nếu thành công. */
    suspend fun create(name: String): String? {
        val clean = cleanName(name)
        validateName(clean)?.let { return it }
        val key = normalizeName(clean)
        if (tagDao.countByKey(key, 0L) > 0) return DUPLICATE
        return try {
            tagDao.insert(TagEntity(name = clean, nameKey = key, createdAt = System.currentTimeMillis()))
            null
        } catch (e: SQLiteConstraintException) {
            DUPLICATE
        }
    }

    /** Trả về id thẻ cùng tên (theo normalizeName), chưa có thì tạo mới. Tên không hợp lệ -> null. */
    suspend fun findOrCreateId(name: String): Long? {
        val clean = cleanName(name)
        if (validateName(clean) != null) return null
        val key = normalizeName(clean)
        tagDao.findIdByKey(key)?.let { return it }
        return try {
            tagDao.insert(TagEntity(name = clean, nameKey = key, createdAt = System.currentTimeMillis()))
        } catch (e: SQLiteConstraintException) {
            tagDao.findIdByKey(key)
        }
    }

    suspend fun rename(id: Long, name: String): String? {
        val clean = cleanName(name)
        validateName(clean)?.let { return it }
        val key = normalizeName(clean)
        if (tagDao.countByKey(key, id) > 0) return DUPLICATE
        return try {
            tagDao.updateFields(id, clean, key)
            null
        } catch (e: SQLiteConstraintException) {
            DUPLICATE
        }
    }

    suspend fun delete(id: Long) = tagDao.deleteById(id)

    private companion object {
        const val DUPLICATE = "Tên này đã tồn tại."
    }
}