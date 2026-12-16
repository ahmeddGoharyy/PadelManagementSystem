package com.padel.management.ui.player.category

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CatalogRepository
import com.padel.management.ui.player.UiState

/** Products of one category. The category id comes from the activity's intent extras. */
class CategoryProductsViewModel(savedState: SavedStateHandle) : ViewModel() {

    private val catalog = CatalogRepository()
    private val categoryId: String = savedState[CategoryProductsActivity.EXTRA_CATEGORY_ID] ?: ""

    private val _products = MutableLiveData<UiState<List<Equipment>>>()
    val products: LiveData<UiState<List<Equipment>>> = _products

    init {
        loadProducts()
    }

    fun loadProducts() {
        _products.value = UiState.Loading
        catalog.getEquipmentByCategory(categoryId)
            .addOnSuccessListener { _products.value = UiState.Success(it) }
            .addOnFailureListener { _products.value = UiState.Error(it.localizedMessage) }
    }
}
