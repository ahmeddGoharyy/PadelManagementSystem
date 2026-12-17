package com.padel.management.ui.auth.splash

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.padel.management.data.model.User
import com.padel.management.data.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the app goes after the splash screen. */
sealed class SplashDestination {
    data object Login : SplashDestination()
    data class Home(val user: User) : SplashDestination()
}

class SplashViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private companion object {
        const val MIN_SPLASH_MS = 1200L
    }

    private val _destination = MutableLiveData<SplashDestination>()
    val destination: LiveData<SplashDestination> = _destination

    private var started = false
    private var minTimePassed = false
    private var pending: SplashDestination? = null

    /**
     * Keeps a saved session only if the user ticked "remember me";
     * otherwise signs out so the login screen is shown.
     */
    fun start(rememberMe: Boolean) {
        if (started) return
        started = true

        viewModelScope.launch {
            delay(MIN_SPLASH_MS)
            minTimePassed = true
            publish()
        }

        if (!rememberMe || !authRepository.isSignedIn) {
            authRepository.logout()
            pending = SplashDestination.Login
            publish()
            return
        }
        authRepository.getProfile()
            .addOnSuccessListener { pending = SplashDestination.Home(it) }
            .addOnFailureListener { pending = SplashDestination.Login }
            .addOnCompleteListener { publish() }
    }

    private fun publish() {
        val destination = pending ?: return
        if (minTimePassed && _destination.value == null) _destination.value = destination
    }
}
