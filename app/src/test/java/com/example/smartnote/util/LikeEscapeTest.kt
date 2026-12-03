package com.example.smartnote.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LikeEscapeTest {
    @Test fun plainTextUnchanged() = assertEquals("abc", LikeEscape.escape("abc"))
    @Test fun escapesPercentAndUnderscore() = assertEquals("100\\%\\_x", LikeEscape.escape("100%_x"))
    @Test fun escapesBackslashFirst() = assertEquals("a\\\\b", LikeEscape.escape("a\\b"))
}