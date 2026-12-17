package com.padel.management.ui.auth.splash

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.padel.management.data.local.SessionPrefs
import com.padel.management.databinding.ActivitySplashBinding
import com.padel.management.ui.auth.homeIntentFor
import com.padel.management.ui.auth.login.LoginActivity

/** Launcher screen: routes to Login, Player Home or Owner Dashboard. */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val viewModel: SplashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.destination.observe(this) { destination ->
            val next = when (destination) {
                is SplashDestination.Home -> homeIntentFor(this, destination.user)
                SplashDestination.Login -> LoginActivity.intent(this)
            }
            startActivity(next)
            finish()
        }
        viewModel.start(rememberMe = SessionPrefs(this).rememberMe)
    }
}
