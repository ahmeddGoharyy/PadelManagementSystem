package com.padel.management.ui.player.product

import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.repository.CatalogRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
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

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityProductDetailsBinding
    // The helper class that reads products from Firebase.
    private val catalog = CatalogRepository()
    /** The product on screen; null while loading or if it was not found. */
    private var product: Equipment? = null
    /** The quantity the player picked, before adding it to the cart. */
    private var quantity = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityProductDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.bottomBar)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnRetry.setOnClickListener { loadProduct() }
        binding.btnMinus.setOnClickListener { decrease() }
        binding.btnPlus.setOnClickListener { increase() }
        binding.btnAddToCart.setOnClickListener { addToCart() }

        CartRepository.cart.observe(this) { updatePicker() }
        loadProduct()
    }

    /** Coming back (e.g. after submitting a rental): reload so the stock is current. */
    override fun onRestart() {
        super.onRestart()
        loadProduct()
    }

    // Asks Firebase for the product, so the price and stock are current.
    private fun loadProduct() {
        render(UiState.Loading)
        catalog.getEquipment(intent.getStringExtra(EXTRA_EQUIPMENT_ID).orEmpty())
            .addOnSuccessListener { equipment ->
                product = equipment
                quantity = 1
                // null means the product was deleted.
                render(if (equipment == null) UiState.Error(null) else UiState.Success(equipment))
            }
            .addOnFailureListener { render(UiState.Error(it.localizedMessage)) }
    }

    /** Units the player can still add: the limit for this product minus what is already in the cart. */
    private fun remaining(equipment: Equipment): Int =
        (Cart.limitFor(equipment) - CartRepository.current.quantityOf(equipment.id)).coerceAtLeast(0)

    private fun increase() {
        val equipment = product ?: return
        if (quantity < remaining(equipment)) {
            quantity++
            updatePicker()
        }
    }

    private fun decrease() {
        if (quantity > 1) {
            quantity--
            updatePicker()
        }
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
        val equipment = product ?: return
        val remaining = remaining(equipment)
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
            when {
                equipment.availableQuantity == 0 -> R.string.player_out_of_stock
                inCart >= Cart.MAX_PER_PRODUCT -> R.string.player_cart_error_units
                else -> R.string.player_all_in_cart
            }
        )
    }

    private fun addToCart() {
        val equipment = product ?: return
        val added = quantity
        val error: CartError? = CartRepository.add(equipment, added)
        if (error != null) {
            Snackbar.make(binding.root, error.messageRes(), Snackbar.LENGTH_SHORT)
                .setAnchorView(binding.bottomBar)
                .show()
            return
        }
        quantity = 1
        updatePicker()
        val message = resources.getQuantityString(R.plurals.player_added_quantity, added, added, equipment.name)
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.bottomBar)
            .setAction(R.string.player_view_cart) { startActivity(CartActivity.intent(this)) }
            .show()
    }
}
