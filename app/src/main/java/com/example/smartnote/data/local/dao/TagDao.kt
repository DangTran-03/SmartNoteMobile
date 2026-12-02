package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.smartnote.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Insert suspend fun insert(tag: TagEntity): Long

    @Query("SELECT * FROM tags ORDER BY name_key ASC")
    fun observeAll(): Flow<List<TagEntity>>
}