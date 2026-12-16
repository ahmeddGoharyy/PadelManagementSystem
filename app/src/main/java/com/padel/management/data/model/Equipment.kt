package com.padel.management.data.model

data class Equipment(
    val id: String = "",
    val name: String = "",
    val nameLower: String = "",
    val categoryId: String = "",
    val pricePerDay: Double = 0.0,
    val availableQuantity: Int = 0,
    val barcode: String = "",
    val imageUrl: String = "",
    val lastRentalId: String = "",
    val lastRentalItemIndex: Int = -1
)
