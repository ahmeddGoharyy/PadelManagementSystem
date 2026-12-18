package com.padel.management.ui.owner.report

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.Rental
import com.padel.management.data.repository.OwnerRepository
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.ui.player.UiState

data class DateReportData(
    val selectedDateMillis: Long,
    val rentals: List<Rental>,
    val rentedOnDateCount: Int,
    val returnedOnDateCount: Int,
    val revenueOnDate: Double
)

sealed class ReturnActionEvent {
    data object Returned : ReturnActionEvent()
    data class Failed(val message: String?) : ReturnActionEvent()
}

class OwnerReportViewModel(
    private val repository: OwnerRepository = OwnerRepository()
) : ViewModel() {

    private val _report = MutableLiveData<UiState<DateReportData>>()
    val report: LiveData<UiState<DateReportData>> = _report

    private val _returnEvent = MutableLiveData<ReturnActionEvent?>()
    val returnEvent: LiveData<ReturnActionEvent?> = _returnEvent

    var selectedDateMillis: Long = System.currentTimeMillis()
        private set

    init {
        loadReport(selectedDateMillis)
    }

    fun selectDate(dayMillis: Long) {
        selectedDateMillis = dayMillis
        loadReport(dayMillis)
    }

    fun loadReport(dayMillis: Long = selectedDateMillis) {
        selectedDateMillis = dayMillis
        _report.value = UiState.Loading
        val (startMillis, endMillis) = OwnerValidator.dayBoundsMillis(dayMillis)

        repository.getRentalsForDateRange(startMillis, endMillis)
            .addOnSuccessListener { rentals ->
                val rentedToday = rentals.filter { it.rentDate in startMillis until endMillis }
                val returnedToday = rentals.count {
                    val returned = it.returnDate
                    returned != null && returned in startMillis until endMillis
                }
                val revenue = rentedToday.sumOf { it.totalCost }

                _report.value = UiState.Success(
                    DateReportData(
                        selectedDateMillis = dayMillis,
                        rentals = rentals,
                        rentedOnDateCount = rentedToday.size,
                        returnedOnDateCount = returnedToday,
                        revenueOnDate = revenue
                    )
                )
            }
            .addOnFailureListener { error ->
                _report.value = UiState.Error(error.localizedMessage)
            }
    }

    fun markReturned(rentalId: String) {
        repository.markReturned(rentalId)
            .addOnSuccessListener {
                _returnEvent.value = ReturnActionEvent.Returned
                loadReport(selectedDateMillis)
            }
            .addOnFailureListener { error ->
                _returnEvent.value = ReturnActionEvent.Failed(error.localizedMessage)
            }
    }

    fun clearReturnEvent() {
        _returnEvent.value = null
    }
}
