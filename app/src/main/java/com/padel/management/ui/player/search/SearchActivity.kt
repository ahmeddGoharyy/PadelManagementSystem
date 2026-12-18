package com.padel.management.ui.player.search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CartRepository
import com.padel.management.databinding.ActivitySearchBinding
import com.padel.management.ui.player.EquipmentAdapter
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.messageRes
import com.padel.management.ui.player.product.ProductDetailsActivity

/** Search screen (M4): type a product name and the list filters while you type. */
class SearchActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, SearchActivity::class.java)
    }

    private lateinit var binding: ActivitySearchBinding
    private val viewModel: SearchViewModel by viewModels()
    private val adapter = EquipmentAdapter(onClick = ::openProduct, onAdd = ::addToCart)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvResults)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.loadProducts() }

        // Every time the text changes, filter the list again.
        binding.etSearch.doAfterTextChanged { text -> viewModel.search(text.toString()) }

        viewModel.results.observe(this, ::render)
        CartRepository.cart.observe(this) { adapter.setCartQuantities(it.toQuantities()) }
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
