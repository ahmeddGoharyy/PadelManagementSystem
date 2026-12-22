package com.padel.management.ui.player.search

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.SearchRepository
import com.padel.management.ui.player.UiState

/** What happened after scanning a barcode. */
sealed class ScanResult {
    data class Found(val equipment: Equipment) : ScanResult()
    data class NotFound(val barcode: String) : ScanResult()
    data class Failed(val message: String?) : ScanResult()
}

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

    /** The last scan; set back to null once the screen has handled it. */
    private val _scanResult = MutableLiveData<ScanResult?>()
    val scanResult: LiveData<ScanResult?> = _scanResult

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

    /**
     * Downloads the products again without showing the spinner, so the stock numbers
     * are up to date (for example after the user rented something).
     * If it fails, the list that is already on screen stays.
     */
    fun refresh() {
        repository.getAllEquipment()
            .addOnSuccessListener { products ->
                allProducts = products
                showResults()
            }
    }

    /** Called on every letter the user types. */
    fun search(text: String) {
        query = text
        showResults()
    }

    /** Asks Firestore for the product with exactly this barcode. */
    fun findByBarcode(barcode: String) {
        repository.findByBarcode(barcode)
            .addOnSuccessListener { equipment ->
                _scanResult.value =
                    if (equipment != null) ScanResult.Found(equipment) else ScanResult.NotFound(barcode)
            }
            .addOnFailureListener { _scanResult.value = ScanResult.Failed(it.localizedMessage) }
    }

    fun clearScanResult() {
        _scanResult.value = null
    }

    private fun showResults() {
        val products = allProducts ?: return   // not loaded yet: wait
        _results.value = UiState.Success(filterEquipment(products, query))
    }
}
