package com.padel.management.ui.auth.login

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.model.User
import com.padel.management.data.repository.AuthRepository
import com.padel.management.databinding.ActivityLoginBinding
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.auth.forgotpassword.ForgotPasswordActivity
import com.padel.management.ui.auth.getErrorMessage
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.auth.signup.SignUpActivity
import com.padel.management.ui.player.applySystemBarInsets

// Login screen: checks the email and password, then opens the home page.
class LoginActivity : AppCompatActivity() {

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityLoginBinding
    // Saves "remember me" and the email on the phone.
    private lateinit var session: SessionPrefs
    // The helper class that talks to Firebase.
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Connect this file to its XML layout and show it.
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.content, bottom = binding.content)
        session = SessionPrefs(this)

        // Fill in the saved email from last time.
        if (savedInstanceState == null && session.savedEmail.isNotEmpty()) {
            binding.etEmail.setText(session.savedEmail)
            binding.cbRememberMe.isChecked = true
        }

        // What each button does.
        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnGoToSignUp.setOnClickListener { openSignUp() }
        binding.btnForgotPassword.setOnClickListener { openForgotPassword() }
        // The Done key on the keyboard also logs in.
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) attemptLogin()
            false
        }
    }

    // Opens the Sign Up screen.
    private fun openSignUp() {
        val intent = Intent(this, SignUpActivity::class.java)
        startActivity(intent)
    }

    /** Sends the typed email along, so the user does not type it again. */
    private fun openForgotPassword() {
        val intent = Intent(this, ForgotPasswordActivity::class.java)
        intent.putExtra("email", binding.etEmail.text.toString().trim())
        startActivity(intent)
    }

    // Checks the input, then asks Firebase to log in.
    private fun attemptLogin() {
        if (binding.progress.isVisible) return // already logging in

        // Read what the user typed.
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        // Show a red message under a wrong field (null means no error).
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        binding.tilPassword.error = if (AuthValidator.isValidPassword(password)) null
            else getString(R.string.auth_error_password, AuthValidator.MIN_PASSWORD_LENGTH)
        // Stop here if something is wrong.
        if (binding.tilEmail.error != null || binding.tilPassword.error != null) return

        // Ask Firebase, then wait for success or failure.
        showLoading(true)
        authRepository.login(email, password)
            .addOnSuccessListener { user -> openHome(user) }
            .addOnFailureListener { error -> showError(error) }
    }

    // Shows the spinning circle and turns the button off while waiting.
    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnLogin.isEnabled = !loading
    }

    // Hides the circle and shows the error at the bottom of the screen.
    private fun showError(error: Exception) {
        showLoading(false)
        Snackbar.make(binding.root, getErrorMessage(error), Snackbar.LENGTH_LONG).show()
    }

    // Login worked: save "remember me" and open the player or owner home.
    private fun openHome(user: User) {
        val remember = binding.cbRememberMe.isChecked
        session.rememberMe = remember
        session.savedEmail = if (remember) user.email else ""
        startActivity(homeIntentFor(this, user))
        finish()
    }
}
