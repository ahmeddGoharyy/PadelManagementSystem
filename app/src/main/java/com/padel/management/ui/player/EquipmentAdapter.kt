package com.padel.management.ui.player

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.R
import com.padel.management.data.model.Cart
import com.padel.management.data.model.Equipment
import com.padel.management.databinding.ItemEquipmentBinding
import com.padel.management.ui.Photos

/**
 * A list of equipment with price, stock and an "Add" button.
 * Reusable by any player screen that lists products (category, search).
 */
class EquipmentAdapter(
    private val onClick: (Equipment) -> Unit,
    private val onAdd: (Equipment) -> Unit
) : ListAdapter<Equipment, EquipmentAdapter.ViewHolder>(Diff) {

    /** Units of each product (by id) already in the cart. */
    private var inCart: Map<String, Int> = emptyMap()

    fun setCartQuantities(quantities: Map<String, Int>) {
        if (quantities == inCart) return
        val changed = (quantities.keys + inCart.keys).filter { quantities[it] != inCart[it] }.toSet()
        inCart = quantities
        currentList.forEachIndexed { index, item ->
            if (item.id in changed) notifyItemChanged(index)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemEquipmentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemEquipmentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Equipment) {
            val context = binding.root.context
            val inStock = item.availableQuantity > 0
            val quantityInCart = inCart[item.id] ?: 0

            binding.tvIcon.text = categoryIcon(item.categoryId)
            Photos.show(item.imageUrl, binding.ivPhoto, binding.tvIcon)
            binding.tvName.text = item.name
            binding.tvPrice.text = context.getString(R.string.player_price_per_day, formatPrice(item.pricePerDay))
            binding.tvStock.text = if (inStock) {
                context.getString(R.string.player_available, item.availableQuantity)
            } else {
                context.getString(R.string.player_out_of_stock)
            }
            binding.tvStock.backgroundTintList = ContextCompat.getColorStateList(
                context, if (inStock) R.color.player_success else R.color.player_error
            )
            binding.tvInCart.isVisible = quantityInCart > 0
            binding.tvInCart.text = context.getString(R.string.player_in_cart, quantityInCart)
            binding.btnAdd.isEnabled = quantityInCart < Cart.limitFor(item)

            binding.root.setOnClickListener { onClick(item) }
            binding.btnAdd.setOnClickListener { onAdd(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Equipment>() {
        override fun areItemsTheSame(old: Equipment, new: Equipment) = old.id == new.id
        override fun areContentsTheSame(old: Equipment, new: Equipment) = old == new
    }
}
