package com.padel.management.ui.owner.equipment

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
import androidx.activity.viewModels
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
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

class AddEditEquipmentActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_EQUIPMENT_ID = "extra_equipment_id"

        fun addIntent(context: Context): Intent = Intent(context, AddEditEquipmentActivity::class.java)

        fun editIntent(context: Context, equipmentId: String): Intent =
            Intent(context, AddEditEquipmentActivity::class.java)
                .putExtra(EXTRA_EQUIPMENT_ID, equipmentId)
    }

    private lateinit var binding: ActivityAddEditEquipmentBinding
    private val viewModel: AddEditEquipmentViewModel by viewModels()

    private var equipmentId: String? = null
    private var categories: List<Category> = emptyList()

    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) usePhoto(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityAddEditEquipmentBinding.inflate(layoutInflater)
        setContentView(binding.root)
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
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { viewModel.load(equipmentId) }
        binding.btnSave.setOnClickListener { submitForm() }

        viewModel.formData.observe(this, ::renderFormData)
        viewModel.saveState.observe(this, ::renderSaveState)

        viewModel.imageUrl.observe(this) { binding.photo.showPhoto(it) }
        binding.photo.setUp(
            onChoose = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemove = { viewModel.imageUrl.value = "" }
        )

        if (viewModel.formData.value == null) {
            viewModel.load(equipmentId)
        }
    }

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
                viewModel.imageUrl.value = encoded
            }
        }
    }

    private fun renderFormData(state: UiState<EquipmentFormData>) {
        binding.progressLoad.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.groupForm.isVisible = state is UiState.Success

        when (state) {
            is UiState.Success -> {
                categories = state.data.categories
                if (categories.isEmpty()) {
                    binding.groupForm.isVisible = false
                    binding.groupError.isVisible = true
                    binding.tvError.text = getString(R.string.owner_equipment_need_category)
                    return
                }
                bindCategoryDropdown(categories)
                if (!viewModel.formPopulated) {
                    populateFields(state.data.equipment)
                    viewModel.formPopulated = true
                }
            }
            is UiState.Error -> {
                binding.tvError.text = state.message ?: getString(R.string.owner_error_equipment)
            }
            UiState.Loading -> Unit
        }
    }

    private fun bindCategoryDropdown(list: List<Category>) {
        val names = list.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, names)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setOnItemClickListener { _, _, position, _ ->
            viewModel.selectedCategoryId = list[position].id
            binding.tilCategory.error = null
        }
    }

    private fun populateFields(equipment: Equipment?) {
        if (equipment == null) {
            if (categories.isNotEmpty() && viewModel.selectedCategoryId.isBlank()) {
                viewModel.selectedCategoryId = categories.first().id
                binding.actvCategory.setText(categories.first().name, false)
            }
            return
        }
        binding.etName.setText(equipment.name)
        binding.etPrice.setText(equipment.pricePerDay.toString())
        binding.etQuantity.setText(equipment.availableQuantity.toString())
        binding.etBarcode.setText(equipment.barcode)
        viewModel.imageUrl.value = equipment.imageUrl

        val matchedCategory = categories.firstOrNull { it.id == equipment.categoryId }
        if (matchedCategory != null) {
            viewModel.selectedCategoryId = matchedCategory.id
            binding.actvCategory.setText(matchedCategory.name, false)
        }
    }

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

        if (!OwnerValidator.isValidCategoryId(viewModel.selectedCategoryId)) {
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

        viewModel.save(
            equipmentId = equipmentId,
            name = name,
            categoryId = viewModel.selectedCategoryId,
            pricePerDay = price!!,
            availableQuantity = quantity!!,
            barcode = barcode,
            imageUrl = viewModel.imageUrl.value.orEmpty()
        )
    }

    private fun renderSaveState(state: SaveEquipmentState) {
        val saving = state is SaveEquipmentState.Saving
        binding.btnSave.isEnabled = !saving
        binding.progressSave.isVisible = saving
        when (state) {
            SaveEquipmentState.Saved -> finish()
            is SaveEquipmentState.Error -> {
                Snackbar.make(
                    binding.root,
                    state.message ?: getString(R.string.owner_error_action),
                    Snackbar.LENGTH_LONG
                ).setAnchorView(binding.bottomBar).show()
            }
            SaveEquipmentState.Idle, SaveEquipmentState.Saving -> Unit
        }
    }
}
