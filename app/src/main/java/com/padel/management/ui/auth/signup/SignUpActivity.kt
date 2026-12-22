package com.padel.management.ui.auth.signup

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.model.User
import com.padel.management.databinding.ActivitySignUpBinding
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.player.applySystemBarInsets
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class SignUpActivity : AppCompatActivity() {

    companion object {
        private const val TAG_DATE_PICKER = "birthdate_picker"

        fun intent(context: Context): Intent = Intent(context, SignUpActivity::class.java)
    }

    private lateinit var binding: ActivitySignUpBinding
    private val viewModel: SignUpViewModel by viewModels()

    /** MaterialDatePicker returns UTC midnight, so format in UTC too. */
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.content, bottom = binding.content)

        binding.etBirthdate.setOnClickListener { showDatePicker() }
        binding.tilBirthdate.setEndIconOnClickListener { showDatePicker() }
        binding.btnSignUp.setOnClickListener { attemptSignUp() }
        binding.btnGoToLogin.setOnClickListener { finish() }

        // Re-attach the listener if the picker survived a rotation.
        (supportFragmentManager.findFragmentByTag(TAG_DATE_PICKER) as? MaterialDatePicker<*>)
            ?.let(::listenToPicker)

        viewModel.birthdate.observe(this) { millis ->
            binding.etBirthdate.setText(millis?.let(dateFormat::format).orEmpty())
            if (millis != null) binding.tilBirthdate.error = null
        }
        viewModel.signUpState.observe(this, ::render)
    }

    private fun showDatePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_DATE_PICKER) != null) return
        val constraints = CalendarConstraints.Builder()
            .setStart(AuthValidator.MIN_BIRTHDATE)
            .setEnd(MaterialDatePicker.todayInUtcMilliseconds())
            .setValidator(DateValidatorPointBackward.now())
            .build()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.auth_birthdate_picker_title)
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setCalendarConstraints(constraints)
            .apply { viewModel.birthdate.value?.let(::setSelection) }
            .build()
        listenToPicker(picker)
        picker.show(supportFragmentManager, TAG_DATE_PICKER)
    }

    private fun listenToPicker(picker: MaterialDatePicker<*>) {
        picker.addOnPositiveButtonClickListener { selection ->
            (selection as? Long)?.let(viewModel::setBirthdate)
        }
    }

    private fun attemptSignUp() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirmPassword.text.toString()

        binding.tilName.error = if (AuthValidator.isValidName(name)) null else getString(R.string.auth_error_name)
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        binding.tilPhone.error = if (AuthValidator.isValidPhone(phone)) null else getString(R.string.auth_error_phone)
        binding.tilBirthdate.error = if (AuthValidator.isValidBirthdate(viewModel.birthdate.value)) null
            else getString(R.string.auth_error_birthdate)
        binding.tilPassword.error = if (AuthValidator.isValidPassword(password)) null
            else getString(R.string.auth_error_password, AuthValidator.MIN_PASSWORD_LENGTH)
        binding.tilConfirmPassword.error = if (confirm == password) null else getString(R.string.auth_error_password_match)

        val fields = listOf(binding.tilName, binding.tilEmail, binding.tilPhone,
            binding.tilBirthdate, binding.tilPassword, binding.tilConfirmPassword)
        if (fields.any { it.error != null }) return

        viewModel.signUp(name, email, phone, password)
    }

    private fun render(state: AuthState<User>) {
        val loading = state is AuthState.Loading
        binding.progress.isVisible = loading
        binding.btnSignUp.isEnabled = !loading
        when (state) {
            is AuthState.Success -> {
                // New users stay signed in, as if they had ticked "remember me" on login.
                SessionPrefs(this).apply {
                    rememberMe = true
                    savedEmail = state.data.email
                }
                startActivity(homeIntentFor(this, state.data))
                finish()
            }
            is AuthState.Error -> Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            AuthState.Loading -> Unit
        }
    }
}
