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

// The name used to find the calendar when it is open.
private const val TAG_DATE_PICKER = "birthdate_picker"

// Sign Up screen: creates a new player account.
class SignUpActivity : AppCompatActivity() {

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivitySignUpBinding
    // The helper class that talks to Firebase.
    private val authRepository = AuthRepository()

    /** The chosen birthdate, or null if nothing is chosen yet. */
    private var birthdate: Long? = null

    // How the date is shown, for example 10 Dec 2000.
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Connect this file to its XML layout and show it.
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.content, bottom = binding.content)

        // The calendar returns UTC dates, so show them in UTC too.
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")

        // What each button does.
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

    // Keeps the chosen date and shows it in the field.
    private fun setBirthdate(date: Long) {
        birthdate = date
        binding.etBirthdate.setText(dateFormat.format(date))
        binding.tilBirthdate.error = null
    }

    // Opens the calendar to choose the birthdate.
    private fun showDatePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_DATE_PICKER) != null) return
        // Allow dates from 1900 until today only.
        val constraints = CalendarConstraints.Builder()
            .setStart(AuthValidator.MIN_BIRTHDATE)
            .setEnd(MaterialDatePicker.todayInUtcMilliseconds())
            .setValidator(DateValidatorPointBackward.now())
            .build()
        // Build the calendar.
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

    // When the user presses OK, keep the date.
    private fun listenToPicker(picker: MaterialDatePicker<*>) {
        picker.addOnPositiveButtonClickListener { selection ->
            if (selection is Long) {
                setBirthdate(selection)
            }
        }
    }

    // Checks all the fields, then asks Firebase to create the account.
    private fun attemptSignUp() {
        // Read what the user typed.
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val date = birthdate
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirmPassword.text.toString()

        // Show a red message under each wrong field (null means no error).
        binding.tilName.error = if (AuthValidator.isValidName(name)) null else getString(R.string.auth_error_name)
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        binding.tilPhone.error = if (AuthValidator.isValidPhone(phone)) null else getString(R.string.auth_error_phone)
        binding.tilBirthdate.error = if (AuthValidator.isValidBirthdate(date)) null
            else getString(R.string.auth_error_birthdate)
        binding.tilPassword.error = if (AuthValidator.isValidPassword(password)) null
            else getString(R.string.auth_error_password, AuthValidator.MIN_PASSWORD_LENGTH)
        binding.tilConfirmPassword.error = if (confirm == password) null else getString(R.string.auth_error_password_match)

        // Stop here if any field is wrong.
        val fields = listOf(binding.tilName, binding.tilEmail, binding.tilPhone,
            binding.tilBirthdate, binding.tilPassword, binding.tilConfirmPassword)
        if (date == null || fields.any { it.error != null }) return

        // Ask Firebase, then wait for success or failure.
        showLoading(true)
        authRepository.signUp(name, email, phone, date, password)
            .addOnSuccessListener { user -> openHome(user) }
            .addOnFailureListener { error -> showError(error) }
    }

    // Shows the spinning circle and turns the button off while waiting.
    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnSignUp.isEnabled = !loading
    }

    // Hides the circle and shows the error at the bottom of the screen.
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
