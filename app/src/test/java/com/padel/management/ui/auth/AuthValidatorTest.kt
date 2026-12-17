package com.padel.management.ui.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun email() {
        assertTrue(AuthValidator.isValidEmail("player@padel.com"))
        assertTrue(AuthValidator.isValidEmail("  player@padel.com "))
        assertFalse(AuthValidator.isValidEmail(""))
        assertFalse(AuthValidator.isValidEmail("player@"))
        assertFalse(AuthValidator.isValidEmail("player.padel.com"))
    }

    @Test
    fun password_needsSixCharacters() {
        assertTrue(AuthValidator.isValidPassword("123456"))
        assertFalse(AuthValidator.isValidPassword("12345"))
    }

    @Test
    fun name_cannotBeBlank() {
        assertTrue(AuthValidator.isValidName("Ahmed"))
        assertFalse(AuthValidator.isValidName("   "))
    }

    @Test
    fun phone() {
        assertTrue(AuthValidator.isValidPhone("01012345678"))
        assertTrue(AuthValidator.isValidPhone("+20 101-234-5678"))
        assertFalse(AuthValidator.isValidPhone("12345"))
        assertFalse(AuthValidator.isValidPhone("0101234abcd"))
    }

    @Test
    fun birthdate_mustBePickedAndInThePast() {
        val now = 1_700_000_000_000L
        assertTrue(AuthValidator.isValidBirthdate(946_684_800_000L, now)) // 2000-01-01
        assertFalse(AuthValidator.isValidBirthdate(null, now))
        assertFalse(AuthValidator.isValidBirthdate(now + 1, now))
        assertFalse(AuthValidator.isValidBirthdate(AuthValidator.MIN_BIRTHDATE - 1, now))
    }
}
