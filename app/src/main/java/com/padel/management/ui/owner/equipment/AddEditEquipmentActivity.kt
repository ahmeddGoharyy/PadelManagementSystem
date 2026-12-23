package com.padel.management.ui.owner.equipment

import com.padel.management.ui.owner.isOnline
import com.padel.management.ui.owner.ownerErrorMessage
import com.padel.management.data.repository.OwnerRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.databinding.ActivityAddEditEquipmentBinding
import com.padel.management.ui.Photos
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.ui.owner.setUp
import com.padel.management.ui.owner.showPhoto
import com.padel.management.ui.player.applySystemBarInsets

// The form to add a new equipment or edit an existing one.
class AddEditEquipmentActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_EQUIPMENT_ID = "extra_equipment_id"

        // Opens this screen to add a new item.
        fun addIntent(context: Context): Intent = Intent(context, AddEditEquipmentActivity::class.java)

        // Opens this screen to edit the item with this id.
        fun editIntent(context: Context, equipmentId: String): Intent =
            Intent(context, AddEditEquipmentActivity::class.java)
                .putExtra(EXTRA_EQUIPMENT_ID, equipmentId)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityAddEditEquipmentBinding
    // The helper class that reads and writes the owner's data in Firebase.
    private val repository = OwnerRepository()

    private var equipmentId: String? = null
    private var categories: List<Category> = emptyList()
    private var selectedCategoryId = ""
    private var imageUrl = ""
    /** The stock shown when the form opened, used to notice rentals made while editing. */
    private var loadedQuantity = 0

    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) usePhoto(uri)
    }

    // Sets up the form and its buttons, then loads the data.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityAddEditEquipmentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.bottomBar)
        // Keep the fields and Save above the keyboard. The bottom bar already allows for the navigation bar.
        ViewCompat.setOnApplyWindowInsetsListener(binding.groupForm) { form, insets ->
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val navigationBar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            form.updatePadding(bottom = (keyboard - navigationBar).coerceAtLeast(0))
            insets
        }

        equipmentId = intent.getStringExtra(EXTRA_EQUIPMENT_ID)
        binding.toolbar.title = getString(
            if (equipmentId.isNullOrBlank()) R.string.owner_add_equipment else R.string.owner_edit_equipment
        )
        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { load() }
        binding.btnSave.setOnClickListener { submitForm() }

        binding.photo.showPhoto(imageUrl)
        binding.photo.setUp(
            onChoose = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemove = {
                imageUrl = ""
                binding.photo.showPhoto(imageUrl)
            }
        )

        load()
    }

    // Turns the chosen photo into text and shows it.
    private fun usePhoto(uri: Uri) {
        binding.photo.progressPhoto.isVisible = true
        binding.btnSave.isEnabled = false
        Photos.encode(this, uri) { encoded ->
            binding.photo.progressPhoto.isVisible = false
            binding.btnSave.isEnabled = true
            if (encoded == null) {
                Snackbar.make(binding.root, R.string.owner_photo_error, Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.bottomBar)
                    .show()
            } else {
                imageUrl = encoded
                binding.photo.showPhoto(imageUrl)
            }
        }
    }

    // Reads the categories, and the equipment too when editing.
    private fun load() {
        showLoading()
        repository.getCategories()
            .addOnSuccessListener { list ->
                val id = equipmentId
                if (id.isNullOrBlank()) {
                    showForm(list, null)
                } else {
                    repository.getEquipment(id)
                        .addOnSuccessListener { equipment ->
                            if (equipment == null) showLoadError("Equipment not found")
                            else showForm(list, equipment)
                        }
                        .addOnFailureListener { showLoadError(it.localizedMessage) }
                }
            }
            .addOnFailureListener { showLoadError(it.localizedMessage) }
    }

    // Shows the spinner while data is loading.
    private fun showLoading() {
        binding.progressLoad.isVisible = true
        binding.groupError.isVisible = false
        binding.groupForm.isVisible = false
    }

    // Shows an error instead of the form.
    private fun showLoadError(message: String?) {
        binding.progressLoad.isVisible = false
        binding.groupForm.isVisible = false
        binding.groupError.isVisible = true
        binding.tvError.text = message ?: getString(R.string.owner_error_equipment)
    }

    // Fills the form. Equipment needs a category, so without one show a message instead.
    private fun showForm(list: List<Category>, equipment: Equipment?) {
        if (list.isEmpty()) {
            showLoadError(getString(R.string.owner_equipment_need_category))
            return
        }
        categories = list
        binding.progressLoad.isVisible = false
        binding.groupForm.isVisible = true
        bindCategoryDropdown(list)
        populateFields(equipment)
    }

    // Puts the category names in the dropdown and remembers the chosen one.
    private fun bindCategoryDropdown(list: List<Category>) {
        val names = list.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, names)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setOnItemClickListener { _, _, position, _ ->
            selectedCategoryId = list[position].id
            binding.tilCategory.error = null
        }
    }

    // Fills the form: default category when adding, old values when editing.
    private fun populateFields(equipment: Equipment?) {
        if (equipment == null) {
            if (categories.isNotEmpty() && selectedCategoryId.isBlank()) {
                selectedCategoryId = categories.first().id
                binding.actvCategory.setText(categories.first().name, false)
            }
            return
        }
        binding.etName.setText(equipment.name)
        binding.etPrice.setText(equipment.pricePerDay.toString())
        binding.etQuantity.setText(equipment.availableQuantity.toString())
        binding.etBarcode.setText(equipment.barcode)
        imageUrl = equipment.imageUrl
        binding.photo.showPhoto(imageUrl)
        loadedQuantity = equipment.availableQuantity

        val matchedCategory = categories.firstOrNull { it.id == equipment.categoryId }
        if (matchedCategory != null) {
            selectedCategoryId = matchedCategory.id
            binding.actvCategory.setText(matchedCategory.name, false)
        }
    }

    // Checks every field and saves only if all are valid.
    private fun submitForm() {
        val name = binding.etName.text?.toString().orEmpty()
        val priceText = binding.etPrice.text?.toString().orEmpty()
        val quantityText = binding.etQuantity.text?.toString().orEmpty()
        val barcode = binding.etBarcode.text?.toString().orEmpty()

        var valid = true
        if (!OwnerValidator.isValidName(name)) {
            binding.tilName.error = getString(R.string.owner_error_equipment_name)
            valid = false
        } else {
            binding.tilName.error = null
        }

        if (!OwnerValidator.isValidCategoryId(selectedCategoryId)) {
            binding.tilCategory.error = getString(R.string.owner_error_equipment_category)
            valid = false
        } else {
            binding.tilCategory.error = null
        }

        val price = OwnerValidator.parsePrice(priceText)
        if (price == null) {
            binding.tilPrice.error = getString(R.string.owner_error_equipment_price)
            valid = false
        } else {
            binding.tilPrice.error = null
        }

        val quantity = OwnerValidator.parseQuantity(quantityText)
        if (quantity == null) {
            binding.tilQuantity.error = getString(R.string.owner_error_equipment_quantity)
            valid = false
        } else {
            binding.tilQuantity.error = null
        }

        if (!valid) return

        save(name, price!!, quantity!!, barcode)
    }

    // Adds or updates the equipment, then closes the screen.
    private fun save(name: String, price: Double, quantity: Int, barcode: String) {
        if (!isOnline()) {
            Snackbar.make(binding.root, R.string.owner_error_offline, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.bottomBar)
                .show()
            return
        }
        showSaving(true)
        val id = equipmentId
        val task = if (id.isNullOrBlank()) {
            repository.addEquipment(
                name = name,
                categoryId = selectedCategoryId,
                pricePerDay = price,
                availableQuantity = quantity,
                barcode = barcode,
                imageUrl = imageUrl
            )
        } else {
            repository.updateEquipment(
                equipmentId = id,
                name = name,
                categoryId = selectedCategoryId,
                pricePerDay = price,
                availableQuantity = quantity,
                loadedQuantity = loadedQuantity,
                barcode = barcode,
                imageUrl = imageUrl
            )
        }

        task.addOnSuccessListener { finish() }
            .addOnFailureListener {
                showSaving(false)
                Snackbar.make(
                    binding.root,
                    ownerErrorMessage(it),
                    Snackbar.LENGTH_LONG
                ).setAnchorView(binding.bottomBar).show()
            }
    }

    // Locks the Save button and shows progress while saving.
    private fun showSaving(saving: Boolean) {
        binding.btnSave.isEnabled = !saving
        binding.progressSave.isVisible = saving
    }
}
