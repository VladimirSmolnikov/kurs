package ru.home.tools.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun verifiesCorrectPassword() {
        val stored = PasswordHasher.hash("sosed123")
        assertTrue(PasswordHasher.verify("sosed123", stored))
        assertFalse(PasswordHasher.verify("sosed124", stored))
    }

    @Test
    fun samePasswordGetsDifferentSalt() {
        assertNotEquals(PasswordHasher.hash("qwerty"), PasswordHasher.hash("qwerty"))
    }

    @Test
    fun brokenHashNeverMatches() {
        assertFalse(PasswordHasher.verify("x", "not-a-hash"))
    }
}
