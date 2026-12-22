package com.padel.management.ui.player.rentals

import com.padel.management.data.repository.PlayerRentalRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.padel.management.R
import com.padel.management.data.model.Rental
import com.padel.management.data.model.RentalStatus
import com.padel.management.databinding.ActivityMyRentalsBinding
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

/** The player's rental history: date, items, days, total cost and status. */
class MyRentalsActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, MyRentalsActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityMyRentalsBinding
    // The helper class that reads this player's rentals from Firebase.
    private val rentals = PlayerRentalRepository()
    private val adapter = RentalAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityMyRentalsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvRentals)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvRentals.layoutManager = LinearLayoutManager(this)
        binding.rvRentals.adapter = adapter
        binding.btnRetry.setOnClickListener { loadRentals() }
        binding.btnBrowse.setOnClickListener { finish() }

        loadRentals()
    }

    /** Coming back later: reload, the owner may have marked a rental returned. */
    override fun onRestart() {
        super.onRestart()
        loadRentals()
    }

    // Asks Firebase for the player's rentals, newest first.
    private fun loadRentals() {
        render(UiState.Loading)
        rentals.getMyRentals()
            .addOnSuccessListener { render(UiState.Success(it)) }
            .addOnFailureListener { render(UiState.Error(it.localizedMessage)) }
    }

    private fun render(state: UiState<List<Rental>>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.groupEmpty.isVisible = state is UiState.Success && state.data.isEmpty()
        binding.rvRentals.isVisible = state is UiState.Success
        when (state) {
            is UiState.Success -> {
                adapter.submitList(state.data)
                val active = state.data.count { it.status == RentalStatus.RENTED }
                binding.toolbar.subtitle = if (state.data.isEmpty()) null
                else resources.getQuantityString(R.plurals.player_active_rentals, active, active)
            }
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.player_error_rentals)
            UiState.Loading -> Unit
        }
    }
}
