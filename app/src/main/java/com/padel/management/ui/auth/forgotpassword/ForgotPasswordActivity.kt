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

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.content)

        binding.toolbar.setNavigationOnClickListener { finish() }
        if (savedInstanceState == null) {
            // The email that was typed on the login screen.
            binding.etEmail.setText(intent.getStringExtra("email"))
        }
        binding.btnSend.setOnClickListener { attemptSend() }
        binding.btnBackToLogin.setOnClickListener { finish() }
    }

    private fun attemptSend() {
        val email = binding.etEmail.text.toString().trim()
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        if (binding.tilEmail.error != null) return

        binding.groupSent.isVisible = false
        showLoading(true)
        authRepository.sendPasswordReset(email)
            .addOnSuccessListener { showSent(email) }
            .addOnFailureListener { error -> showError(error) }
    }

    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnSend.isEnabled = !loading
    }

    private fun showSent(email: String) {
        showLoading(false)
        binding.tvSent.text = getString(R.string.auth_reset_sent, email)
        binding.groupSent.isVisible = true
    }

    private fun showError(error: Exception) {
        showLoading(false)
        Snackbar.make(binding.root, getErrorMessage(error), Snackbar.LENGTH_LONG).show()
    }
}
