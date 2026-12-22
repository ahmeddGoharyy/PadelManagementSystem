package com.padel.management.ui.auth.forgotpassword

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.repository.AuthRepository
import com.padel.management.databinding.ActivityForgotPasswordBinding
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.auth.getErrorMessage
import com.padel.management.ui.player.applySystemBarInsets

// Forgot Password screen: Firebase emails a link to set a new password.
class ForgotPasswordActivity : AppCompatActivity() {

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityForgotPasswordBinding
    // The helper class that talks to Firebase.
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Connect this file to its XML layout and show it.
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.content)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        if (savedInstanceState == null) {
            // The email that was typed on the login screen.
            binding.etEmail.setText(intent.getStringExtra("email"))
        }
        // What each button does.
        binding.btnSend.setOnClickListener { attemptSend() }
        binding.btnBackToLogin.setOnClickListener { finish() }
    }

    // Checks the email, then asks Firebase to send the link.
    private fun attemptSend() {
        val email = binding.etEmail.text.toString().trim()
        // Show a red message if the email is wrong, and stop.
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        if (binding.tilEmail.error != null) return

        // Hide the old message, then ask Firebase.
        binding.groupSent.isVisible = false
        showLoading(true)
        authRepository.sendPasswordReset(email)
            .addOnSuccessListener { showSent(email) }
            .addOnFailureListener { error -> showError(error) }
    }

    // Shows the spinning circle and turns the button off while waiting.
    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnSend.isEnabled = !loading
    }

    // The email was sent: show the message.
    private fun showSent(email: String) {
        showLoading(false)
        binding.tvSent.text = getString(R.string.auth_reset_sent, email)
        binding.groupSent.isVisible = true
    }

    // Hides the circle and shows the error at the bottom of the screen.
    private fun showError(error: Exception) {
        showLoading(false)
        Snackbar.make(binding.root, getErrorMessage(error), Snackbar.LENGTH_LONG).show()
    }
}
