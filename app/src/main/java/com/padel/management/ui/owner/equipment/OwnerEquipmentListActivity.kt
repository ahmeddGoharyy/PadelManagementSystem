package com.padel.management.ui.owner.equipment

import com.padel.management.ui.owner.isOnline
import com.padel.management.ui.owner.ownerErrorMessage
import com.padel.management.data.repository.OwnerRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.tasks.Tasks
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.databinding.ActivityOwnerEquipmentListBinding
import com.padel.management.ui.player.applySystemBarInsets

// The owner's list of equipment, with a filter chip for each category.
class OwnerEquipmentListActivity : AppCompatActivity() {

    companion object {
        // Builds the message that opens this screen.
        fun intent(context: Context): Intent = Intent(context, OwnerEquipmentListActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityOwnerEquipmentListBinding
    // The helper class that reads and writes the owner's data in Firebase.
    private val repository = OwnerRepository()
    private var allCategories: List<Category> = emptyList()
    private var allEquipment: List<Equipment> = emptyList()
    /** The chosen filter chip; null means "All". */
    private var selectedCategoryId: String? = null
    private val adapter = OwnerEquipmentAdapter(
        onEdit = { startActivity(AddEditEquipmentActivity.editIntent(this, it.id)) },
        onDelete = { confirmDelete(it) }
    )
    private var renderedCategoryIds: List<String> = emptyList()

    // Sets up the screen, the list and the buttons.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityOwnerEquipmentListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(
            binding.root,
            top = binding.appBar,
            bottom = binding.rvEquipment,
            floating = binding.fabAddEquipment
        )

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvEquipment.layoutManager = LinearLayoutManager(this)
        binding.rvEquipment.adapter = adapter
        binding.btnRetry.setOnClickListener { loadData() }
        binding.fabAddEquipment.setOnClickListener {
            startActivity(AddEditEquipmentActivity.addIntent(this))
        }
    }

    // Reloads the list every time the screen appears.
    override fun onResume() {
        super.onResume()
        loadData()
    }

    // Reads categories and equipment together.
    private fun loadData() {
        showLoading()
        val categoriesTask = repository.getCategories()
        val equipmentTask = repository.getAllEquipment()

        Tasks.whenAllSuccess<List<Any>>(categoriesTask, equipmentTask)
            .addOnSuccessListener {
                allCategories = categoriesTask.result
                allEquipment = equipmentTask.result
                // The chosen category may have been deleted.
                if (allCategories.none { it.id == selectedCategoryId }) selectedCategoryId = null
                showList()
            }
            .addOnFailureListener { showError(it.localizedMessage) }
    }

    // Shows the spinner while data is loading.
    private fun showLoading() {
        binding.progress.isVisible = true
        binding.groupError.isVisible = false
        binding.tvEmpty.isVisible = false
        binding.rvEquipment.isVisible = false
    }

    // Shows the chips and the equipment of the chosen category.
    private fun showList() {
        val equipment = allEquipment.filter {
            selectedCategoryId == null || it.categoryId == selectedCategoryId
        }
        binding.progress.isVisible = false
        binding.groupError.isVisible = false
        renderCategoryChips(allCategories, selectedCategoryId)
        binding.scrollChips.isVisible = allCategories.isNotEmpty()
        binding.tvEmpty.isVisible = equipment.isEmpty()
        binding.rvEquipment.isVisible = equipment.isNotEmpty()
        adapter.submitEquipment(equipment, allCategories.associate { it.id to it.name })
    }

    // Shows the error area with a message.
    private fun showError(message: String?) {
        showLoading()
        binding.progress.isVisible = false
        binding.groupError.isVisible = true
        binding.tvError.text = message ?: getString(R.string.owner_error_equipment)
    }

    // Remembers the chosen category filter and updates the list.
    private fun selectCategory(categoryId: String?) {
        selectedCategoryId = categoryId
        showList()
    }

    // Builds the filter buttons: All plus one per category.
    private fun renderCategoryChips(categories: List<Category>, selectedId: String?) {
        val ids = categories.map { it.id }
        if (ids == renderedCategoryIds) return
        renderedCategoryIds = ids

        binding.chipGroupCategories.removeAllViews()

        val allChip = createFilterChip(getString(R.string.owner_filter_all), selectedId == null) {
            selectCategory(null)
        }
        binding.chipGroupCategories.addView(allChip)

        for (category in categories) {
            val chip = createFilterChip(category.name, category.id == selectedId) {
                selectCategory(category.id)
            }
            binding.chipGroupCategories.addView(chip)
        }
    }

    // Creates one filter button.
    private fun createFilterChip(label: String, checked: Boolean, onSelect: () -> Unit): Chip {
        return Chip(this).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isChecked = checked
            setOnClickListener { onSelect() }
        }
    }

    // Deletes an item, then reloads the list or shows why it failed.
    private fun deleteEquipment(equipmentId: String) {
        if (!isOnline()) {
            showMessage(getString(R.string.owner_error_offline))
            return
        }
        repository.deleteEquipment(equipmentId)
            .addOnSuccessListener {
                showMessage(getString(R.string.owner_equipment_deleted))
                loadData()
            }
            .addOnFailureListener {
                showMessage(ownerErrorMessage(it))
            }
    }

    // Shows a short message at the bottom of the screen.
    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    // Asks "are you sure?" before deleting an item.
    private fun confirmDelete(equipment: Equipment) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_delete_equipment_title)
            .setMessage(getString(R.string.owner_delete_equipment_message, equipment.name))
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_delete) { _, _ ->
                deleteEquipment(equipment.id)
            }
            .show()
    }
}
