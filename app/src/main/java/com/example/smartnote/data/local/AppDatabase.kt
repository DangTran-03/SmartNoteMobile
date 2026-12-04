package com.example.smartnote.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.smartnote.data.local.dao.AttachmentDao
import com.example.smartnote.data.local.dao.CategoryDao
import com.example.smartnote.data.local.dao.NoteDao
import com.example.smartnote.data.local.dao.SearchHistoryDao
import com.example.smartnote.data.local.dao.TagDao
import com.example.smartnote.data.local.entity.*

@Database(
    entities = [
        NoteEntity::class, CategoryEntity::class, TagEntity::class, NoteTagCrossRef::class,
        ChecklistItemEntity::class, AttachmentEntity::class, ReminderEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao

    abstract fun searchHistoryDao(): SearchHistoryDao

    abstract fun attachmentDao(): AttachmentDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "smart_note.db").build()
    }
}