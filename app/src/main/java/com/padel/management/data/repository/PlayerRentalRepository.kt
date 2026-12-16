package com.padel.management.data.repository

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.padel.management.data.model.Cart
import com.padel.management.data.model.Rental
import com.padel.management.data.remote.FirebaseProvider
import com.padel.management.data.remote.RentalTransactions
import com.padel.management.utils.Constants

/** Checkout and rental history for the signed-in player. */
class PlayerRentalRepository(
    private val db: FirebaseFirestore = FirebaseProvider.firestore,
    private val transactions: RentalTransactions = RentalTransactions(db)
) {

    /**
     * Creates the rental and reduces stock in one Firestore transaction.
     * Prices and the total are re-read from the live equipment documents.
     * Resolves to the new rental id.
     */
    fun submit(cart: Cart): Task<String> =
        try {
            transactions.submitRental(cart.toQuantities(), cart.days)
        } catch (e: IllegalArgumentException) {
            // submitRental validates its input (signed in, 1..4 products, days) before starting.
            Tasks.forException(e)
        }

    /**
     * The player's rentals, newest first. Security rules require the
     * userId filter; the (userId, rentDate desc) index is in firestore.indexes.json.
     */
    fun getMyRentals(): Task<List<Rental>> {
        val uid = FirebaseProvider.auth.currentUser?.uid
            ?: return Tasks.forException(IllegalStateException("Sign in first"))
        return db.collection(Constants.RENTALS)
            .whereEqualTo("userId", uid)
            .orderBy("rentDate", Query.Direction.DESCENDING)
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Rental::class.java))
            }
    }
}
