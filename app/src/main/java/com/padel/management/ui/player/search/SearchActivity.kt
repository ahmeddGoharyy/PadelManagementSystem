package com.padel.management.ui.player.search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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

    private lateinit var binding: ActivitySearchBinding
    private val viewModel: SearchViewModel by viewModels()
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
        if (barcode != null) viewModel.findByBarcode(barcode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvResults)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.loadProducts() }

        // Every time the text changes, filter the list again.
        binding.etSearch.doAfterTextChanged { text -> viewModel.search(text.toString()) }
        binding.btnVoice.setOnClickListener { startVoiceSearch() }
        binding.btnScan.setOnClickListener { startBarcodeScan() }

        viewModel.results.observe(this, ::render)
        viewModel.scanResult.observe(this, ::handleScanResult)
        CartRepository.cart.observe(this) { adapter.setCartQuantities(it.toQuantities()) }
    }

    /**
     * Runs when the user comes back to this screen (for example after renting from the
     * product page). The products may have changed, so get them again.
     * It does not run when the screen first opens or when the phone rotates.
     */
    override fun onRestart() {
        super.onRestart()
        viewModel.refresh()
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

    /** Found: open the product. Not found or error: show a message. */
    private fun handleScanResult(result: ScanResult?) {
        when (result) {
            null -> return
            is ScanResult.Found -> openProduct(result.equipment)
            is ScanResult.NotFound -> Snackbar.make(
                binding.root, getString(R.string.search_scan_not_found, result.barcode), Snackbar.LENGTH_LONG
            ).show()
            is ScanResult.Failed -> Snackbar.make(
                binding.root, result.message ?: getString(R.string.search_error), Snackbar.LENGTH_LONG
            ).show()
        }
        viewModel.clearScanResult()   // so it doesn't run again after rotating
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
