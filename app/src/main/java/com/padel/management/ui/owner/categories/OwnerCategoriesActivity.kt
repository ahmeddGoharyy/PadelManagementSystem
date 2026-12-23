package com.padel.management.ui.owner.categories

import com.padel.management.ui.owner.isOnline
import com.padel.management.ui.owner.ownerErrorMessage
import com.padel.management.data.repository.OwnerRepository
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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.tasks.Task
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

// The owner adds, edits and deletes categories here.
class OwnerCategoriesActivity : AppCompatActivity() {

    companion object {
        // Builds the message that opens this screen.
        fun intent(context: Context): Intent = Intent(context, OwnerCategoriesActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityOwnerCategoriesBinding
    // The helper class that reads and writes the owner's data in Firebase.
    private val repository = OwnerRepository()
    private val adapter = OwnerCategoryAdapter(
        onEdit = { showCategoryDialog(it) },
        onDelete = { confirmDelete(it) }
    )

    /** Receives the photo picked for the open category dialog. */
    private var onPhotoPicked: ((Uri) -> Unit)? = null
    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoPicked?.invoke(uri)
    }

    // Sets up the screen, the list and the buttons, then loads the categories.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityOwnerCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(
            binding.root,
            top = binding.appBar,
            bottom = binding.rvCategories,
            floating = binding.fabAddCategory
        )

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = adapter
        binding.btnRetry.setOnClickListener { loadCategories() }
        binding.fabAddCategory.setOnClickListener { showCategoryDialog(null) }

        loadCategories()
    }

    // Asks Firebase for the categories, then shows the result.
    private fun loadCategories() {
        renderCategories(UiState.Loading)
        repository.getCategories()
            .addOnSuccessListener { renderCategories(UiState.Success(it)) }
            .addOnFailureListener { renderCategories(UiState.Error(it.localizedMessage)) }
    }

    // Shows the spinner, the error, the "empty" text or the list.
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

    // After add, edit or delete: show a message and reload the list, or show the error.
    private fun <T> afterChange(task: Task<T>, successMessage: Int) {
        task.addOnSuccessListener {
            showMessage(getString(successMessage))
            loadCategories()
        }.addOnFailureListener {
            showMessage(ownerErrorMessage(it))
        }
    }

    // Shows a short message at the bottom of the screen.
    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    // Opens the Add box, or the Edit box when a category is given.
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

                if (!isOnline()) {
                    showMessage(getString(R.string.owner_error_offline))
                    return@setOnClickListener
                }

                if (existing == null) {
                    afterChange(repository.addCategory(name, imageUrl), R.string.owner_category_added)
                } else {
                    afterChange(
                        repository.updateCategory(existing.id, name, imageUrl),
                        R.string.owner_category_updated
                    )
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

    // Asks "are you sure?" before deleting a category.
    private fun confirmDelete(category: Category) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_delete_category_title)
            .setMessage(getString(R.string.owner_delete_category_message, category.name))
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_delete) { _, _ ->
                if (isOnline()) {
                    afterChange(repository.deleteCategory(category.id), R.string.owner_category_deleted)
                } else {
                    showMessage(getString(R.string.owner_error_offline))
                }
            }
            .show()
    }
}
