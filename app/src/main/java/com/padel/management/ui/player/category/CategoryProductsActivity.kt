package com.padel.management.ui.player.category

import com.padel.management.data.repository.CatalogRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CartRepository
import com.padel.management.databinding.ActivityCategoryProductsBinding
import com.padel.management.ui.player.EquipmentAdapter
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.cart.CartActivity
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.messageRes
import com.padel.management.ui.player.product.ProductDetailsActivity

/** The products in one category, with a quick "Add to cart" on each. */
class CategoryProductsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CATEGORY_ID = "categoryId"
        const val EXTRA_CATEGORY_NAME = "categoryName"

        fun intent(context: Context, category: Category): Intent =
            Intent(context, CategoryProductsActivity::class.java)
                .putExtra(EXTRA_CATEGORY_ID, category.id)
                .putExtra(EXTRA_CATEGORY_NAME, category.name)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityCategoryProductsBinding
    // The helper class that reads categories and products from Firebase.
    private val catalog = CatalogRepository()
    private val adapter = EquipmentAdapter(onClick = ::openProduct, onAdd = ::addToCart)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityCategoryProductsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvProducts, floating = binding.fabCart)

        binding.toolbar.title = intent.getStringExtra(EXTRA_CATEGORY_NAME)
        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.rvProducts.layoutManager = LinearLayoutManager(this)
        binding.rvProducts.adapter = adapter
        binding.btnRetry.setOnClickListener { loadProducts() }

        CartRepository.cart.observe(this) { adapter.setCartQuantities(it.toQuantities()) }
        bindCartButton()
        loadProducts()
    }

    /** Coming back (e.g. after submitting a rental): reload so the stock is current. */
    override fun onRestart() {
        super.onRestart()
        loadProducts()
    }

    // Asks Firebase for this category's products. The category id was sent with the intent.
    private fun loadProducts() {
        render(UiState.Loading)
        catalog.getEquipmentByCategory(intent.getStringExtra(EXTRA_CATEGORY_ID).orEmpty())
            .addOnSuccessListener { render(UiState.Success(it)) }
            .addOnFailureListener { render(UiState.Error(it.localizedMessage)) }
    }

    private fun render(state: UiState<List<Equipment>>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.tvEmpty.isVisible = state is UiState.Success && state.data.isEmpty()
        binding.rvProducts.isVisible = state is UiState.Success
        when (state) {
            is UiState.Success -> adapter.submitList(state.data)
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.player_error_products)
            UiState.Loading -> Unit
        }
    }

    private fun addToCart(equipment: Equipment) {
        val error = CartRepository.add(equipment, 1)
        val message = if (error == null) getString(R.string.player_added_to_cart, equipment.name)
        else getString(error.messageRes())
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setAnchorView(binding.fabCart)
            .show()
    }

    /** Shows "Cart (n)" while the cart has items; tapping it opens the cart. */
    private fun bindCartButton() {
        binding.fabCart.setOnClickListener { startActivity(CartActivity.intent(this)) }
        CartRepository.cart.observe(this) { cart ->
            binding.fabCart.isVisible = !cart.isEmpty
            binding.fabCart.text = getString(R.string.player_cart_button, cart.totalUnits)
        }
    }

    private fun openProduct(equipment: Equipment) {
        startActivity(ProductDetailsActivity.intent(this, equipment.id))
    }
}
