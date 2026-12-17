package com.padel.management.ui.auth.forgotpassword

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.repository.AuthRepository
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.authMessageRes

class ForgotPasswordViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    /** Success carries the email the link was sent to. */
    private val _resetState = MutableLiveData<AuthState<String>>()
    val resetState: LiveData<AuthState<String>> = _resetState

    fun sendResetLink(email: String) {
        if (_resetState.value is AuthState.Loading) return
        _resetState.value = AuthState.Loading
        authRepository.sendPasswordReset(email)
            .addOnSuccessListener { _resetState.value = AuthState.Success(email) }
            .addOnFailureListener { _resetState.value = AuthState.Error(it.authMessageRes()) }
    }
}
