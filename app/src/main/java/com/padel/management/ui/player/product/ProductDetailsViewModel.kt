package com.padel.management.ui.player.product

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.CartError
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CartRepository
import com.padel.management.data.repository.CatalogRepository
import com.padel.management.ui.player.UiState

/**
 * One product, loaded fresh from Firestore by id so the price and stock are current.
 * Opened with only an id, so search and the barcode scanner can use it too.
 */
class ProductDetailsViewModel(savedState: SavedStateHandle) : ViewModel() {

    private val catalog = CatalogRepository()
    private val equipmentId: String = savedState[ProductDetailsActivity.EXTRA_EQUIPMENT_ID] ?: ""

    private val _product = MutableLiveData<UiState<Equipment>>()
    val product: LiveData<UiState<Equipment>> = _product

    /** The quantity the player has picked, before adding it to the cart. */
    private val _quantity = MutableLiveData(1)
    val quantity: LiveData<Int> = _quantity

    init {
        loadProduct()
    }

    fun loadProduct() {
        _product.value = UiState.Loading
        catalog.getEquipment(equipmentId)
            .addOnSuccessListener { equipment ->
                // null means the product was deleted; the screen shows its "not found" text.
                _product.value = if (equipment == null) UiState.Error(null) else UiState.Success(equipment)
                _quantity.value = 1
            }
            .addOnFailureListener { _product.value = UiState.Error(it.localizedMessage) }
    }

    /** Units the player can still add: stock minus what is already in the cart. */
    fun remaining(equipment: Equipment): Int =
        (equipment.availableQuantity - CartRepository.current.quantityOf(equipment.id)).coerceAtLeast(0)

    fun increase() {
        val equipment = (_product.value as? UiState.Success)?.data ?: return
        val current = _quantity.value ?: 1
        if (current < remaining(equipment)) _quantity.value = current + 1
    }

    fun decrease() {
        val current = _quantity.value ?: 1
        if (current > 1) _quantity.value = current - 1
    }

    /** Returns null on success, or the reason the cart refused it. */
    fun addToCart(): CartError? {
        val equipment = (_product.value as? UiState.Success)?.data ?: return CartError.INVALID_QUANTITY
        val error = CartRepository.add(equipment, _quantity.value ?: 1)
        if (error == null) _quantity.value = 1
        return error
    }
}
