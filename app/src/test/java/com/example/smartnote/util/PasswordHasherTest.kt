package com.example.smartnote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun correctPassword_verifiesTrue() {
        val h = PasswordHasher.hash("mat-khau-1")
        assertTrue(PasswordHasher.verify("mat-khau-1", h.hash, h.salt))
    }

    @Test
    fun wrongPassword_verifiesFalse() {
        val h = PasswordHasher.hash("mat-khau-1")
        assertFalse(PasswordHasher.verify("mat-khau-2", h.hash, h.salt))
    }

    @Test
    fun samePassword_giveDifferentSaltAndHash() {
        val a = PasswordHasher.hash("mat-khau-1")
        val b = PasswordHasher.hash("mat-khau-1")
        assertNotEquals(a.salt, b.salt)
        assertNotEquals(a.hash, b.hash)
    }

    @Test
    fun vietnamesePassword_works() {
        val h = PasswordHasher.hash("Mật khẩu 123")
        assertTrue(PasswordHasher.verify("Mật khẩu 123", h.hash, h.salt))
        assertFalse(PasswordHasher.verify("Mat khau 123", h.hash, h.salt))
    }

    @Test
    fun outputLengths_areExpected() {
        val h = PasswordHasher.hash("abcd")
        assertEquals(24, h.salt.length)   // 16 byte -> Base64 24 ký tự
        assertEquals(44, h.hash.length)   // 32 byte -> Base64 44 ký tự
    }

    @Test
    fun corruptedStoredData_verifiesFalse() {
        assertFalse(PasswordHasher.verify("abcd", "!!!", "???"))
    }
}