package com.padel.management.ui.owner.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.android.gms.tasks.Tasks
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.model.Rental
import com.padel.management.data.repository.OwnerRepository
import com.padel.management.ui.player.UiState

data class DashboardSummary(
    val categoriesCount: Int,
    val equipmentCount: Int,
    val totalAvailableUnits: Int,
    val activeRentalsCount: Int
)

class OwnerDashboardViewModel(
    private val repository: OwnerRepository = OwnerRepository()
) : ViewModel() {

    private val _summary = MutableLiveData<UiState<DashboardSummary>>()
    val summary: LiveData<UiState<DashboardSummary>> = _summary

    fun loadSummary() {
        _summary.value = UiState.Loading
        val categoriesTask = repository.getCategories()
        val equipmentTask = repository.getAllEquipment()
        val activeRentalsTask = repository.getActiveRentals()

        Tasks.whenAllSuccess<List<Any>>(categoriesTask, equipmentTask, activeRentalsTask)
            .addOnSuccessListener { results ->
                @Suppress("UNCHECKED_CAST")
                val categories = results[0] as List<Category>
                @Suppress("UNCHECKED_CAST")
                val equipment = results[1] as List<Equipment>
                @Suppress("UNCHECKED_CAST")
                val activeRentals = results[2] as List<Rental>

                _summary.value = UiState.Success(
                    DashboardSummary(
                        categoriesCount = categories.size,
                        equipmentCount = equipment.size,
                        totalAvailableUnits = equipment.sumOf { it.availableQuantity },
                        activeRentalsCount = activeRentals.size
                    )
                )
            }
            .addOnFailureListener { error ->
                _summary.value = UiState.Error(error.localizedMessage)
            }
    }
}
