package com.example.smartnote.data.repository

import com.example.smartnote.data.local.dao.TagDao
import com.example.smartnote.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

class TagRepository(private val tagDao: TagDao) {
    fun observeAll(): Flow<List<TagEntity>> = tagDao.observeAll()
}