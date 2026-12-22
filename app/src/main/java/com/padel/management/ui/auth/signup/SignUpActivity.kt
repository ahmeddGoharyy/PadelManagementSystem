package com.padel.management.ui.auth.signup

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.model.User
import com.padel.management.data.repository.AuthRepository
import com.padel.management.databinding.ActivitySignUpBinding
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.auth.getErrorMessage
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.player.applySystemBarInsets
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val TAG_DATE_PICKER = "birthdate_picker"

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private val authRepository = AuthRepository()

    /** The chosen birthdate, or null if nothing is chosen yet. */
    private var birthdate: Long? = null

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.content, bottom = binding.content)

        // The calendar returns UTC dates, so show them in UTC too.
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")

        binding.etBirthdate.setOnClickListener { showDatePicker() }
        binding.tilBirthdate.setEndIconOnClickListener { showDatePicker() }
        binding.btnSignUp.setOnClickListener { attemptSignUp() }
        binding.btnGoToLogin.setOnClickListener { finish() }

        // Re-attach the listener if the picker survived a rotation.
        val openPicker = supportFragmentManager.findFragmentByTag(TAG_DATE_PICKER)
        if (openPicker is MaterialDatePicker<*>) {
            listenToPicker(openPicker)
        }

        // After a rotation, bring back the chosen date.
        if (savedInstanceState != null && savedInstanceState.containsKey("birthdate")) {
            setBirthdate(savedInstanceState.getLong("birthdate"))
        }
    }

    /** Android calls this before a rotation, so the chosen date is not lost. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val date = birthdate
        if (date != null) {
            outState.putLong("birthdate", date)
        }
    }

    private fun setBirthdate(date: Long) {
        birthdate = date
        binding.etBirthdate.setText(dateFormat.format(date))
        binding.tilBirthdate.error = null
    }

    private fun showDatePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_DATE_PICKER) != null) return
        val constraints = CalendarConstraints.Builder()
            .setStart(AuthValidator.MIN_BIRTHDATE)
            .setEnd(MaterialDatePicker.todayInUtcMilliseconds())
            .setValidator(DateValidatorPointBackward.now())
            .build()
        val builder = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.auth_birthdate_picker_title)
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setCalendarConstraints(constraints)

        // If a date was chosen before, show it again.
        val oldDate = birthdate
        if (oldDate != null) {
            builder.setSelection(oldDate)
        }

        val picker = builder.build()
        listenToPicker(picker)
        picker.show(supportFragmentManager, TAG_DATE_PICKER)
    }

    private fun listenToPicker(picker: MaterialDatePicker<*>) {
        picker.addOnPositiveButtonClickListener { selection ->
            if (selection is Long) {
                setBirthdate(selection)
            }
        }
    }

    private fun attemptSignUp() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val date = birthdate
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirmPassword.text.toString()

        binding.tilName.error = if (AuthValidator.isValidName(name)) null else getString(R.string.auth_error_name)
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        binding.tilPhone.error = if (AuthValidator.isValidPhone(phone)) null else getString(R.string.auth_error_phone)
        binding.tilBirthdate.error = if (AuthValidator.isValidBirthdate(date)) null
            else getString(R.string.auth_error_birthdate)
        binding.tilPassword.error = if (AuthValidator.isValidPassword(password)) null
            else getString(R.string.auth_error_password, AuthValidator.MIN_PASSWORD_LENGTH)
        binding.tilConfirmPassword.error = if (confirm == password) null else getString(R.string.auth_error_password_match)

        val fields = listOf(binding.tilName, binding.tilEmail, binding.tilPhone,
            binding.tilBirthdate, binding.tilPassword, binding.tilConfirmPassword)
        if (date == null || fields.any { it.error != null }) return

        showLoading(true)
        authRepository.signUp(name, email, phone, date, password)
            .addOnSuccessListener { user -> openHome(user) }
            .addOnFailureListener { error -> showError(error) }
    }

    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnSignUp.isEnabled = !loading
    }

    private fun showError(error: Exception) {
        showLoading(false)
        Snackbar.make(binding.root, getErrorMessage(error), Snackbar.LENGTH_LONG).show()
    }

    /** New users stay signed in, as if they had ticked "remember me" on login. */
    private fun openHome(user: User) {
        val session = SessionPrefs(this)
        session.rememberMe = true
        session.savedEmail = user.email
        startActivity(homeIntentFor(this, user))
        finish()
    }
}
