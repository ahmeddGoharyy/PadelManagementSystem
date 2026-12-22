package com.padel.management.ui.owner.equipment

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.databinding.ActivityOwnerEquipmentListBinding
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

class OwnerEquipmentListActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, OwnerEquipmentListActivity::class.java)
    }

    private lateinit var binding: ActivityOwnerEquipmentListBinding
    private val viewModel: OwnerEquipmentListViewModel by viewModels()
    private val adapter = OwnerEquipmentAdapter(
        onEdit = { startActivity(AddEditEquipmentActivity.editIntent(this, it.id)) },
        onDelete = { confirmDelete(it) }
    )
    private var renderedCategoryIds: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityOwnerEquipmentListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(
            binding.root,
            top = binding.appBar,
            bottom = binding.rvEquipment,
            floating = binding.fabAddEquipment
        )

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvEquipment.layoutManager = LinearLayoutManager(this)
        binding.rvEquipment.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.loadData() }
        binding.fabAddEquipment.setOnClickListener {
            startActivity(AddEditEquipmentActivity.addIntent(this))
        }

        viewModel.state.observe(this, ::renderState)
        viewModel.deleteEvent.observe(this, ::handleDeleteEvent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadData()
    }

    private fun renderState(state: UiState<EquipmentListData>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        when (state) {
            is UiState.Success -> {
                val data = state.data
                renderCategoryChips(data.categories, data.selectedCategoryId)
                binding.scrollChips.isVisible = data.categories.isNotEmpty()
                binding.tvEmpty.isVisible = data.equipment.isEmpty()
                binding.rvEquipment.isVisible = data.equipment.isNotEmpty()
                adapter.submitEquipment(data.equipment, data.categoryNames)
            }
            is UiState.Error -> {
                binding.tvEmpty.isVisible = false
                binding.rvEquipment.isVisible = false
                binding.tvError.text = state.message ?: getString(R.string.owner_error_equipment)
            }
            UiState.Loading -> {
                binding.tvEmpty.isVisible = false
                binding.rvEquipment.isVisible = false
            }
        }
    }

    private fun renderCategoryChips(categories: List<Category>, selectedId: String?) {
        val ids = categories.map { it.id }
        if (ids == renderedCategoryIds) return
        renderedCategoryIds = ids

        binding.chipGroupCategories.removeAllViews()

        val allChip = createFilterChip(getString(R.string.owner_filter_all), selectedId == null) {
            viewModel.selectCategory(null)
        }
        binding.chipGroupCategories.addView(allChip)

        for (category in categories) {
            val chip = createFilterChip(category.name, category.id == selectedId) {
                viewModel.selectCategory(category.id)
            }
            binding.chipGroupCategories.addView(chip)
        }
    }

    private fun createFilterChip(label: String, checked: Boolean, onSelect: () -> Unit): Chip {
        return Chip(this).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isChecked = checked
            setOnClickListener { onSelect() }
        }
    }

    private fun handleDeleteEvent(event: EquipmentDeleteEvent?) {
        if (event == null) return
        val message = when (event) {
            EquipmentDeleteEvent.Deleted -> getString(R.string.owner_equipment_deleted)
            is EquipmentDeleteEvent.Failed -> event.message ?: getString(R.string.owner_error_action)
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        viewModel.clearDeleteEvent()
    }

    private fun confirmDelete(equipment: Equipment) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_delete_equipment_title)
            .setMessage(getString(R.string.owner_delete_equipment_message, equipment.name))
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_delete) { _, _ ->
                viewModel.deleteEquipment(equipment.id)
            }
            .show()
    }
}
