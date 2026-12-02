package com.example.smartnote.data.repository

import com.example.smartnote.data.local.dao.CategoryDao
import com.example.smartnote.data.local.relation.CategoryWithCount
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val categoryDao: CategoryDao) {
    fun observeWithCounts(): Flow<List<CategoryWithCount>> = categoryDao.observeWithCounts()
}