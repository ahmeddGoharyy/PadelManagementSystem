package com.padel.management.ui.auth.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.User
import com.padel.management.data.repository.AuthRepository
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.authMessageRes

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _loginState = MutableLiveData<AuthState<User>>()
    val loginState: LiveData<AuthState<User>> = _loginState

    /** Inputs are already validated by the screen. */
    fun login(email: String, password: String) {
        if (_loginState.value is AuthState.Loading) return
        _loginState.value = AuthState.Loading
        authRepository.login(email, password)
            .addOnSuccessListener { _loginState.value = AuthState.Success(it) }
            .addOnFailureListener { _loginState.value = AuthState.Error(it.authMessageRes()) }
    }
}
