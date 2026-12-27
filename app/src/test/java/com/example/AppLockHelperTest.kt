package com.example

import com.example.util.AppLockHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockHelperTest {

    @Test
    fun isValidPin_acceptsOnlyFourDigits() {
        assertTrue(AppLockHelper.isValidPin("0000"))
        assertTrue(AppLockHelper.isValidPin("4829"))
        assertFalse(AppLockHelper.isValidPin("123"))
        assertFalse(AppLockHelper.isValidPin("12345"))
        assertFalse(AppLockHelper.isValidPin("12a4"))
        assertFalse(AppLockHelper.isValidPin(""))
    }

    @Test
    fun hashAndVerifyPin_usesSaltedSha256AndVerifiesCorrectly() {
        val hash1 = AppLockHelper.hashPin("2580")
        val hash2 = AppLockHelper.hashPin("2580")

        assertNotEquals("Each hash should use a unique random salt", hash1, hash2)
        assertFalse("Hash must never contain plaintext PIN", hash1.contains("2580"))
        assertTrue(AppLockHelper.verifyPin("2580", hash1))
        assertTrue(AppLockHelper.verifyPin("2580", hash2))
        assertFalse(AppLockHelper.verifyPin("2581", hash1))
        assertFalse(AppLockHelper.verifyPin("0000", ""))
        assertFalse(AppLockHelper.verifyPin("2580", "malformed-hash"))
    }

    @Test
    fun timeoutLabel_returnsExpectedLabels() {
        assertEquals("Immediately", AppLockHelper.timeoutLabel(0))
        assertEquals("After 30 sec", AppLockHelper.timeoutLabel(30))
        assertEquals("After 1 min", AppLockHelper.timeoutLabel(60))
        assertEquals("After 5 min", AppLockHelper.timeoutLabel(300))
        assertEquals("After 120s", AppLockHelper.timeoutLabel(120))
    }
}
