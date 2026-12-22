package com.padel.management.ui.auth

import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.padel.management.R
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.model.User
import com.padel.management.data.model.UserRole
import com.padel.management.data.repository.AuthRepository
import com.padel.management.data.repository.CartRepository
import com.padel.management.ui.auth.login.LoginActivity
import com.padel.management.ui.owner.dashboard.OwnerDashboardActivity
import com.padel.management.ui.player.home.HomeActivity

/** State of an auth action (login, sign up, reset email). */
sealed class AuthState<out T> {
    data object Loading : AuthState<Nothing>()
    data class Success<T>(val data: T) : AuthState<T>()
    data class Error(@StringRes val messageRes: Int) : AuthState<Nothing>()
}

/** Owners go to the dashboard, everyone else to the player home. Clears the back stack. */
fun homeIntentFor(context: Context, user: User): Intent {
    val intent = if (user.role == UserRole.OWNER) {
        OwnerDashboardActivity.intent(context)
    } else {
        Intent(context, HomeActivity::class.java)
    }
    return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}

/** A readable message for a Firebase Auth/Firestore failure. */
@StringRes
fun Exception?.authMessageRes(): Int = when (this) {
    is FirebaseAuthWeakPasswordException -> R.string.auth_error_weak_password
    is FirebaseAuthUserCollisionException -> R.string.auth_error_email_in_use
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> R.string.auth_error_wrong_credentials
    is FirebaseTooManyRequestsException -> R.string.auth_error_too_many_requests
    is FirebaseNetworkException -> R.string.auth_error_network
    else -> R.string.auth_error_generic
}

/**
 * Asks for confirmation, then signs out, forgets "remember me", empties the
 * cart and returns to the login screen with a fresh back stack.
 */
fun Activity.confirmLogout() {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.auth_logout)
        .setMessage(R.string.auth_logout_confirm)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.auth_logout) { _, _ ->
            AuthRepository().logout()
            SessionPrefs(this).clearSession()
            CartRepository.clear()
            startActivity(
                LoginActivity.intent(this)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        }
        .show()
        .getButton(DialogInterface.BUTTON_POSITIVE)
        .setTextColor(ContextCompat.getColor(this, R.color.owner_error))
}
