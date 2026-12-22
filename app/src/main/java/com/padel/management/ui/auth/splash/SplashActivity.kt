package com.padel.management.ui.auth.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.padel.management.data.local.SessionPrefs
import com.padel.management.data.repository.AuthRepository
import com.padel.management.databinding.ActivitySplashBinding
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.auth.login.LoginActivity

private const val SPLASH_TIME = 1500L // 1.5 seconds

/** Launcher screen: routes to Login, Player Home or Owner Dashboard. */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Show the logo for a moment, then decide where to go.
        Handler(Looper.getMainLooper()).postDelayed({ checkUser() }, SPLASH_TIME)
    }

    /** Keeps the user signed in only if they ticked "remember me". */
    private fun checkUser() {
        if (isDestroyed) return

        val rememberMe = SessionPrefs(this).rememberMe
        if (!rememberMe || !authRepository.isSignedIn) {
            authRepository.logout()
            openScreen(Intent(this, LoginActivity::class.java))
            return
        }
        authRepository.getProfile()
            .addOnSuccessListener { user -> openScreen(homeIntentFor(this, user)) }
            .addOnFailureListener { openScreen(Intent(this, LoginActivity::class.java)) }
    }

    private fun openScreen(intent: Intent) {
        if (isDestroyed) return // the screen was rotated or closed
        startActivity(intent)
        finish()
    }
}
