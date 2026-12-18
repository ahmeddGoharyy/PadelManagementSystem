package com.padel.management.data.repository

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.remote.FirebaseProvider
import com.padel.management.utils.Constants

/** Read-only access to categories and equipment for the player screens. */
class CatalogRepository(private val db: FirebaseFirestore = FirebaseProvider.firestore) {

    fun getCategories(): Task<List<Category>> =
        db.collection(Constants.CATEGORIES)
            .orderBy("name")
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Category::class.java))
            }

    /**
     * Products of one category, A to Z. Sorted on the phone so the query
     * needs no composite index in Firestore.
     */
    fun getEquipmentByCategory(categoryId: String): Task<List<Equipment>> =
        db.collection(Constants.EQUIPMENT)
            .whereEqualTo("categoryId", categoryId)
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(
                    snapshot.toObjects(Equipment::class.java).sortedBy { it.name.lowercase() }
                )
            }

    /** Resolves to null when the product no longer exists. */
    fun getEquipment(equipmentId: String): Task<Equipment?> =
        db.collection(Constants.EQUIPMENT)
            .document(equipmentId)
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObject(Equipment::class.java))
            }
}
