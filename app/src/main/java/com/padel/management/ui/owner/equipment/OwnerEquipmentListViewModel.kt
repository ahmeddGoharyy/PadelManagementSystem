package com.padel.management.ui.owner.equipment

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.android.gms.tasks.Tasks
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.OwnerRepository
import com.padel.management.ui.player.UiState

data class EquipmentListData(
    val categories: List<Category>,
    val equipment: List<Equipment>,
    val categoryNames: Map<String, String>,
    val selectedCategoryId: String?
)

sealed class EquipmentDeleteEvent {
    data object Deleted : EquipmentDeleteEvent()
    data class Failed(val message: String?) : EquipmentDeleteEvent()
}

class OwnerEquipmentListViewModel(
    private val repository: OwnerRepository = OwnerRepository()
) : ViewModel() {

    private val _state = MutableLiveData<UiState<EquipmentListData>>()
    val state: LiveData<UiState<EquipmentListData>> = _state

    private val _deleteEvent = MutableLiveData<EquipmentDeleteEvent?>()
    val deleteEvent: LiveData<EquipmentDeleteEvent?> = _deleteEvent

    private var allCategories: List<Category> = emptyList()
    private var allEquipment: List<Equipment> = emptyList()
    private var selectedCategoryId: String? = null

    fun loadData() {
        _state.value = UiState.Loading
        val categoriesTask = repository.getCategories()
        val equipmentTask = repository.getAllEquipment()

        Tasks.whenAllSuccess<List<Any>>(categoriesTask, equipmentTask)
            .addOnSuccessListener { results ->
                @Suppress("UNCHECKED_CAST")
                allCategories = results[0] as List<Category>
                @Suppress("UNCHECKED_CAST")
                allEquipment = results[1] as List<Equipment>

                if (selectedCategoryId != null && allCategories.none { it.id == selectedCategoryId }) {
                    selectedCategoryId = null
                }
                emitFiltered()
            }
            .addOnFailureListener { error ->
                _state.value = UiState.Error(error.localizedMessage)
            }
    }

    fun selectCategory(categoryId: String?) {
        selectedCategoryId = categoryId
        if (_state.value is UiState.Success) {
            emitFiltered()
        }
    }

    fun deleteEquipment(equipmentId: String) {
        repository.deleteEquipment(equipmentId)
            .addOnSuccessListener {
                _deleteEvent.value = EquipmentDeleteEvent.Deleted
                loadData()
            }
            .addOnFailureListener { error ->
                _deleteEvent.value = EquipmentDeleteEvent.Failed(error.localizedMessage)
            }
    }

    fun clearDeleteEvent() {
        _deleteEvent.value = null
    }

    private fun emitFiltered() {
        val categoryNames = allCategories.associate { it.id to it.name }
        val filtered = if (selectedCategoryId == null) {
            allEquipment
        } else {
            allEquipment.filter { it.categoryId == selectedCategoryId }
        }
        _state.value = UiState.Success(
            EquipmentListData(
                categories = allCategories,
                equipment = filtered,
                categoryNames = categoryNames,
                selectedCategoryId = selectedCategoryId
            )
        )
    }
}
