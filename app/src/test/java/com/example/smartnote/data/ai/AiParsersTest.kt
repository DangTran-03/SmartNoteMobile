package com.example.smartnote.data.ai

import org.junit.Test
//import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AiParsersTest {
    @Test
    fun parsesPlainArray() {
        assertEquals(listOf("Java", "Backend"), AiParsers.parseTags("""["Java","Backend"]"""))
    }

    @Test
    fun parsesArrayInsideCodeFenceAndText() {
        val raw = "Đây là thẻ:\n```json\n[\"AI\", \"Ôn thi\"]\n```"
        assertEquals(listOf("AI", "Ôn thi"), AiParsers.parseTags(raw))
    }

    @Test
    fun removesHashAndDuplicatesIgnoringCase() {
        assertEquals(listOf("AI"), AiParsers.parseTags("""["#AI","ai"," AI "]"""))
    }

    @Test
    fun returnsNullWhenNoArray() {
        assertNull(AiParsers.parseTags("không có thẻ nào cả"))
        assertNull(AiParsers.parseTags("[chưa phải json"))
    }

    @Test
    fun skipsTooLongNamesAndLimitsCount() {
        val tooLong = "a".repeat(31)
        val raw = """["$tooLong","t1","t2","t3","t4","t5","t6"]"""
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), AiParsers.parseTags(raw))
    }
}