package com.padel.management.ui.player.home

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.databinding.ActivityHomeBinding
import com.padel.management.ui.player.category.CategoryProductsActivity
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets

/** Player home: the equipment categories (Rackets, Balls, Shoes, ...). */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()
    private val adapter = CategoryAdapter(::openCategory)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvCategories)

        binding.rvCategories.layoutManager = GridLayoutManager(this, 2)
        binding.rvCategories.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.loadCategories() }

        viewModel.categories.observe(this, ::render)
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

    private fun openCategory(category: Category) {
        startActivity(CategoryProductsActivity.intent(this, category))
    }
}
