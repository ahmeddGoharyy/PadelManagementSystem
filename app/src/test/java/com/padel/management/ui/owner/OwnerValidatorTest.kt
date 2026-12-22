package com.padel.management.ui.owner

import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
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
    fun dayBoundsMillis_returnsFullUtcDay() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-05-10 14:30:00 UTC -> 2026-05-10 00:00:00 to 2026-05-11 00:00:00 UTC
        val midday = 1_778_423_400_000L
        val (start, end) = OwnerValidator.dayBoundsMillis(midday, utc)
        assertEquals(1_778_371_200_000L, start)
        assertEquals(1_778_457_600_000L, end)
        assertEquals(24 * 60 * 60 * 1000L, end - start)
    }

    @Test
    fun duplicates_areFound() {
        val categories = listOf(Category(id = "c1", name = "Rackets"))
        assertTrue(OwnerValidator.isDuplicateCategory(categories, null, " rackets "))
        assertFalse(OwnerValidator.isDuplicateCategory(categories, "c1", "Rackets"))

        val items = listOf(Equipment(id = "e1", name = "Pro", categoryId = "c1", barcode = "123"))
        assertEquals(
            "This barcode is already used by Pro",
            OwnerValidator.duplicateEquipmentProblem(items, null, "New", "c1", " 123 ")
        )
        assertEquals(
            "This category already has an item with this name",
            OwnerValidator.duplicateEquipmentProblem(items, null, "pro", "c1", "")
        )
        assertNull(OwnerValidator.duplicateEquipmentProblem(items, "e1", "Pro", "c1", "123"))
        assertNull(OwnerValidator.duplicateEquipmentProblem(items, null, "Pro", "c2", ""))
    }

    @Test
    fun quantityToSave_keepsRentalsMadeWhileEditing() {
        assertEquals(3, OwnerValidator.quantityToSave(loaded = 5, entered = 5, current = 3))
        assertEquals(8, OwnerValidator.quantityToSave(loaded = 5, entered = 8, current = 5))
        assertNull(OwnerValidator.quantityToSave(loaded = 5, entered = 8, current = 3))
    }
}
