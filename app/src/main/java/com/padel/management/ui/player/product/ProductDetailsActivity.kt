package com.padel.management.ui.player.product

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Equipment
import com.padel.management.data.repository.CartRepository
import com.padel.management.databinding.ActivityProductDetailsBinding
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.cart.CartActivity
import com.padel.management.ui.Photos
import com.padel.management.ui.player.categoryIcon
import com.padel.management.ui.player.formatPrice
import com.padel.management.ui.player.messageRes
import java.text.NumberFormat

/** Product details: price, stock, a quantity picker and "Add to cart". */
class ProductDetailsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EQUIPMENT_ID = "equipmentId"

        /** Open the details of a product. Search and the barcode scanner (M4) can call this too. */
        fun intent(context: Context, equipmentId: String): Intent =
            Intent(context, ProductDetailsActivity::class.java).putExtra(EXTRA_EQUIPMENT_ID, equipmentId)
    }

    private lateinit var binding: ActivityProductDetailsBinding
    private val viewModel: ProductDetailsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityProductDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.bottomBar)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { viewModel.loadProduct() }
        binding.btnMinus.setOnClickListener { viewModel.decrease() }
        binding.btnPlus.setOnClickListener { viewModel.increase() }
        binding.btnAddToCart.setOnClickListener { addToCart() }

        viewModel.product.observe(this, ::render)
        viewModel.quantity.observe(this) { updatePicker() }
        CartRepository.cart.observe(this) { updatePicker() }
    }

    /** Coming back (e.g. after submitting a rental): reload so the stock is current. */
    override fun onRestart() {
        super.onRestart()
        viewModel.loadProduct()
    }

    private fun render(state: UiState<Equipment>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        binding.groupProduct.isVisible = state is UiState.Success
        when (state) {
            is UiState.Success -> showProduct(state.data)
            is UiState.Error -> binding.tvError.text = state.message ?: getString(R.string.player_product_not_found)
            UiState.Loading -> Unit
        }
    }

    private fun showProduct(equipment: Equipment) {
        val inStock = equipment.availableQuantity > 0
        binding.toolbar.title = equipment.name
        binding.tvIcon.text = categoryIcon(equipment.categoryId)
        Photos.show(equipment.imageUrl, binding.ivPhoto, binding.tvIcon)
        binding.tvName.text = equipment.name
        binding.tvPrice.text = getString(R.string.player_price_per_day, formatPrice(equipment.pricePerDay))
        binding.tvStock.text = if (inStock) getString(R.string.player_available, equipment.availableQuantity)
        else getString(R.string.player_out_of_stock)
        binding.tvStock.backgroundTintList = ContextCompat.getColorStateList(
            this, if (inStock) R.color.player_success else R.color.player_error
        )
        binding.tvBarcode.isVisible = equipment.barcode.isNotBlank()
        binding.tvBarcode.text = getString(R.string.player_barcode, equipment.barcode)
        updatePicker()
    }

    /** Refreshes the quantity, the cost for that quantity and what can still be added. */
    private fun updatePicker() {
        val equipment = (viewModel.product.value as? UiState.Success)?.data ?: return
        val quantity = viewModel.quantity.value ?: 1
        val remaining = viewModel.remaining(equipment)
        val inCart = CartRepository.current.quantityOf(equipment.id)

        binding.tvQuantity.text = NumberFormat.getIntegerInstance().format(quantity)
        binding.btnMinus.isEnabled = quantity > 1
        binding.btnPlus.isEnabled = quantity < remaining
        binding.tvLineTotal.text = getString(
            R.string.player_cost_per_day, formatPrice(equipment.pricePerDay * quantity)
        )
        binding.tvInCart.isVisible = inCart > 0
        binding.tvInCart.text = getString(R.string.player_in_cart, inCart)

        binding.groupQuantity.isVisible = remaining > 0
        binding.btnAddToCart.isEnabled = remaining > 0
        binding.tvUnavailable.isVisible = remaining == 0
        binding.tvUnavailable.text = getString(
            if (equipment.availableQuantity == 0) R.string.player_out_of_stock
            else R.string.player_all_in_cart
        )
    }

    private fun addToCart() {
        val name = (viewModel.product.value as? UiState.Success)?.data?.name.orEmpty()
        val quantity = viewModel.quantity.value ?: 1
        val error = viewModel.addToCart()
        if (error != null) {
            Snackbar.make(binding.root, error.messageRes(), Snackbar.LENGTH_SHORT)
                .setAnchorView(binding.bottomBar)
                .show()
            return
        }
        val message = resources.getQuantityString(R.plurals.player_added_quantity, quantity, quantity, name)
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.bottomBar)
            .setAction(R.string.player_view_cart) { startActivity(CartActivity.intent(this)) }
            .show()
    }
}
