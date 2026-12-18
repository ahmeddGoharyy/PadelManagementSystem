package com.padel.management.ui.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class OwnerValidatorTest {

    @Test
    fun name_cannotBeBlank() {
        assertTrue(OwnerValidator.isValidName("Padel Rackets"))
        assertTrue(OwnerValidator.isValidName("  Balls  "))
        assertFalse(OwnerValidator.isValidName(""))
        assertFalse(OwnerValidator.isValidName("   "))
    }

    @Test
    fun parsePrice_acceptsZeroAndPositiveNumbers() {
        assertEquals(0.0, OwnerValidator.parsePrice("0")!!, 0.0001)
        assertEquals(15.5, OwnerValidator.parsePrice(" 15.5 ")!!, 0.0001)
        assertNull(OwnerValidator.parsePrice("-5"))
        assertNull(OwnerValidator.parsePrice("abc"))
        assertNull(OwnerValidator.parsePrice(""))
    }

    @Test
    fun parseQuantity_acceptsZeroAndPositiveInts() {
        assertEquals(0, OwnerValidator.parseQuantity("0"))
        assertEquals(12, OwnerValidator.parseQuantity(" 12 "))
        assertNull(OwnerValidator.parseQuantity("-1"))
        assertNull(OwnerValidator.parseQuantity("3.5"))
        assertNull(OwnerValidator.parseQuantity(""))
    }

    @Test
    fun imageUrl_allowsBlankOrHttpUrls() {
        assertTrue(OwnerValidator.isValidImageUrl(""))
        assertTrue(OwnerValidator.isValidImageUrl("   "))
        assertTrue(OwnerValidator.isValidImageUrl("https://example.com/racket.jpg"))
        assertTrue(OwnerValidator.isValidImageUrl("http://example.com/ball.png"))
        assertFalse(OwnerValidator.isValidImageUrl("ftp://example.com/img.png"))
        assertFalse(OwnerValidator.isValidImageUrl("not-a-url"))
    }

    @Test
    fun dayBoundsMillis_returnsFullUtcDay() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-05-10 14:30:00 UTC -> 2026-05-10 00:00:00 to 2026-05-11 00:00:00 UTC
        val midday = 1_778_423_400_000L
        val (start, end) = OwnerValidator.dayBoundsMillis(midday, utc)
        assertEquals(1_778_371_200_000L, start)
        assertEquals(1_778_457_600_000L, end)
        assertEquals(24 * 60 * 60 * 1000L, end - start)
    }
}
