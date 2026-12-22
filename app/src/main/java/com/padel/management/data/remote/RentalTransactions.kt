package com.padel.management.data.remote

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.padel.management.data.model.Equipment
import com.padel.management.data.model.Rental
import com.padel.management.data.model.RentalItem
import com.padel.management.data.model.RentalStatus
import com.padel.management.utils.Constants

/**
 * Shared, atomic stock operations for the player and owner feature repositories.
 * No UI or authentication-flow code belongs here.
 */
class RentalTransactions(private val db: FirebaseFirestore = FirebaseProvider.firestore) {
    companion object {
        const val MAX_DISTINCT_PRODUCTS = 4
        const val MAX_QTY_PER_PRODUCT = 4
    }

    fun submitRental(quantities: Map<String, Int>, days: Int): Task<String> {
        val uid = requireNotNull(FirebaseProvider.auth.currentUser?.uid) { "Sign in first" }
        require(quantities.size in 1..MAX_DISTINCT_PRODUCTS)
        require(days in 1..365)
        require(quantities.all { (id, qty) -> id.isNotBlank() && qty in 1..MAX_QTY_PER_PRODUCT })
        val requested = quantities.toMap()
        val rentalRef = db.collection(Constants.RENTALS).document()

        return db.runTransaction { transaction ->
            // All reads must precede writes.
            val products = requested.map { (id, qty) ->
                val ref = db.collection(Constants.EQUIPMENT).document(id)
                val product = requireNotNull(transaction.get(ref).toObject(Equipment::class.java)) {
                    "Equipment not found: $id"
                }
                require(product.availableQuantity >= qty) { "Insufficient stock for ${product.name}" }
                Triple(ref, product, qty)
            }
            val items = products.map { (ref, product, qty) ->
                RentalItem(ref.id, product.name, qty, product.pricePerDay)
            }
            val total = items.sumOf { it.pricePerDay * it.qty } * days
            products.forEachIndexed { index, (ref, product, qty) ->
                transaction.update(ref, mapOf(
                    "availableQuantity" to product.availableQuantity - qty,
                    "lastRentalId" to rentalRef.id,
                    "lastRentalItemIndex" to index
                ))
            }
            transaction.set(rentalRef, mapOf(
                "id" to rentalRef.id,
                "userId" to uid,
                "items" to items,
                "days" to days,
                "totalCost" to total,
                "status" to RentalStatus.RENTED,
                "rentDate" to System.currentTimeMillis(),
                "returnDate" to null
            ))
            rentalRef.id
        }
    }

    fun markReturned(rentalId: String): Task<Unit> {
        require(rentalId.isNotBlank())
        val rentalRef = db.collection(Constants.RENTALS).document(rentalId)
        return db.runTransaction { transaction ->
            val rental = requireNotNull(transaction.get(rentalRef).toObject(Rental::class.java)) {
                "Rental not found"
            }
            check(rental.status == RentalStatus.RENTED) { "Rental has already been returned" }
            val stock = rental.items.groupBy { it.equipmentId }.map { (id, items) ->
                val ref = db.collection(Constants.EQUIPMENT).document(id)
                val product = requireNotNull(transaction.get(ref).toObject(Equipment::class.java)) {
                    "Equipment no longer exists: $id"
                }
                val increase = items.sumOf { it.qty }
                Triple(ref, product.availableQuantity, increase)
            }
            stock.forEach { (ref, available, increase) ->
                transaction.update(ref, "availableQuantity", Math.addExact(available, increase))
            }
            transaction.update(rentalRef, mapOf(
                "status" to RentalStatus.RETURNED,
                "returnDate" to maxOf(System.currentTimeMillis(), rental.rentDate)
            ))
            Unit
        }
    }
}
