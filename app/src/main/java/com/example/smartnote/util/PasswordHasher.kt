package com.example.smartnote.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Băm mật khẩu khóa ghi chú bằng PBKDF2WithHmacSHA256. Không bao giờ lưu mật khẩu nguyên văn. */
object PasswordHasher {
    const val MIN_PASSWORD_LENGTH = 4
    const val MAX_PASSWORD_LENGTH = 64
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    /** hash và salt đều ở dạng Base64, lưu vào lock_hash và lock_salt. */
    data class Hashed(val hash: String, val salt: String)

    fun hash(password: String): Hashed {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val key = derive(password, salt)
        return Hashed(encode(key), encode(salt))
    }

    fun verify(password: String, hash: String, salt: String): Boolean = try {
        val actual = derive(password, decode(salt))
        MessageDigest.isEqual(decode(hash), actual)    // so sánh thời gian hằng số
    } catch (e: IllegalArgumentException) {
        false                                          // dữ liệu Base64 hỏng
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    private fun decode(text: String): ByteArray = Base64.getDecoder().decode(text)
}