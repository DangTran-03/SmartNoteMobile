package com.example.smartnote.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.smartnote.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SearchHistoryDao {

    @Query("SELECT * FROM search_history ORDER BY searched_at DESC LIMIT 10")
    abstract fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Query("UPDATE search_history SET searched_at = :time WHERE `query` = :text")
    abstract suspend fun touch(text: String, time: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(entity: SearchHistoryEntity): Long

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY searched_at DESC LIMIT 10)")
    abstract suspend fun trimToTen()

    @Query("DELETE FROM search_history WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM search_history")
    abstract suspend fun clear()

    /** Cụm cũ: chỉ cập nhật searched_at. Cụm mới: thêm rồi cắt còn 10. */
    @Transaction
    open suspend fun record(text: String, time: Long) {
        if (touch(text, time) == 0) {
            insert(SearchHistoryEntity(query = text, searchedAt = time))
            trimToTen()
        }
    }
}