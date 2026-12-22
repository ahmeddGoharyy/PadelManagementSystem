package com.padel.management.ui.player.cart

import com.padel.management.data.repository.PlayerRentalRepository
import com.padel.management.data.repository.CartRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.model.CartItem
import com.padel.management.databinding.ActivityCartBinding
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.formatPrice
import com.padel.management.ui.player.messageRes
import com.padel.management.ui.player.rentals.MyRentalsActivity
import java.text.NumberFormat

/** The rental cart: edit quantities, remove items, pick rental days, see the total cost. */
class CartActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, CartActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityCartBinding
    // The helper class that saves the rental in Firebase.
    private val rentals = PlayerRentalRepository()
    // True while the rental is being saved, so it is not sent twice.
    private var submitting = false
    private val adapter = CartAdapter(
        onIncrease = { changeQuantity(it, it.quantity + 1) },
        onDecrease = { changeQuantity(it, it.quantity - 1) },
        onRemove = ::removeItem
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.summary)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = adapter
        binding.btnDaysMinus.setOnClickListener { changeDays(-1) }
        binding.btnDaysPlus.setOnClickListener { changeDays(1) }
        binding.btnBrowse.setOnClickListener { finish() }
        binding.btnSubmit.setOnClickListener { confirmSubmit() }

        // Redraw the screen every time the cart changes.
        CartRepository.cart.observe(this, ::render)
    }

    private fun render(cart: Cart) {
        binding.groupEmpty.isVisible = cart.isEmpty
        binding.rvCart.isVisible = !cart.isEmpty
        binding.summary.isVisible = !cart.isEmpty
        adapter.submitList(cart.items)

        val numbers = NumberFormat.getIntegerInstance()
        binding.toolbar.subtitle = resources.getQuantityString(
            R.plurals.player_cart_units, cart.totalUnits, cart.totalUnits
        )
        binding.tvDays.text = numbers.format(cart.days)
        binding.btnDaysMinus.isEnabled = cart.days > 1
        binding.btnDaysPlus.isEnabled = cart.days < Cart.MAX_DAYS
        binding.tvDailyTotal.text = formatPrice(cart.dailyTotal)
        binding.tvDaysCount.text = resources.getQuantityString(R.plurals.player_days, cart.days, cart.days)
        binding.tvTotal.text = formatPrice(cart.totalCost)
    }

    /** Shows what will be rented and the total, then submits on "Confirm". */
    private fun confirmSubmit() {
        val cart = CartRepository.current
        val lines = cart.items.joinToString("\n") { "• ${it.quantity} × ${it.equipment.name}" }
        val message = getString(
            R.string.player_confirm_message,
            lines,
            resources.getQuantityString(R.plurals.player_day_count, cart.days, cart.days),
            formatPrice(cart.totalCost)
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.player_confirm_title)
            .setMessage(message)
            .setNegativeButton(R.string.player_cancel, null)
            .setPositiveButton(R.string.player_confirm) { _, _ -> submitRental() }
            .show()
    }

    // Never goes below 1; the player removes an item with its delete button.
    private fun changeQuantity(item: CartItem, quantity: Int) {
        if (quantity >= 1) showError(CartRepository.updateQuantity(item.equipment.id, quantity))
    }

    private fun changeDays(step: Int) {
        val days = CartRepository.current.days + step
        if (days >= 1) showError(CartRepository.setDays(days))
    }

    // Saves the rental and lowers the stock. The cart is cleared only on success.
    private fun submitRental() {
        val cart = CartRepository.current
        if (cart.isEmpty || submitting) return
        showSubmitting(true)
        rentals.submit(cart)
            .addOnSuccessListener {
                CartRepository.clear()
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                showSubmitting(false)
                showSubmitted(cart.totalCost, cart.days)
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                showSubmitting(false)
                showSubmitFailed(it.localizedMessage)
            }
    }

    private fun showSubmitting(value: Boolean) {
        submitting = value
        binding.overlaySubmitting.isVisible = value
        binding.btnSubmit.isEnabled = !value
    }

    private fun showSubmitFailed(message: String?) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.player_submit_failed_title)
            .setMessage(message ?: getString(R.string.player_submit_failed))
            .setPositiveButton(R.string.player_ok, null)
            .show()
    }

    /** The rental is saved and the cart is now empty. */
    private fun showSubmitted(totalCost: Double, days: Int) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.player_submitted_title)
            .setMessage(
                getString(
                    R.string.player_submitted_message,
                    formatPrice(totalCost),
                    resources.getQuantityString(R.plurals.player_day_count, days, days)
                )
            )
            .setCancelable(false)
            .setPositiveButton(R.string.player_ok) { _, _ ->
                finish()
            }
            .setNeutralButton(R.string.player_my_rentals) { _, _ ->
                startActivity(MyRentalsActivity.intent(this))
                finish()
            }
            .show()
    }

    private fun removeItem(item: CartItem) {
        CartRepository.remove(item.equipment.id)
        Snackbar.make(binding.root, getString(R.string.player_removed_from_cart, item.equipment.name), Snackbar.LENGTH_LONG)
            .setAnchorView(binding.summary.takeIf { it.isVisible })
            .setAction(R.string.player_undo) { showError(CartRepository.add(item.equipment, item.quantity)) }
            .show()
    }

    private fun showError(error: CartError?) {
        error ?: return
        Snackbar.make(binding.root, error.messageRes(), Snackbar.LENGTH_SHORT)
            .setAnchorView(binding.summary.takeIf { it.isVisible })
            .show()
    }
}
