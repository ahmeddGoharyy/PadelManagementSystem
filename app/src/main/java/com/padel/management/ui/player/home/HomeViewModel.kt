package com.padel.management.ui.player.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Category
import com.padel.management.data.repository.CatalogRepository
import com.padel.management.ui.player.UiState

class HomeViewModel(
    private val catalog: CatalogRepository = CatalogRepository()
) : ViewModel() {

    private val _categories = MutableLiveData<UiState<List<Category>>>()
    val categories: LiveData<UiState<List<Category>>> = _categories

    init {
        loadCategories()
    }

    fun loadCategories() {
        _categories.value = UiState.Loading
        catalog.getCategories()
            .addOnSuccessListener { _categories.value = UiState.Success(it) }
            .addOnFailureListener { _categories.value = UiState.Error(it.localizedMessage) }
    }
}
