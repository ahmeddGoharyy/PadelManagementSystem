package com.padel.management.ui.auth.splash

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.padel.management.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // TODO (M2): check auth state / remember me, then route to Login, Player Home or Owner Dashboard.
    }
}
