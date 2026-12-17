package com.padel.management.ui.auth.forgotpassword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.databinding.ActivityForgotPasswordBinding
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.player.applySystemBarInsets

class ForgotPasswordActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_EMAIL = "email"

        /** [email] pre-fills the field with what was typed on the login screen. */
        fun intent(context: Context, email: String): Intent =
            Intent(context, ForgotPasswordActivity::class.java).putExtra(EXTRA_EMAIL, email)
    }

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: ForgotPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.content)

        binding.toolbar.setNavigationOnClickListener { finish() }
        if (savedInstanceState == null) {
            binding.etEmail.setText(intent.getStringExtra(EXTRA_EMAIL).orEmpty())
        }
        binding.btnSend.setOnClickListener { attemptSend() }
        binding.btnBackToLogin.setOnClickListener { finish() }

        viewModel.resetState.observe(this, ::render)
    }

    private fun attemptSend() {
        val email = binding.etEmail.text.toString().trim()
        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        if (binding.tilEmail.error != null) return
        viewModel.sendResetLink(email)
    }

    private fun render(state: AuthState<String>) {
        val loading = state is AuthState.Loading
        binding.progress.isVisible = loading
        binding.btnSend.isEnabled = !loading
        binding.groupSent.isVisible = state is AuthState.Success
        when (state) {
            is AuthState.Success -> binding.tvSent.text = getString(R.string.auth_reset_sent, state.data)
            is AuthState.Error -> Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            AuthState.Loading -> Unit
        }
    }
}
