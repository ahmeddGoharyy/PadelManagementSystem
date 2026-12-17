package com.padel.management.ui.player.cart

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartError
import com.padel.management.data.model.CartItem
import com.padel.management.databinding.ActivityCartBinding
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.formatPrice
import com.padel.management.ui.player.messageRes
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
        enableEdgeToEdge()
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.summary)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = adapter
        binding.btnDaysMinus.setOnClickListener { showError(viewModel.decreaseDays()) }
        binding.btnDaysPlus.setOnClickListener { showError(viewModel.increaseDays()) }
        binding.btnBrowse.setOnClickListener { finish() }

        viewModel.cart.observe(this, ::render)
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
