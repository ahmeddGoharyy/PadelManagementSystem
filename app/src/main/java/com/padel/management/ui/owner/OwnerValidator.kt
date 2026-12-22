package com.padel.management.ui.owner

import java.util.Calendar
import java.util.TimeZone

/** Input checks and date range helpers for the owner screens. */
object OwnerValidator {

    fun isValidName(name: String): Boolean = name.trim().isNotEmpty()

    fun isValidCategoryId(categoryId: String): Boolean = categoryId.isNotBlank()

    fun parsePrice(text: String): Double? {
        val value = text.trim().toDoubleOrNull() ?: return null
        return if (value.isFinite() && value >= 0.0) value else null
    }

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
