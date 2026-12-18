package com.padel.management.data.repository

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.padel.management.data.model.Equipment
import com.padel.management.data.remote.FirebaseProvider
import com.padel.management.utils.Constants

/** Reads equipment from Firestore for the search screen (M4). */
class SearchRepository(private val db: FirebaseFirestore = FirebaseProvider.firestore) {

    /** All equipment, sorted by name. The search screen filters this list while the user types. */
    fun getAllEquipment(): Task<List<Equipment>> =
        db.collection(Constants.EQUIPMENT)
            .orderBy("nameLower")
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Equipment::class.java))
            }

    /** The product with this barcode, or null if no product has it. */
    fun findByBarcode(barcode: String): Task<Equipment?> =
        db.collection(Constants.EQUIPMENT)
            .whereEqualTo("barcode", barcode)
            .limit(1)
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Equipment::class.java).firstOrNull())
            }
}
