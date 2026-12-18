package com.padel.management.ui.player.search

import com.padel.management.data.model.Equipment

/**
 * Keeps the products whose name contains [query], ignoring upper/lower case.
 * Typing a full barcode number also finds its product.
 * An empty query keeps every product.
 */
fun filterEquipment(all: List<Equipment>, query: String): List<Equipment> {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return all
    return all.filter { it.name.lowercase().contains(text) || it.barcode == text }
}
