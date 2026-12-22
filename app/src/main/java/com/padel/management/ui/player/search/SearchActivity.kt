package com.padel.management.ui.player.search

import com.padel.management.data.repository.SearchRepository
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.padel.management.R
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CartRepository
import com.padel.management.databinding.ActivitySearchBinding
import com.padel.management.ui.player.EquipmentAdapter
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.messageRes
import com.padel.management.ui.player.product.ProductDetailsActivity

/**
 * Search screen (M4): type a product name and the list filters while you type.
 * The microphone button lets you say the name instead of typing it,
 * and the scan button reads a product's barcode with the camera.
 */
class SearchActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, SearchActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivitySearchBinding
    // The helper class that reads products from Firebase.
    private val repository = SearchRepository()
    // Every product from Firebase; null until they finish loading.
    private var allProducts: List<Equipment>? = null
    private val adapter = EquipmentAdapter(onClick = ::openProduct, onAdd = ::addToCart)

    // Opens the phone's speech screen and gets back what the user said.
    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val words = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = words?.firstOrNull()
            if (result.resultCode == RESULT_OK && spoken != null) {
                // Putting the words in the box runs the same filter as typing.
                binding.etSearch.setText(spoken)
                binding.etSearch.setSelection(spoken.length)
            }
        }

    // Opens the barcode scanner screen and gets back the barcode it read.
    // contents is null when the user goes back without scanning.
    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val barcode = result.contents
        if (barcode != null) findByBarcode(barcode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvResults)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = adapter
        binding.btnRetry.setOnClickListener { loadProducts() }

        // Every time the text changes, filter the list again.
        binding.etSearch.doAfterTextChanged { showResults() }
        binding.btnVoice.setOnClickListener { startVoiceSearch() }
        binding.btnScan.setOnClickListener { startBarcodeScan() }

        CartRepository.cart.observe(this) { adapter.setCartQuantities(it.toQuantities()) }
        loadProducts()
    }

    /**
     * Runs when the user comes back to this screen (for example after renting from the
     * product page). The products may have changed, so get them again.
     * It does not run when the screen first opens or when the phone rotates.
     */
    override fun onRestart() {
        super.onRestart()
        refreshProducts()
    }

    // Shows the spinner, then downloads all products.
    private fun loadProducts() {
        render(UiState.Loading)
        repository.getAllEquipment()
            .addOnSuccessListener {
                allProducts = it
                showResults()
            }
            .addOnFailureListener { render(UiState.Error(it.localizedMessage)) }
    }

    // Updates the stock numbers without a spinner. If it fails, the old list stays.
    private fun refreshProducts() {
        repository.getAllEquipment()
            .addOnSuccessListener {
                allProducts = it
                showResults()
            }
    }

    // Filters the products by the text in the search box.
    private fun showResults() {
        val products = allProducts ?: return // not loaded yet: wait
        render(UiState.Success(filterEquipment(products, binding.etSearch.text.toString())))
    }

    /** Shows the loading spinner, the error, the "no results" text, or the list. */
    private fun render(state: UiState<List<Equipment>>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.tvEmpty.isVisible = state is UiState.Success && state.data.isEmpty()
        binding.rvResults.isVisible = state is UiState.Success
        when (state) {
            is UiState.Success -> adapter.submitList(state.data)
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.search_error)
            UiState.Loading -> Unit
        }
    }

    /** Implicit intent: Android finds an app that can turn speech into text. */
    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_voice_prompt))
        try {
            voiceLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            // No speech app on this device.
            Snackbar.make(binding.root, R.string.search_voice_not_supported, Snackbar.LENGTH_LONG).show()
        }
    }

    /** The scanner library asks for the camera permission by itself. */
    private fun startBarcodeScan() {
        val options = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.PRODUCT_CODE_TYPES)   // shop barcodes (EAN-13 etc.)
            .setPrompt(getString(R.string.search_scan_prompt))
            .setOrientationLocked(false)   // allow portrait, see AndroidManifest
            .setBeepEnabled(true)
        scanLauncher.launch(options)
    }

    /** Looks up the scanned barcode. Found: open the product. Otherwise show a message. */
    private fun findByBarcode(barcode: String) {
        repository.findByBarcode(barcode)
            .addOnSuccessListener { equipment ->
                if (isDestroyed) return@addOnSuccessListener
                if (equipment != null) openProduct(equipment)
                else showMessage(getString(R.string.search_scan_not_found, barcode))
            }
            .addOnFailureListener { showMessage(it.localizedMessage ?: getString(R.string.search_error)) }
    }

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun addToCart(equipment: Equipment) {
        val error = CartRepository.add(equipment, 1)
        val message = if (error == null) getString(R.string.player_added_to_cart, equipment.name)
        else getString(error.messageRes())
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun openProduct(equipment: Equipment) {
        startActivity(ProductDetailsActivity.intent(this, equipment.id))
    }
}
