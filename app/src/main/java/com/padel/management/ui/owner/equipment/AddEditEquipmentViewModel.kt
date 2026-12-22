package com.padel.management.ui.owner.equipment

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.OwnerRepository
import com.padel.management.ui.player.UiState

data class EquipmentFormData(
    val categories: List<Category>,
    val equipment: Equipment?
)

sealed class SaveEquipmentState {
    data object Idle : SaveEquipmentState()
    data object Saving : SaveEquipmentState()
    data object Saved : SaveEquipmentState()
    data class Error(val message: String?) : SaveEquipmentState()
}

class AddEditEquipmentViewModel(
    private val repository: OwnerRepository = OwnerRepository()
) : ViewModel() {

    private val _formData = MutableLiveData<UiState<EquipmentFormData>>()
    val formData: LiveData<UiState<EquipmentFormData>> = _formData

    private val _saveState = MutableLiveData<SaveEquipmentState>(SaveEquipmentState.Idle)
    val saveState: LiveData<SaveEquipmentState> = _saveState

    // Form values that are not kept by a text field. They live here so that rotating
    // the phone or opening the gallery does not lose what the owner has entered.
    var formPopulated = false
    var selectedCategoryId = ""
    val imageUrl = MutableLiveData("")

    fun load(equipmentId: String?) {
        _formData.value = UiState.Loading
        repository.getCategories()
            .addOnSuccessListener { categories ->
                if (equipmentId.isNullOrBlank()) {
                    _formData.value = UiState.Success(EquipmentFormData(categories, null))
                } else {
                    repository.getEquipment(equipmentId)
                        .addOnSuccessListener { equipment ->
                            if (equipment == null) {
                                _formData.value = UiState.Error("Equipment not found")
                            } else {
                                _formData.value = UiState.Success(EquipmentFormData(categories, equipment))
                            }
                        }
                        .addOnFailureListener { error ->
                            _formData.value = UiState.Error(error.localizedMessage)
                        }
                }
            }
            .addOnFailureListener { error ->
                _formData.value = UiState.Error(error.localizedMessage)
            }
    }

    fun save(
        equipmentId: String?,
        name: String,
        categoryId: String,
        pricePerDay: Double,
        availableQuantity: Int,
        barcode: String,
        imageUrl: String
    ) {
        _saveState.value = SaveEquipmentState.Saving
        val task = if (equipmentId.isNullOrBlank()) {
            repository.addEquipment(
                name = name,
                categoryId = categoryId,
                pricePerDay = pricePerDay,
                availableQuantity = availableQuantity,
                barcode = barcode,
                imageUrl = imageUrl
            )
        } else {
            repository.updateEquipment(
                equipmentId = equipmentId,
                name = name,
                categoryId = categoryId,
                pricePerDay = pricePerDay,
                availableQuantity = availableQuantity,
                barcode = barcode,
                imageUrl = imageUrl
            )
        }

        task.addOnSuccessListener {
            _saveState.value = SaveEquipmentState.Saved
        }.addOnFailureListener { error ->
            _saveState.value = SaveEquipmentState.Error(error.localizedMessage)
        }
    }
}
