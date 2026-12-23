package com.padel.management.data.repository

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.model.Rental
import com.padel.management.data.model.RentalStatus
import com.padel.management.data.remote.FirebaseProvider
import com.padel.management.data.remote.RentalTransactions
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.utils.Constants

/** Data access for owner category/equipment management, returns, and date reports. */
class OwnerRepository(
    private val db: FirebaseFirestore = FirebaseProvider.firestore,
    private val transactions: RentalTransactions = RentalTransactions(db)
) {

    // Reads all categories, sorted by name.
    fun getCategories(): Task<List<Category>> =
        db.collection(Constants.CATEGORIES)
            .orderBy("name")
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Category::class.java))
            }

    // Saves a new category if its name is not already used.
    fun addCategory(name: String, imageUrl: String = ""): Task<Category> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Tasks.forException(IllegalArgumentException("Category name is required"))
        }
        val ref = db.collection(Constants.CATEGORIES).document()
        val category = Category(
            id = ref.id,
            name = cleanName,
            imageUrl = imageUrl.trim()
        )
        return checkCategoryName(null, cleanName).onSuccessTask {
            ref.set(category).onSuccessTask { Tasks.forResult(category) }
        }
    }

    // Changes a category if the new name is not already used.
    fun updateCategory(categoryId: String, name: String, imageUrl: String = ""): Task<Category> {
        val cleanName = name.trim()
        if (categoryId.isBlank() || cleanName.isEmpty()) {
            return Tasks.forException(IllegalArgumentException("Category id and name are required"))
        }
        val category = Category(
            id = categoryId,
            name = cleanName,
            imageUrl = imageUrl.trim()
        )
        return checkCategoryName(categoryId, cleanName).onSuccessTask {
            db.collection(Constants.CATEGORIES)
                .document(categoryId)
                .set(category)
                .onSuccessTask { Tasks.forResult(category) }
        }
    }

    // Stops two categories from having the same name.
    private fun checkCategoryName(categoryId: String?, name: String): Task<Unit> =
        getCategories().onSuccessTask { all ->
            if (OwnerValidator.isDuplicateCategory(all, categoryId, name)) {
                Tasks.forException(IllegalStateException("A category named $name already exists"))
            } else {
                Tasks.forResult(Unit)
            }
        }

    // Stops a repeated barcode, or a repeated name inside one category.
    private fun checkEquipment(
        equipmentId: String?,
        name: String,
        categoryId: String,
        barcode: String
    ): Task<Unit> =
        getAllEquipment().onSuccessTask { all ->
            val problem = OwnerValidator.duplicateEquipmentProblem(all, equipmentId, name, categoryId, barcode)
            if (problem != null) Tasks.forException(IllegalStateException(problem)) else Tasks.forResult(Unit)
        }

    // Deletes a category only when it has no equipment.
    fun deleteCategory(categoryId: String): Task<Void> {
        if (categoryId.isBlank()) {
            return Tasks.forException(IllegalArgumentException("Category id is required"))
        }
        return db.collection(Constants.EQUIPMENT)
            .whereEqualTo("categoryId", categoryId)
            .limit(1)
            .get()
            .onSuccessTask { snapshot ->
                if (!snapshot.isEmpty) {
                    Tasks.forException(
                        IllegalStateException("Cannot delete a category that still has equipment")
                    )
                } else {
                    db.collection(Constants.CATEGORIES)
                        .document(categoryId)
                        .delete()
                }
            }
    }

    // Reads all equipment, sorted by name.
    fun getAllEquipment(): Task<List<Equipment>> =
        db.collection(Constants.EQUIPMENT)
            .orderBy("nameLower")
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Equipment::class.java))
            }

    // Reads the equipment of one category.
    fun getEquipmentByCategory(categoryId: String): Task<List<Equipment>> =
        db.collection(Constants.EQUIPMENT)
            .whereEqualTo("categoryId", categoryId)
            .orderBy("nameLower")
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObjects(Equipment::class.java))
            }

    // Reads one item by its id, or nothing if it is missing.
    fun getEquipment(equipmentId: String): Task<Equipment?> =
        db.collection(Constants.EQUIPMENT)
            .document(equipmentId)
            .get()
            .onSuccessTask { snapshot ->
                Tasks.forResult(snapshot.toObject(Equipment::class.java))
            }

    // Saves a new item after checking for duplicates.
    fun addEquipment(
        name: String,
        categoryId: String,
        pricePerDay: Double,
        availableQuantity: Int,
        barcode: String = "",
        imageUrl: String = ""
    ): Task<Equipment> {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || categoryId.isBlank() || pricePerDay < 0.0 || availableQuantity < 0) {
            return Tasks.forException(IllegalArgumentException("Invalid equipment details"))
        }
        val ref = db.collection(Constants.EQUIPMENT).document()
        val equipment = Equipment(
            id = ref.id,
            name = cleanName,
            nameLower = cleanName.lowercase(),
            categoryId = categoryId,
            pricePerDay = pricePerDay,
            availableQuantity = availableQuantity,
            barcode = barcode.trim(),
            imageUrl = imageUrl.trim()
        )
        val payload = mapOf(
            "id" to equipment.id,
            "name" to equipment.name,
            "nameLower" to equipment.nameLower,
            "categoryId" to equipment.categoryId,
            "pricePerDay" to equipment.pricePerDay,
            "availableQuantity" to equipment.availableQuantity,
            "barcode" to equipment.barcode,
            "imageUrl" to equipment.imageUrl
        )
        return checkEquipment(null, cleanName, categoryId, barcode).onSuccessTask {
            ref.set(payload).onSuccessTask { Tasks.forResult(equipment) }
        }
    }

    // Updates an item without losing rentals made during editing.
    fun updateEquipment(
        equipmentId: String,
        name: String,
        categoryId: String,
        pricePerDay: Double,
        availableQuantity: Int,
        loadedQuantity: Int,
        barcode: String = "",
        imageUrl: String = ""
    ): Task<Void> {
        val cleanName = name.trim()
        if (equipmentId.isBlank() || cleanName.isEmpty() || categoryId.isBlank() ||
            pricePerDay < 0.0 || availableQuantity < 0
        ) {
            return Tasks.forException(IllegalArgumentException("Invalid equipment details"))
        }
        val updates = mapOf(
            "name" to cleanName,
            "nameLower" to cleanName.lowercase(),
            "categoryId" to categoryId,
            "pricePerDay" to pricePerDay,
            "availableQuantity" to availableQuantity,
            "barcode" to barcode.trim(),
            "imageUrl" to imageUrl.trim()
        )
        val ref = db.collection(Constants.EQUIPMENT).document(equipmentId)
        // A player may rent this item while the edit screen is open, so read the live stock first.
        return checkEquipment(equipmentId, cleanName, categoryId, barcode).onSuccessTask {
            db.runTransaction<Void> { transaction ->
                val current = requireNotNull(transaction.get(ref).getLong("availableQuantity")) {
                    "Equipment not found"
                }.toInt()
                val quantity = checkNotNull(
                    OwnerValidator.quantityToSave(loadedQuantity, availableQuantity, current)
                ) { "Stock changed to $current while you were editing. Reopen this item and try again." }
                transaction.update(ref, updates + ("availableQuantity" to quantity))
                null
            }
        }
    }

    // Deletes an item only when it is not in an active rental.
    fun deleteEquipment(equipmentId: String): Task<Void> {
        if (equipmentId.isBlank()) {
            return Tasks.forException(IllegalArgumentException("Equipment id is required"))
        }
        return getActiveRentals().onSuccessTask { activeRentals ->
            val inActiveRental = activeRentals.any { rental ->
                rental.items.any { it.equipmentId == equipmentId }
            }
            if (inActiveRental) {
                Tasks.forException(
                    IllegalStateException("Cannot delete equipment that is currently in an active rental")
                )
            } else {
                db.collection(Constants.EQUIPMENT)
                    .document(equipmentId)
                    .delete()
            }
        }
    }

    // Reads the rentals that are not returned yet, newest first.
    fun getActiveRentals(): Task<List<Rental>> =
        db.collection(Constants.RENTALS)
            .whereEqualTo("status", RentalStatus.RENTED)
            .get()
            .onSuccessTask { snapshot ->
                val rentals = snapshot.toObjects(Rental::class.java)
                    .sortedByDescending { it.rentDate }
                Tasks.forResult(rentals)
            }

    /**
     * Returns all rentals that were either rented or returned within [startMillis, endMillis).
     * Uses single-field queries so no extra composite index is required.
     */
    fun getRentalsForDateRange(startMillis: Long, endMillis: Long): Task<List<Rental>> {
        val rentedTask = db.collection(Constants.RENTALS)
            .whereGreaterThanOrEqualTo("rentDate", startMillis)
            .whereLessThan("rentDate", endMillis)
            .orderBy("rentDate", Query.Direction.DESCENDING)
            .get()

        val returnedTask = db.collection(Constants.RENTALS)
            .whereGreaterThanOrEqualTo("returnDate", startMillis)
            .whereLessThan("returnDate", endMillis)
            .orderBy("returnDate", Query.Direction.DESCENDING)
            .get()

        return Tasks.whenAllSuccess<QuerySnapshot>(rentedTask, returnedTask)
            .onSuccessTask { snapshots ->
                val merged = LinkedHashMap<String, Rental>()
                for (snapshot in snapshots) {
                    for (rental in snapshot.toObjects(Rental::class.java)) {
                        merged[rental.id] = rental
                    }
                }
                val sorted = merged.values.sortedByDescending { rental ->
                    maxOf(rental.rentDate, rental.returnDate ?: 0L)
                }
                Tasks.forResult(sorted)
            }
    }

    // Marks a rental as returned and puts the stock back.
    fun markReturned(rentalId: String): Task<Unit> =
        try {
            transactions.markReturned(rentalId)
        } catch (e: IllegalArgumentException) {
            Tasks.forException(e)
        }
}
