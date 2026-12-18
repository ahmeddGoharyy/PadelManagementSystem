package com.padel.management.ui.owner.categories

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Category
import com.padel.management.data.repository.OwnerRepository
import com.padel.management.ui.player.UiState

sealed class CategoryActionEvent {
    data object Added : CategoryActionEvent()
    data object Updated : CategoryActionEvent()
    data object Deleted : CategoryActionEvent()
    data class Failed(val message: String?) : CategoryActionEvent()
}

class OwnerCategoriesViewModel(
    private val repository: OwnerRepository = OwnerRepository()
) : ViewModel() {

    private val _categories = MutableLiveData<UiState<List<Category>>>()
    val categories: LiveData<UiState<List<Category>>> = _categories

    private val _actionEvent = MutableLiveData<CategoryActionEvent?>()
    val actionEvent: LiveData<CategoryActionEvent?> = _actionEvent

    init {
        loadCategories()
    }

    fun loadCategories() {
        _categories.value = UiState.Loading
        repository.getCategories()
            .addOnSuccessListener { _categories.value = UiState.Success(it) }
            .addOnFailureListener { _categories.value = UiState.Error(it.localizedMessage) }
    }

    fun addCategory(name: String, imageUrl: String) {
        repository.addCategory(name, imageUrl)
            .addOnSuccessListener {
                _actionEvent.value = CategoryActionEvent.Added
                loadCategories()
            }
            .addOnFailureListener {
                _actionEvent.value = CategoryActionEvent.Failed(it.localizedMessage)
            }
    }

    fun updateCategory(categoryId: String, name: String, imageUrl: String) {
        repository.updateCategory(categoryId, name, imageUrl)
            .addOnSuccessListener {
                _actionEvent.value = CategoryActionEvent.Updated
                loadCategories()
            }
            .addOnFailureListener {
                _actionEvent.value = CategoryActionEvent.Failed(it.localizedMessage)
            }
    }

    fun deleteCategory(categoryId: String) {
        repository.deleteCategory(categoryId)
            .addOnSuccessListener {
                _actionEvent.value = CategoryActionEvent.Deleted
                loadCategories()
            }
            .addOnFailureListener {
                _actionEvent.value = CategoryActionEvent.Failed(it.localizedMessage)
            }
    }

    fun clearActionEvent() {
        _actionEvent.value = null
    }
}
