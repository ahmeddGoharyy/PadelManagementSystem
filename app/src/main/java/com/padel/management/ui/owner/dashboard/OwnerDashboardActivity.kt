package com.padel.management.ui.owner.dashboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.databinding.ActivityOwnerDashboardBinding
import com.padel.management.ui.auth.confirmLogout
import com.padel.management.ui.owner.categories.OwnerCategoriesActivity
import com.padel.management.ui.owner.equipment.OwnerEquipmentListActivity
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

class OwnerDashboardActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, OwnerDashboardActivity::class.java)
    }

    private lateinit var binding: ActivityOwnerDashboardBinding
    private val viewModel: OwnerDashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOwnerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.scrollContent)

        binding.btnRetry.setOnClickListener { viewModel.loadSummary() }
        binding.cardCategories.setOnClickListener {
            startActivity(OwnerCategoriesActivity.intent(this))
        }
        binding.cardEquipment.setOnClickListener {
            startActivity(OwnerEquipmentListActivity.intent(this))
        }
        binding.cardReport.setOnClickListener { showComingSoon() }

        viewModel.summary.observe(this, ::renderSummary)
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadSummary()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_auth_logout, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_logout -> {
            confirmLogout()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun renderSummary(state: UiState<DashboardSummary>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        when (state) {
            is UiState.Success -> {
                val data = state.data
                binding.tvCategoriesCount.text = data.categoriesCount.toString()
                binding.tvEquipmentCount.text = data.equipmentCount.toString()
                binding.tvActiveRentalsCount.text = data.activeRentalsCount.toString()
                binding.tvAvailableUnits.text = getString(
                    R.string.owner_stat_units_available,
                    data.totalAvailableUnits
                )
            }
            is UiState.Error -> {
                binding.tvError.text = state.message ?: getString(R.string.owner_error_dashboard)
            }
            UiState.Loading -> Unit
        }
    }

    private fun showComingSoon() {
        Snackbar.make(binding.root, R.string.owner_coming_soon, Snackbar.LENGTH_SHORT).show()
    }
}
