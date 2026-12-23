package com.padel.management.ui.owner.equipment

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.R
import com.padel.management.data.model.Equipment
import com.padel.management.databinding.ItemOwnerEquipmentBinding
import com.padel.management.ui.Photos
import com.padel.management.ui.player.categoryIcon
import com.padel.management.ui.player.formatPrice

class OwnerEquipmentAdapter(
    private val onEdit: (Equipment) -> Unit,
    private val onDelete: (Equipment) -> Unit
) : ListAdapter<Equipment, OwnerEquipmentAdapter.ViewHolder>(DIFF) {

    private var categoryNames: Map<String, String> = emptyMap()

    // Gives the adapter a new list and the category names.
    fun submitEquipment(items: List<Equipment>, categoryNamesById: Map<String, String>) {
        categoryNames = categoryNamesById
        submitList(items)
    }

    // Creates one empty row.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOwnerEquipmentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    // Puts the item at this position into a row.
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemOwnerEquipmentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Fills the row and connects its Edit and Delete buttons.
        fun bind(item: Equipment) {
            val context = binding.root.context
            val categoryName = categoryNames[item.categoryId] ?: item.categoryId

            binding.tvIcon.text = categoryIcon(categoryName.ifBlank { item.name })
            Photos.show(item.imageUrl, binding.ivPhoto, binding.tvIcon)
            binding.tvName.text = item.name
            binding.tvCategory.text = categoryName
            binding.tvPrice.text = context.getString(
                R.string.owner_equipment_price_per_day,
                formatPrice(item.pricePerDay)
            )
            val inStock = item.availableQuantity > 0
            binding.tvStock.text = if (inStock) {
                context.getString(R.string.owner_equipment_stock, item.availableQuantity)
            } else {
                context.getString(R.string.owner_equipment_out_of_stock)
            }
            val stockColor = if (inStock) {
                R.color.owner_status_returned
            } else {
                R.color.owner_error
            }
            binding.tvStock.backgroundTintList = ContextCompat.getColorStateList(context, stockColor)

            binding.tvBarcode.isVisible = item.barcode.isNotBlank()
            binding.tvBarcode.text = context.getString(
                R.string.owner_equipment_barcode_label,
                item.barcode
            )

            binding.btnEdit.contentDescription = context.getString(R.string.owner_edit_named, item.name)
            binding.btnDelete.contentDescription = context.getString(R.string.owner_delete_named, item.name)
            binding.root.setOnClickListener { onEdit(item) }
            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Equipment>() {
            // Checks whether two rows are the same item.
            override fun areItemsTheSame(oldItem: Equipment, newItem: Equipment): Boolean =
                oldItem.id == newItem.id

            // Checks whether an item's details stayed the same.
            override fun areContentsTheSame(oldItem: Equipment, newItem: Equipment): Boolean =
                oldItem == newItem
        }
    }
}
