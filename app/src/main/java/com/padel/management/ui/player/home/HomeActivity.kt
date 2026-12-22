package com.padel.management.ui.player.home

import com.padel.management.data.repository.CatalogRepository
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.data.repository.CartRepository
import com.padel.management.databinding.ActivityHomeBinding
import com.padel.management.ui.auth.confirmLogout
import com.padel.management.ui.player.category.CategoryProductsActivity
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.cart.CartActivity
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.rentals.MyRentalsActivity
import com.padel.management.ui.player.search.SearchActivity

/** Player home: the equipment categories (Rackets, Balls, Shoes, ...). */
// It reads the categories from Firebase and shows them in a grid.
class HomeActivity : AppCompatActivity() {

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityHomeBinding
    // The helper class that reads categories and products from Firebase.
    private val catalog = CatalogRepository()
    private val adapter = CategoryAdapter(::openCategory)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvCategories, floating = binding.fabCart)

        binding.rvCategories.layoutManager = GridLayoutManager(this, 2)
        binding.rvCategories.adapter = adapter
        binding.cardSearch.setOnClickListener { startActivity(SearchActivity.intent(this)) }
        binding.btnRetry.setOnClickListener { loadCategories() }

        bindCartButton()
        loadCategories()
    }

    // Shows the spinner, asks Firebase for the categories, then shows the result.
    private fun loadCategories() {
        render(UiState.Loading)
        catalog.getCategories()
            .addOnSuccessListener { render(UiState.Success(it)) }
            .addOnFailureListener { render(UiState.Error(it.localizedMessage)) }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_player_home, menu)
        menuInflater.inflate(R.menu.menu_auth_logout, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_my_rentals -> {
            startActivity(MyRentalsActivity.intent(this))
            true
        }
        R.id.action_logout -> {
            confirmLogout()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun render(state: UiState<List<Category>>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.tvEmpty.isVisible = state is UiState.Success && state.data.isEmpty()
        binding.rvCategories.isVisible = state is UiState.Success
        when (state) {
            is UiState.Success -> adapter.submitList(state.data)
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.player_error_categories)
            UiState.Loading -> Unit
        }
    }

    /** Shows "Cart (n)" while the cart has items; tapping it opens the cart. */
    private fun bindCartButton() {
        binding.fabCart.setOnClickListener { startActivity(CartActivity.intent(this)) }
        CartRepository.cart.observe(this) { cart ->
            binding.fabCart.isVisible = !cart.isEmpty
            binding.fabCart.text = getString(R.string.player_cart_button, cart.totalUnits)
        }
    }

    private fun openCategory(category: Category) {
        startActivity(CategoryProductsActivity.intent(this, category))
    }
}
