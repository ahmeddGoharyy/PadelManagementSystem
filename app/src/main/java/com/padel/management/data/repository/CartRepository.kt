package com.padel.management.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.model.CartResult
import com.padel.management.data.model.Equipment

/**
 * Holds the player's rental cart for the whole app session, so every screen
 * (product list, details, cart) sees the same cart. Call from the main thread.
 */
object CartRepository {

    private val _cart = MutableLiveData(Cart())
    val cart: LiveData<Cart> = _cart

    val current: Cart get() = _cart.value ?: Cart()

    /** Returns null on success, or the reason the change was refused. */
    fun add(equipment: Equipment, quantity: Int = 1): CartError? = apply(current.add(equipment, quantity))

    fun updateQuantity(equipmentId: String, quantity: Int): CartError? =
        apply(current.updateQuantity(equipmentId, quantity))

    fun setDays(days: Int): CartError? = apply(current.withDays(days))

    fun remove(equipmentId: String) {
        _cart.value = current.remove(equipmentId)
    }

    fun clear() {
        _cart.value = Cart()
    }

    private fun apply(result: CartResult): CartError? = when (result) {
        is CartResult.Success -> {
            _cart.value = result.cart
            null
        }
        is CartResult.Failure -> result.error
    }
}
