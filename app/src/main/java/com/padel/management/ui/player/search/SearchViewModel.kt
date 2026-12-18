package com.padel.management.ui.player.search

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.SearchRepository
import com.padel.management.ui.player.UiState

/**
 * Loads all products once, then filters them every time the search text changes.
 * Being a ViewModel, it keeps the products and the text when the screen rotates.
 */
class SearchViewModel : ViewModel() {

    private val repository = SearchRepository()

    /** Every product from Firestore; null until they finish loading. */
    private var allProducts: List<Equipment>? = null

    /** What the user has typed so far. */
    private var query = ""

    private val _results = MutableLiveData<UiState<List<Equipment>>>()
    val results: LiveData<UiState<List<Equipment>>> = _results

    init {
        loadProducts()
    }

    fun loadProducts() {
        _results.value = UiState.Loading
        repository.getAllEquipment()
            .addOnSuccessListener { products ->
                allProducts = products
                showResults()
            }
            .addOnFailureListener { _results.value = UiState.Error(it.localizedMessage) }
    }

    /** Called on every letter the user types. */
    fun search(text: String) {
        query = text
        showResults()
    }

    private fun showResults() {
        val products = allProducts ?: return   // not loaded yet: wait
        _results.value = UiState.Success(filterEquipment(products, query))
    }
}
