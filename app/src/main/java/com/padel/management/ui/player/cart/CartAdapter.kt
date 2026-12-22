package com.padel.management.ui.player.cart

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.R
import com.padel.management.data.model.Cart
import com.padel.management.data.model.CartItem
import com.padel.management.databinding.ItemCartBinding
import com.padel.management.ui.Photos
import com.padel.management.ui.player.categoryIcon
import com.padel.management.ui.player.formatPrice
import java.text.NumberFormat

class CartAdapter(
    private val onIncrease: (CartItem) -> Unit,
    private val onDecrease: (CartItem) -> Unit,
    private val onRemove: (CartItem) -> Unit
) : ListAdapter<CartItem, CartAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CartItem) {
            val context = binding.root.context
            val equipment = item.equipment

            binding.tvIcon.text = categoryIcon(equipment.categoryId)
            Photos.show(equipment.imageUrl, binding.ivPhoto, binding.tvIcon)
            binding.tvName.text = equipment.name
            binding.tvUnitPrice.text = context.getString(R.string.player_price_per_day, formatPrice(equipment.pricePerDay))
            binding.tvLineTotal.text = context.getString(R.string.player_cost_per_day, formatPrice(item.dailyCost))
            binding.tvQuantity.text = NumberFormat.getIntegerInstance().format(item.quantity)

            binding.btnMinus.isEnabled = item.quantity > 1
            binding.btnPlus.isEnabled = item.quantity < Cart.limitFor(equipment)
            binding.btnMinus.setOnClickListener { onDecrease(item) }
            binding.btnPlus.setOnClickListener { onIncrease(item) }
            binding.btnRemove.setOnClickListener { onRemove(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(old: CartItem, new: CartItem) = old.equipment.id == new.equipment.id
        override fun areContentsTheSame(old: CartItem, new: CartItem) = old == new
    }
}
