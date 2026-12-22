package com.padel.management.ui.owner.categories

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.padel.management.ui.Photos
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.ui.owner.setUp
import com.padel.management.ui.owner.showPhoto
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

    /** Receives the photo picked for the open category dialog. */
    private var onPhotoPicked: ((Uri) -> Unit)? = null
    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoPicked?.invoke(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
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
        val photo = dialogBinding.photo
        var imageUrl = existing?.imageUrl.orEmpty()
        dialogBinding.etName.setText(existing?.name)
        photo.showPhoto(imageUrl)
        photo.setUp(
            onChoose = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemove = {
                imageUrl = ""
                photo.showPhoto(imageUrl)
            }
        )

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
                if (!OwnerValidator.isValidName(name)) {
                    dialogBinding.tilName.error = getString(R.string.owner_error_category_name)
                    return@setOnClickListener
                }

                if (existing == null) {
                    viewModel.addCategory(name, imageUrl)
                } else {
                    viewModel.updateCategory(existing.id, name, imageUrl)
                }
                dialog.dismiss()
            }
        }
        onPhotoPicked = { uri ->
            val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            photo.progressPhoto.isVisible = true
            saveButton.isEnabled = false
            Photos.encode(this, uri) { encoded ->
                photo.progressPhoto.isVisible = false
                saveButton.isEnabled = true
                if (encoded == null) {
                    Toast.makeText(this, R.string.owner_photo_error, Toast.LENGTH_LONG).show()
                } else {
                    imageUrl = encoded
                    photo.showPhoto(imageUrl)
                }
            }
        }
        dialog.setOnDismissListener { onPhotoPicked = null }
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
