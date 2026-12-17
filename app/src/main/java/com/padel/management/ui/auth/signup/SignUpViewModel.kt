package com.padel.management.ui.auth.signup

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.padel.management.data.model.User
import com.padel.management.data.repository.AuthRepository
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.authMessageRes

class SignUpViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    /** Picked birthdate (UTC midnight, epoch millis); kept here so it survives rotation. */
    private val _birthdate = MutableLiveData<Long?>(null)
    val birthdate: LiveData<Long?> = _birthdate

    private val _signUpState = MutableLiveData<AuthState<User>>()
    val signUpState: LiveData<AuthState<User>> = _signUpState

    fun setBirthdate(millis: Long) {
        _birthdate.value = millis
    }

    /** Inputs are already validated by the screen. */
    fun signUp(name: String, email: String, phone: String, password: String) {
        val birthdate = _birthdate.value ?: return
        if (_signUpState.value is AuthState.Loading) return
        _signUpState.value = AuthState.Loading
        authRepository.signUp(name, email, phone, birthdate, password)
            .addOnSuccessListener { _signUpState.value = AuthState.Success(it) }
            .addOnFailureListener { _signUpState.value = AuthState.Error(it.authMessageRes()) }
    }
}
