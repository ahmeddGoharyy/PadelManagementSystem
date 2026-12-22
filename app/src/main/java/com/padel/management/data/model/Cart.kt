package com.padel.management.data.model

import com.padel.management.data.remote.RentalTransactions

/** One product in the rental cart with the quantity the player wants. */
data class CartItem(
    val equipment: Equipment,
    val quantity: Int
) {
    /** Cost of this line for a single day. */
    val dailyCost: Double get() = equipment.pricePerDay * quantity
}

/** Why a cart change was rejected. The UI maps each value to a message. */
enum class CartError {
    INVALID_QUANTITY,
    OUT_OF_STOCK,
    TOO_MANY_PRODUCTS,
    TOO_MANY_UNITS,
    INVALID_DAYS
}

/** Result of a cart change: the new cart, or the reason it was refused. */
sealed class CartResult {
    data class Success(val cart: Cart) : CartResult()
    data class Failure(val error: CartError) : CartResult()
}

/**
 * Immutable rental cart. Every change returns a new [Cart], which keeps the
 * rules (stock limits, product limit, rental days) in one testable place.
 *
 * Total cost = Σ(pricePerDay × qty) × days
 */
data class Cart(
    val items: List<CartItem> = emptyList(),
    val days: Int = 1
) {
    companion object {
        /** Firestore rules allow at most this many different products per rental. */
        const val MAX_PRODUCTS = RentalTransactions.MAX_DISTINCT_PRODUCTS
        /** At most this many pieces of one product. */
        const val MAX_PER_PRODUCT = RentalTransactions.MAX_QTY_PER_PRODUCT
        const val MAX_DAYS = 365

        /** The most pieces of [equipment] one cart can hold: the stock, capped at the limit. */
        fun limitFor(equipment: Equipment): Int = minOf(equipment.availableQuantity, MAX_PER_PRODUCT)
    }

    val isEmpty: Boolean get() = items.isEmpty()

    /** Total number of units across all products. */
    val totalUnits: Int get() = items.sumOf { it.quantity }

    /** Cost of the whole cart for one day. */
    val dailyTotal: Double get() = items.sumOf { it.dailyCost }

    /** Cost of the whole cart for the selected number of days. */
    val totalCost: Double get() = dailyTotal * days

    fun quantityOf(equipmentId: String): Int =
        items.firstOrNull { it.equipment.id == equipmentId }?.quantity ?: 0

    /** Adds [quantity] units, merging with any units of the same product already in the cart. */
    fun add(equipment: Equipment, quantity: Int): CartResult {
        if (quantity < 1) return CartResult.Failure(CartError.INVALID_QUANTITY)
        val existing = items.firstOrNull { it.equipment.id == equipment.id }
        if (existing == null && items.size >= MAX_PRODUCTS) {
            return CartResult.Failure(CartError.TOO_MANY_PRODUCTS)
        }
        val newQuantity = (existing?.quantity ?: 0) + quantity
        if (newQuantity > MAX_PER_PRODUCT) {
            return CartResult.Failure(CartError.TOO_MANY_UNITS)
        }
        if (newQuantity > equipment.availableQuantity) {
            return CartResult.Failure(CartError.OUT_OF_STOCK)
        }
        val newItems = if (existing == null) {
            items + CartItem(equipment, newQuantity)
        } else {
            items.map { if (it.equipment.id == equipment.id) CartItem(equipment, newQuantity) else it }
        }
        return CartResult.Success(copy(items = newItems))
    }

    /** Sets the quantity of a product that is already in the cart. */
    fun updateQuantity(equipmentId: String, quantity: Int): CartResult {
        val existing = items.firstOrNull { it.equipment.id == equipmentId }
            ?: return CartResult.Failure(CartError.INVALID_QUANTITY)
        if (quantity < 1) return CartResult.Failure(CartError.INVALID_QUANTITY)
        if (quantity > MAX_PER_PRODUCT) {
            return CartResult.Failure(CartError.TOO_MANY_UNITS)
        }
        if (quantity > existing.equipment.availableQuantity) {
            return CartResult.Failure(CartError.OUT_OF_STOCK)
        }
        return CartResult.Success(
            copy(items = items.map { if (it.equipment.id == equipmentId) it.copy(quantity = quantity) else it })
        )
    }

    fun remove(equipmentId: String): Cart =
        copy(items = items.filterNot { it.equipment.id == equipmentId })

    fun withDays(newDays: Int): CartResult =
        if (newDays in 1..MAX_DAYS) CartResult.Success(copy(days = newDays))
        else CartResult.Failure(CartError.INVALID_DAYS)

    /** Quantities by equipment id, in the shape the checkout transaction expects. */
    fun toQuantities(): Map<String, Int> = items.associate { it.equipment.id to it.quantity }
}
