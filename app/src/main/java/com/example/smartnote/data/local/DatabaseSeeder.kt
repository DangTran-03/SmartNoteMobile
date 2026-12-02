package com.example.smartnote.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.smartnote.data.local.entity.*
import com.example.smartnote.util.normalizeName

class DatabaseSeeder(private val context: Context, private val db: AppDatabase) {

    private data class SeedNote(
        val title: String, val content: String, val category: String?, val tags: List<String>,
        val daysAgo: Int, val pinned: Boolean = false, val favorite: Boolean = false,
        val archived: Boolean = false, val trashed: Boolean = false
    )

    private val categories = listOf("Work" to "#2563EB", "Study" to "#16A34A", "Personal" to "#8B5CF6", "Ideas" to "#F59E0B")
    private val tags = listOf("Java", "Backend", "AI", "Project", "Important")

    private val notes = listOf(
        SeedNote("Java Backend", "Spring Boot giúp dựng REST API nhanh. Cần ôn tập: Controller, Service, Repository, kết nối MySQL và xử lý lỗi cho từng lớp.", "Study", listOf("Java", "Backend"), 0, pinned = true),
        SeedNote("Ý tưởng dự án", "Ứng dụng ghi chú có tóm tắt tự động và gợi ý thẻ. Ưu tiên chạy offline, dữ liệu lưu ngay trên máy.", "Ideas", listOf("Project"), 0),
        SeedNote("Lịch học tuần 3", "Thứ 2: Thuật toán. Thứ 4: Android. Thứ 6: Vật lý. Cuối tuần ôn lại bài tập lớn.", "Study", emptyList(), 1),
        SeedNote("Họp nhóm", "Chốt phạm vi MVP, phân công việc và hẹn buổi review tiếp theo.", "Work", listOf("Project", "Important"), 1),
        SeedNote("Mua sắm", "Sữa, trứng, bánh mì, cà phê, vở mới.", "Personal", emptyList(), 2),
        SeedNote("Ôn thi AI", "Tìm kiếm A*, minimax, cắt tỉa alpha-beta. Làm lại các bài tập chương 3.", "Study", listOf("AI", "Important"), 2, favorite = true),
        SeedNote("Sách muốn đọc", "Danh sách sách cho tháng này và mục tiêu mỗi tuần đọc được bao nhiêu trang.", "Personal", emptyList(), 3, favorite = true),
        SeedNote("Kế hoạch bài tập lớn Mobile", "Làm khung điều hướng, rồi database, rồi màn hình Home và All notes.", "Study", listOf("Project"), 3, favorite = true),
        SeedNote("Ghi chú đã lưu trữ", "Ghi chú mẫu để kiểm tra mục Lưu trữ.", "Personal", emptyList(), 10, archived = true),
        SeedNote("Họp nhóm cũ", "Ghi chú mẫu nằm trong Thùng rác để kiểm tra xóa mềm.", "Work", emptyList(), 15, trashed = true)
    )

    suspend fun seedIfNeeded() {
        val prefs = context.getSharedPreferences("smart_note_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED, false)) return

        db.withTransaction {
            val now = System.currentTimeMillis()
            val categoryIds = categories.associate { (name, color) ->
                name to db.categoryDao().insert(CategoryEntity(name = name, nameKey = normalizeName(name), color = color, createdAt = now))
            }
            val tagIds = tags.associateWith { name ->
                db.tagDao().insert(TagEntity(name = name, nameKey = normalizeName(name), createdAt = now))
            }
            notes.forEachIndexed { index, seed ->
                val updatedAt = now - seed.daysAgo * DAY - index * MINUTE   // index để thứ tự ổn định
                val noteId = db.noteDao().insert(
                    NoteEntity(
                        title = seed.title, content = seed.content,
                        categoryId = seed.category?.let { categoryIds[it] },
                        isFavorite = seed.favorite, isPinned = seed.pinned, isArchived = seed.archived,
                        createdAt = updatedAt - DAY, updatedAt = updatedAt,
                        deletedAt = if (seed.trashed) updatedAt else null
                    )
                )
                db.noteDao().insertTagLinks(seed.tags.map { NoteTagCrossRef(noteId, tagIds.getValue(it)) })
            }
        }
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    private companion object {
        const val KEY_SEEDED = "seeded_v1"
        const val DAY = 86_400_000L
        const val MINUTE = 60_000L
    }
}