package com.padel.management.ui.player.rentals

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Rental
import com.padel.management.data.repository.PlayerRentalRepository
import com.padel.management.ui.player.UiState

/** The signed-in player's rentals, newest first. */
class MyRentalsViewModel(
    private val rentals: PlayerRentalRepository = PlayerRentalRepository()
) : ViewModel() {

    private val _rentals = MutableLiveData<UiState<List<Rental>>>()
    val rentalList: LiveData<UiState<List<Rental>>> = _rentals

    init {
        loadRentals()
    }

    fun loadRentals() {
        _rentals.value = UiState.Loading
        rentals.getMyRentals()
            .addOnSuccessListener { _rentals.value = UiState.Success(it) }
            .addOnFailureListener { _rentals.value = UiState.Error(it.localizedMessage) }
    }
}
