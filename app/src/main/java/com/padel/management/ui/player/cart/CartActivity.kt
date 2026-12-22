package com.padel.management.ui.player.cart

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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

    private lateinit var binding: ActivityCartBinding
    private val viewModel: CartViewModel by viewModels()
    private val adapter = CartAdapter(
        onIncrease = { showError(viewModel.increase(it)) },
        onDecrease = { showError(viewModel.decrease(it)) },
        onRemove = ::removeItem
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.summary)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = adapter
        binding.btnDaysMinus.setOnClickListener { showError(viewModel.decreaseDays()) }
        binding.btnDaysPlus.setOnClickListener { showError(viewModel.increaseDays()) }
        binding.btnBrowse.setOnClickListener { finish() }
        binding.btnSubmit.setOnClickListener { confirmSubmit() }

        viewModel.cart.observe(this, ::render)
        viewModel.submit.observe(this, ::renderSubmit)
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
        val cart = viewModel.cart.value ?: return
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
            .setPositiveButton(R.string.player_confirm) { _, _ -> viewModel.submitRental() }
            .show()
    }

    private fun renderSubmit(state: SubmitState) {
        val submitting = state is SubmitState.Submitting
        binding.overlaySubmitting.isVisible = submitting
        binding.btnSubmit.isEnabled = !submitting
        when (state) {
            is SubmitState.Success -> showSubmitted(state)
            is SubmitState.Error -> {
                viewModel.onSubmitResultShown()
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.player_submit_failed_title)
                    .setMessage(state.message ?: getString(R.string.player_submit_failed))
                    .setPositiveButton(R.string.player_ok, null)
                    .show()
            }
            SubmitState.Idle, SubmitState.Submitting -> Unit
        }
    }

    /** The rental is saved and the cart is now empty. */
    private fun showSubmitted(result: SubmitState.Success) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.player_submitted_title)
            .setMessage(
                getString(
                    R.string.player_submitted_message,
                    formatPrice(result.totalCost),
                    resources.getQuantityString(R.plurals.player_day_count, result.days, result.days)
                )
            )
            .setCancelable(false)
            .setPositiveButton(R.string.player_ok) { _, _ ->
                viewModel.onSubmitResultShown()
                finish()
            }
            .setNeutralButton(R.string.player_my_rentals) { _, _ ->
                viewModel.onSubmitResultShown()
                startActivity(MyRentalsActivity.intent(this))
                finish()
            }
            .show()
    }

    private fun removeItem(item: CartItem) {
        viewModel.remove(item)
        Snackbar.make(binding.root, getString(R.string.player_removed_from_cart, item.equipment.name), Snackbar.LENGTH_LONG)
            .setAnchorView(binding.summary.takeIf { it.isVisible })
            .setAction(R.string.player_undo) { showError(viewModel.restore(item)) }
            .show()
    }

    private fun showError(error: CartError?) {
        error ?: return
        Snackbar.make(binding.root, error.messageRes(), Snackbar.LENGTH_SHORT)
            .setAnchorView(binding.summary.takeIf { it.isVisible })
            .show()
    }
}
