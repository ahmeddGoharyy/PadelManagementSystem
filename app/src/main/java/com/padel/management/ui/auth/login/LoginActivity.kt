package com.padel.management.ui.auth.login

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.model.User
import com.padel.management.databinding.ActivityLoginBinding
import com.padel.management.ui.auth.AuthState
import com.padel.management.ui.auth.AuthValidator
import com.padel.management.ui.auth.forgotpassword.ForgotPasswordActivity
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.auth.signup.SignUpActivity
import com.padel.management.ui.player.applySystemBarInsets

class LoginActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, LoginActivity::class.java)
    }

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionPrefs
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.content, bottom = binding.content)
        session = SessionPrefs(this)

        if (savedInstanceState == null && session.savedEmail.isNotEmpty()) {
            binding.etEmail.setText(session.savedEmail)
            binding.cbRememberMe.isChecked = true
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnGoToSignUp.setOnClickListener { startActivity(SignUpActivity.intent(this)) }
        binding.btnForgotPassword.setOnClickListener {
            startActivity(ForgotPasswordActivity.intent(this, binding.etEmail.text.toString().trim()))
        }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) attemptLogin()
            false
        }

        viewModel.loginState.observe(this, ::render)
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        binding.tilEmail.error = if (AuthValidator.isValidEmail(email)) null else getString(R.string.auth_error_email)
        binding.tilPassword.error = if (AuthValidator.isValidPassword(password)) null
            else getString(R.string.auth_error_password, AuthValidator.MIN_PASSWORD_LENGTH)
        if (binding.tilEmail.error != null || binding.tilPassword.error != null) return

        viewModel.login(email, password)
    }

    private fun render(state: AuthState<User>) {
        val loading = state is AuthState.Loading
        binding.progress.isVisible = loading
        binding.btnLogin.isEnabled = !loading
        when (state) {
            is AuthState.Success -> onLoggedIn(state.data)
            is AuthState.Error -> Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            AuthState.Loading -> Unit
        }
    }

    private fun onLoggedIn(user: User) {
        val remember = binding.cbRememberMe.isChecked
        session.rememberMe = remember
        session.savedEmail = if (remember) user.email else ""
        startActivity(homeIntentFor(this, user))
        finish()
    }
}
