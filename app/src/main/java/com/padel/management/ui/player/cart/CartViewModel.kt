package com.padel.management.ui.player.cart

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.model.CartItem
import com.padel.management.data.repository.CartRepository

/** Edits the shared cart: quantities, removal and the number of rental days. */
class CartViewModel : ViewModel() {

    val cart: LiveData<Cart> = CartRepository.cart

    private val current: Cart get() = CartRepository.current

    fun increase(item: CartItem): CartError? =
        CartRepository.updateQuantity(item.equipment.id, item.quantity + 1)

    /** Never goes below 1; the player removes an item with its delete button. */
    fun decrease(item: CartItem): CartError? =
        if (item.quantity > 1) CartRepository.updateQuantity(item.equipment.id, item.quantity - 1) else null

    fun remove(item: CartItem) = CartRepository.remove(item.equipment.id)

    /** Puts a removed item back (the "Undo" after removing). */
    fun restore(item: CartItem): CartError? = CartRepository.add(item.equipment, item.quantity)

    fun increaseDays(): CartError? = CartRepository.setDays(current.days + 1)

    fun decreaseDays(): CartError? =
        if (current.days > 1) CartRepository.setDays(current.days - 1) else null
}
