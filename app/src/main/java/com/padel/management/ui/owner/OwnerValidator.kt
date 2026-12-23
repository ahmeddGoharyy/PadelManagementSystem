package com.padel.management.ui.owner

import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import java.util.Calendar
import java.util.TimeZone

/** Input checks and date range helpers for the owner screens. */
object OwnerValidator {

    // A name must not be empty.
    fun isValidName(name: String): Boolean = name.trim().isNotEmpty()

    /** True when another category (not [categoryId]) already uses [name], ignoring capital letters. */
    fun isDuplicateCategory(categories: List<Category>, categoryId: String?, name: String): Boolean =
        categories.any { it.id != categoryId && it.name.trim().equals(name.trim(), ignoreCase = true) }

    /**
     * Why this equipment cannot be saved, or null when it is fine. A barcode must be unique
     * (empty is allowed). A name must be unique inside its category.
     */
    fun duplicateEquipmentProblem(
        all: List<Equipment>,
        equipmentId: String?,
        name: String,
        categoryId: String,
        barcode: String
    ): String? {
        val others = all.filter { it.id != equipmentId }
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isNotEmpty()) {
            others.firstOrNull { it.barcode.trim() == cleanBarcode }?.let {
                return "This barcode is already used by ${it.name}"
            }
        }
        val sameName = others.any {
            it.categoryId == categoryId && it.name.trim().equals(name.trim(), ignoreCase = true)
        }
        return if (sameName) "This category already has an item with this name" else null
    }

    // A category must be chosen.
    fun isValidCategoryId(categoryId: String): Boolean = categoryId.isNotBlank()

    // Turns text into a price of 0 or more, or null if it is wrong.
    fun parsePrice(text: String): Double? {
        val value = text.trim().toDoubleOrNull() ?: return null
        return if (value.isFinite() && value >= 0.0) value else null
    }

    // Turns text into a whole quantity of 0 or more, or null if it is wrong.
    fun parseQuantity(text: String): Int? {
        val value = text.trim().toIntOrNull() ?: return null
        return if (value >= 0) value else null
    }

    /**
     * The stock to save after editing. [loaded] is what the edit screen showed, [current] is the
     * stock now. Untouched field: keep [current]. Returns null when both changed (conflict).
     */
    fun quantityToSave(loaded: Int, entered: Int, current: Int): Int? = when {
        entered == loaded -> current
        current == loaded -> entered
        else -> null
    }

    /** Returns [startOfDay, startOfNextDay) in epoch millis for the day containing [dayMillis]. */
    fun dayBoundsMillis(
        dayMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val end = calendar.timeInMillis
        return start to end
    }
}
