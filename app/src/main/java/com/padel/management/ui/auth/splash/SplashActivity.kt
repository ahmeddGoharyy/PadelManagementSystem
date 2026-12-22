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

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivitySplashBinding
    // The helper class that talks to Firebase.
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Connect this file to its XML layout and show it.
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Show the logo for a moment, then decide where to go.
        Handler(Looper.getMainLooper()).postDelayed({ checkUser() }, SPLASH_TIME)
    }

    /** Keeps the user signed in only if they ticked "remember me". */
    private fun checkUser() {
        if (isDestroyed) return

        val rememberMe = SessionPrefs(this).rememberMe
        // Not remembered or not signed in: go to Login.
        if (!rememberMe || !authRepository.isSignedIn) {
            authRepository.logout()
            openScreen(Intent(this, LoginActivity::class.java))
            return
        }
        // Remembered: load the profile, then open the right home page.
        authRepository.getProfile()
            .addOnSuccessListener { user -> openScreen(homeIntentFor(this, user)) }
            .addOnFailureListener { openScreen(Intent(this, LoginActivity::class.java)) }
    }

    // Opens the next screen and closes this one, so Back does not return here.
    private fun openScreen(intent: Intent) {
        if (isDestroyed) return // the screen was rotated or closed
        startActivity(intent)
        finish()
    }
}
