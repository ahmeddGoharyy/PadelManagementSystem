package com.padel.management.data.model

data class Rental(
    val id: String = "",
    val userId: String = "",
    val items: List<RentalItem> = emptyList(),
    val days: Int = 1,
    val totalCost: Double = 0.0,
    val status: String = RentalStatus.RENTED,
    val rentDate: Long = 0L,
    val returnDate: Long? = null
)

data class RentalItem(
    val equipmentId: String = "",
    val name: String = "",
    val qty: Int = 0,
    val pricePerDay: Double = 0.0
)

object RentalStatus {
    const val RENTED = "rented"
    const val RETURNED = "returned"
}
