package com.padel.management.ui.player

import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.padel.management.R
import com.padel.management.data.model.CartError
import java.util.Locale

/** State of a screen that loads data from Firestore. */
sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    /** [message] is the Firebase error text; null means "show the screen's own message". */
    data class Error(val message: String?) : UiState<Nothing>()
}

/**
 * The app draws edge-to-edge (target SDK 35+). Pads [top] below the status bar
 * and [bottom] above the navigation bar, keeping each view's own padding.
 * [floating] (e.g. a floating button) gets a larger bottom margin instead.
 */
fun applySystemBarInsets(root: View, top: View?, bottom: View?, floating: View? = null) {
    val topStart = top?.paddingTop ?: 0
    val bottomStart = bottom?.paddingBottom ?: 0
    val floatingStart = (floating?.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        top?.updatePadding(top = topStart + bars.top)
        bottom?.updatePadding(bottom = bottomStart + bars.bottom)
        floating?.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = floatingStart + bars.bottom }
        insets
    }
}

/** Prices are stored in EGP (see firebase/README.md). */
fun formatPrice(amount: Double): String = String.format(Locale.US, "EGP %,.2f", amount)

@StringRes
fun CartError.messageRes(): Int = when (this) {
    CartError.INVALID_QUANTITY -> R.string.player_cart_error_quantity
    CartError.OUT_OF_STOCK -> R.string.player_cart_error_stock
    CartError.TOO_MANY_PRODUCTS -> R.string.player_cart_error_products
    CartError.TOO_MANY_UNITS -> R.string.player_cart_error_units
    CartError.INVALID_DAYS -> R.string.player_cart_error_days
}

/**
 * Shown when a category or product has no photo: an emoji picked from its
 * category id or name.
 */
fun categoryIcon(categoryIdOrName: String): String {
    val key = categoryIdOrName.lowercase()
    return when {
        "racket" in key -> "\uD83C\uDFBE"    // 🎾
        "ball" in key -> "\uD83E\uDD4E"      // 🥎
        "shoe" in key -> "\uD83D\uDC5F"      // 👟
        "bag" in key -> "\uD83C\uDF92"       // 🎒
        "access" in key -> "\uD83E\uDDE2"    // 🧢
        else -> categoryIdOrName.take(1).uppercase()
    }
}
