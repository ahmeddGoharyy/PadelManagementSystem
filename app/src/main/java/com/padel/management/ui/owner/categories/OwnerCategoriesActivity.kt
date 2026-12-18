package com.padel.management.ui.owner.categories

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.databinding.ActivityOwnerCategoriesBinding
import com.padel.management.databinding.DialogOwnerCategoryBinding
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

class OwnerCategoriesActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, OwnerCategoriesActivity::class.java)
    }

    private lateinit var binding: ActivityOwnerCategoriesBinding
    private val viewModel: OwnerCategoriesViewModel by viewModels()
    private val adapter = OwnerCategoryAdapter(
        onEdit = { showCategoryDialog(it) },
        onDelete = { confirmDelete(it) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOwnerCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(
            binding.root,
            top = binding.appBar,
            bottom = binding.rvCategories,
            floating = binding.fabAddCategory
        )

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.loadCategories() }
        binding.fabAddCategory.setOnClickListener { showCategoryDialog(null) }

        viewModel.categories.observe(this, ::renderCategories)
        viewModel.actionEvent.observe(this, ::handleActionEvent)
    }

    private fun renderCategories(state: UiState<List<Category>>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.tvEmpty.isVisible = state is UiState.Success && state.data.isEmpty()
        binding.rvCategories.isVisible = state is UiState.Success && state.data.isNotEmpty()
        when (state) {
            is UiState.Success -> adapter.submitList(state.data)
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.owner_error_categories)
            UiState.Loading -> Unit
        }
    }

    private fun handleActionEvent(event: CategoryActionEvent?) {
        if (event == null) return
        val message = when (event) {
            CategoryActionEvent.Added -> getString(R.string.owner_category_added)
            CategoryActionEvent.Updated -> getString(R.string.owner_category_updated)
            CategoryActionEvent.Deleted -> getString(R.string.owner_category_deleted)
            is CategoryActionEvent.Failed -> event.message ?: getString(R.string.owner_error_action)
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        viewModel.clearActionEvent()
    }

    private fun showCategoryDialog(existing: Category?) {
        val dialogBinding = DialogOwnerCategoryBinding.inflate(layoutInflater)
        if (existing != null) {
            dialogBinding.etName.setText(existing.name)
            dialogBinding.etImageUrl.setText(existing.imageUrl)
        }

        val titleRes = if (existing == null) R.string.owner_add_category else R.string.owner_edit_category
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(titleRes)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.etName.text?.toString().orEmpty()
                val imageUrl = dialogBinding.etImageUrl.text?.toString().orEmpty()

                var valid = true
                if (!OwnerValidator.isValidName(name)) {
                    dialogBinding.tilName.error = getString(R.string.owner_error_category_name)
                    valid = false
                } else {
                    dialogBinding.tilName.error = null
                }

                if (!OwnerValidator.isValidImageUrl(imageUrl)) {
                    dialogBinding.tilImageUrl.error = getString(R.string.owner_error_image_url)
                    valid = false
                } else {
                    dialogBinding.tilImageUrl.error = null
                }

                if (!valid) return@setOnClickListener

                if (existing == null) {
                    viewModel.addCategory(name, imageUrl)
                } else {
                    viewModel.updateCategory(existing.id, name, imageUrl)
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmDelete(category: Category) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_delete_category_title)
            .setMessage(getString(R.string.owner_delete_category_message, category.name))
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_delete) { _, _ ->
                viewModel.deleteCategory(category.id)
            }
            .show()
    }
}
