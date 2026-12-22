package com.padel.management.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CartTest {

    private val racket = Equipment(id = "racket-01", name = "Control Racket", pricePerDay = 100.0, availableQuantity = 8)
    private val balls = Equipment(id = "balls-01", name = "Padel Ball Set", pricePerDay = 30.0, availableQuantity = 20)

    private fun CartResult.cart(): Cart = (this as CartResult.Success).cart
    private fun CartResult.error(): CartError = (this as CartResult.Failure).error

    @Test
    fun totalCost_isDailyTotalTimesDays() {
        val cart = Cart().add(racket, 2).cart().add(balls, 3).cart().withDays(3).cart()

        assertEquals(290.0, cart.dailyTotal, 0.001) // 2×100 + 3×30
        assertEquals(870.0, cart.totalCost, 0.001)  // 290 × 3
        assertEquals(5, cart.totalUnits)
    }

    @Test
    fun add_sameProductTwice_mergesQuantity() {
        val cart = Cart().add(racket, 2).cart().add(racket, 1).cart()

        assertEquals(1, cart.items.size)
        assertEquals(3, cart.quantityOf("racket-01"))
    }

    @Test
    fun add_moreThanStock_isRefused() {
        val lowStock = racket.copy(availableQuantity = 2)
        val cart = Cart().add(lowStock, 2).cart()

        assertEquals(CartError.OUT_OF_STOCK, cart.add(lowStock, 1).error())
    }

    @Test
    fun add_moreThanFourOfOneProduct_isRefused() {
        val cart = Cart().add(balls, Cart.MAX_PER_PRODUCT).cart()

        assertEquals(CartError.TOO_MANY_UNITS, cart.add(balls, 1).error())
        assertEquals(CartError.TOO_MANY_UNITS, cart.updateQuantity("balls-01", 5).error())
    }

    @Test
    fun add_fifthProduct_isRefused() {
        var cart = Cart()
        repeat(Cart.MAX_PRODUCTS) { i ->
            cart = cart.add(racket.copy(id = "p$i"), 1).cart()
        }

        assertEquals(CartError.TOO_MANY_PRODUCTS, cart.add(balls, 1).error())
    }

    @Test
    fun updateQuantity_respectsBounds() {
        val cart = Cart().add(balls, 1).cart()

        assertEquals(4, cart.updateQuantity("balls-01", 4).cart().quantityOf("balls-01"))
        assertEquals(CartError.INVALID_QUANTITY, cart.updateQuantity("balls-01", 0).error())
        val lowStock = Cart().add(racket.copy(availableQuantity = 2), 1).cart()
        assertEquals(CartError.OUT_OF_STOCK, lowStock.updateQuantity("racket-01", 3).error())
    }

    @Test
    fun remove_dropsTheProduct() {
        val cart = Cart().add(racket, 1).cart().add(balls, 1).cart().remove("racket-01")

        assertEquals(listOf("balls-01"), cart.items.map { it.equipment.id })
    }

    @Test
    fun withDays_outOfRange_isRefused() {
        assertEquals(CartError.INVALID_DAYS, Cart().withDays(0).error())
        assertEquals(CartError.INVALID_DAYS, Cart().withDays(Cart.MAX_DAYS + 1).error())
        assertTrue(Cart().withDays(7) is CartResult.Success)
    }

    @Test
    fun toQuantities_mapsIdToQuantity() {
        val cart = Cart().add(racket, 2).cart().add(balls, 4).cart()

        assertEquals(mapOf("racket-01" to 2, "balls-01" to 4), cart.toQuantities())
    }
}
