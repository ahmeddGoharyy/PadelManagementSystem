package com.padel.management.ui.player

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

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
 */
fun applySystemBarInsets(root: View, top: View?, bottom: View?) {
    val topStart = top?.paddingTop ?: 0
    val bottomStart = bottom?.paddingBottom ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        top?.updatePadding(top = topStart + bars.top)
        bottom?.updatePadding(bottom = bottomStart + bars.bottom)
        insets
    }
}
