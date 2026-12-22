package com.padel.management.ui.owner

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.firestore.FirebaseFirestoreException
import com.padel.management.R

/** Firebase saves wait silently without internet, so the owner screens check before saving. */
fun Context.isOnline(): Boolean {
    val manager = getSystemService(ConnectivityManager::class.java)
    val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
    return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

/** A readable message for a failed owner action. */
fun Context.ownerErrorMessage(error: Exception): String =
    when ((error as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> getString(R.string.owner_error_permission)
        FirebaseFirestoreException.Code.UNAVAILABLE -> getString(R.string.owner_error_offline)
        else -> error.localizedMessage ?: getString(R.string.owner_error_action)
    }
