package com.padel.management.ui.player.search

import com.padel.management.data.model.Equipment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFilterTest {

    private val racket = Equipment(id = "racket-01", name = "Control Racket", barcode = "2000000000015")
    private val grip = Equipment(id = "grip-01", name = "Racket Grip", barcode = "2000000000053")
    private val balls = Equipment(id = "balls-01", name = "Padel Ball Set", barcode = "2000000000022")
    private val all = listOf(racket, grip, balls)

    @Test
    fun emptyQuery_keepsEverything() {
        assertEquals(all, filterEquipment(all, ""))
        assertEquals(all, filterEquipment(all, "   "))
    }

    @Test
    fun matchesAnyPartOfTheName() {
        assertEquals(listOf(racket, grip), filterEquipment(all, "racket"))
        assertEquals(listOf(grip), filterEquipment(all, "grip"))
    }

    @Test
    fun ignoresCaseAndSpaces() {
        assertEquals(listOf(balls), filterEquipment(all, "  BALL "))
    }

    @Test
    fun fullBarcode_findsItsProduct() {
        assertEquals(listOf(balls), filterEquipment(all, "2000000000022"))
    }

    @Test
    fun noMatch_isEmpty() {
        assertTrue(filterEquipment(all, "tennis").isEmpty())
    }
}
