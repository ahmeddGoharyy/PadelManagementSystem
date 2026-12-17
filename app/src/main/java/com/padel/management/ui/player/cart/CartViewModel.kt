package com.padel.management.ui.player.cart

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.model.CartItem
import com.padel.management.data.repository.CartRepository
import com.padel.management.data.repository.PlayerRentalRepository

/** Progress of submitting the cart as a rental. */
sealed class SubmitState {
    data object Idle : SubmitState()
    data object Submitting : SubmitState()
    data class Success(val rentalId: String, val totalCost: Double, val days: Int) : SubmitState()
    /** [message] is the Firebase error text; null means "show the generic message". */
    data class Error(val message: String?) : SubmitState()
}

/** Edits the shared cart (quantities, removal, rental days) and submits it as a rental. */
class CartViewModel(
    private val rentals: PlayerRentalRepository = PlayerRentalRepository()
) : ViewModel() {

    val cart: LiveData<Cart> = CartRepository.cart

    private val _submit = MutableLiveData<SubmitState>(SubmitState.Idle)
    val submit: LiveData<SubmitState> = _submit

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

    /**
     * Saves the rental and lowers the stock in one Firestore transaction
     * (RentalTransactions.submitRental). The cart is cleared only on success.
     */
    fun submitRental() {
        val cart = current
        if (cart.isEmpty || _submit.value == SubmitState.Submitting) return
        _submit.value = SubmitState.Submitting
        rentals.submit(cart)
            .addOnSuccessListener { rentalId ->
                CartRepository.clear()
                _submit.value = SubmitState.Success(rentalId, cart.totalCost, cart.days)
            }
            .addOnFailureListener { _submit.value = SubmitState.Error(it.localizedMessage) }
    }

    /** The screen has shown the result of the last submit. */
    fun onSubmitResultShown() {
        _submit.value = SubmitState.Idle
    }
}
