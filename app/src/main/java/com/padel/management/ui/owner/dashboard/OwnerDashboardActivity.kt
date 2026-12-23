package com.padel.management.ui.owner.dashboard

import com.padel.management.data.model.Rental
import com.padel.management.data.model.Equipment
import com.padel.management.data.model.Category
import com.padel.management.data.repository.OwnerRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import com.google.android.gms.tasks.Tasks
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.padel.management.R
import com.padel.management.databinding.ActivityOwnerDashboardBinding
import com.padel.management.ui.auth.confirmLogout
import com.padel.management.ui.owner.categories.OwnerCategoriesActivity
import com.padel.management.ui.owner.equipment.AddEditEquipmentActivity
import com.padel.management.ui.owner.equipment.OwnerEquipmentListActivity
import com.padel.management.ui.owner.report.OwnerReportActivity
import com.padel.management.ui.player.applySystemBarInsets

// The owner's home screen: shows the totals and opens the other owner screens.
class OwnerDashboardActivity : AppCompatActivity() {

    companion object {
        // Builds the message that opens this screen.
        fun intent(context: Context): Intent = Intent(context, OwnerDashboardActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityOwnerDashboardBinding
    // The helper class that reads and writes the owner's data in Firebase.
    private val repository = OwnerRepository()

    // Sets up the screen and says what each button and card does.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityOwnerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.scrollContent)

        binding.btnRetry.setOnClickListener { loadSummary() }
        binding.btnQuickAdd.setOnClickListener {
            startActivity(AddEditEquipmentActivity.addIntent(this))
        }
        for (card in listOf(binding.cardCategories, binding.cardStatCategories)) {
            card.setOnClickListener { startActivity(OwnerCategoriesActivity.intent(this)) }
        }
        for (card in listOf(binding.cardEquipment, binding.cardStatEquipment)) {
            card.setOnClickListener { startActivity(OwnerEquipmentListActivity.intent(this)) }
        }
        for (card in listOf(binding.cardReport, binding.cardStatRentals)) {
            card.setOnClickListener { startActivity(OwnerReportActivity.intent(this)) }
        }
    }

    // Reloads the numbers every time the screen appears.
    override fun onResume() {
        super.onResume()
        loadSummary()
    }

    // Reads categories, equipment and active rentals together, then counts them.
    private fun loadSummary() {
        showLoading(true)
        val categoriesTask = repository.getCategories()
        val equipmentTask = repository.getAllEquipment()
        val rentalsTask = repository.getActiveRentals()

        Tasks.whenAllSuccess<List<Any>>(categoriesTask, equipmentTask, rentalsTask)
            .addOnSuccessListener {
                showSummary(categoriesTask.result, equipmentTask.result, rentalsTask.result)
            }
            .addOnFailureListener { showError(it.localizedMessage) }
    }

    // Adds the top menu that holds Log out.
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_auth_logout, menu)
        return true
    }

    // Runs when a menu item is pressed.
    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_logout -> {
            confirmLogout()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    // Shows or hides the spinner and hides any old error.
    private fun showLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.groupError.isVisible = false
    }

    // Writes the four totals on the screen.
    private fun showSummary(categories: List<Category>, equipment: List<Equipment>, rentals: List<Rental>) {
        showLoading(false)
        binding.tvCategoriesCount.text = categories.size.toString()
        binding.tvEquipmentCount.text = equipment.size.toString()
        binding.tvActiveRentalsCount.text = rentals.size.toString()
        binding.tvAvailableUnits.text = equipment.sumOf { it.availableQuantity }.toString()
    }

    // Shows the error area with a message.
    private fun showError(message: String?) {
        showLoading(false)
        binding.groupError.isVisible = true
        binding.tvError.text = message ?: getString(R.string.owner_error_dashboard)
    }
}
