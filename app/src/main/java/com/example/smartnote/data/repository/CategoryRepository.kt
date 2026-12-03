package com.example.smartnote.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.smartnote.data.local.dao.CategoryDao
import com.example.smartnote.data.local.entity.CategoryEntity
import com.example.smartnote.data.local.relation.CategoryWithCount
import com.example.smartnote.util.cleanName
import com.example.smartnote.util.normalizeName
import com.example.smartnote.util.validateName
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val categoryDao: CategoryDao) {

    fun observeWithCounts(): Flow<List<CategoryWithCount>> = categoryDao.observeWithCounts()

    /** Trả về câu báo lỗi, hoặc null nếu thành công. */
    suspend fun create(name: String, color: String): String? {
        val clean = cleanName(name)
        validateName(clean)?.let { return it }
        val key = normalizeName(clean)
        if (categoryDao.countByKey(key, 0L) > 0) return DUPLICATE
        return try {
            categoryDao.insert(
                CategoryEntity(
                    name = clean, nameKey = key, color = color,
                    createdAt = System.currentTimeMillis()
                )
            )
            null
        } catch (e: SQLiteConstraintException) {
            DUPLICATE
        }
    }

    suspend fun update(id: Long, name: String, color: String): String? {
        val clean = cleanName(name)
        validateName(clean)?.let { return it }
        val key = normalizeName(clean)
        if (categoryDao.countByKey(key, id) > 0) return DUPLICATE
        return try {
            categoryDao.updateFields(id, clean, key, color)
            null
        } catch (e: SQLiteConstraintException) {
            DUPLICATE
        }
    }

    suspend fun delete(id: Long) = categoryDao.deleteById(id)

    private companion object {
        const val DUPLICATE = "Tên này đã tồn tại."
    }
}