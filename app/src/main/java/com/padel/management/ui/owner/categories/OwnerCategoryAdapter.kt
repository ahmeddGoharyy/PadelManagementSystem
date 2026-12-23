package com.padel.management.ui.owner.categories

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.R
import com.padel.management.data.model.Category
import com.padel.management.databinding.ItemOwnerCategoryBinding
import com.padel.management.ui.Photos
import com.padel.management.ui.player.categoryIcon

class OwnerCategoryAdapter(
    private val onEdit: (Category) -> Unit,
    private val onDelete: (Category) -> Unit
) : ListAdapter<Category, OwnerCategoryAdapter.ViewHolder>(DIFF) {

    // Creates one empty row.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOwnerCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    // Puts the category at this position into a row.
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemOwnerCategoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Fills the row and connects its Edit and Delete buttons.
        fun bind(category: Category) {
            val context = binding.root.context
            binding.tvIcon.text = categoryIcon(category.name.ifBlank { category.id })
            Photos.show(category.imageUrl, binding.ivPhoto, binding.tvIcon)
            binding.tvName.text = category.name
            binding.btnEdit.contentDescription = context.getString(R.string.owner_edit_named, category.name)
            binding.btnDelete.contentDescription = context.getString(R.string.owner_delete_named, category.name)
            binding.root.setOnClickListener { onEdit(category) }
            binding.btnEdit.setOnClickListener { onEdit(category) }
            binding.btnDelete.setOnClickListener { onDelete(category) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Category>() {
            // Checks whether two rows are the same category.
            override fun areItemsTheSame(oldItem: Category, newItem: Category): Boolean =
                oldItem.id == newItem.id

            // Checks whether a category's details stayed the same.
            override fun areContentsTheSame(oldItem: Category, newItem: Category): Boolean =
                oldItem == newItem
        }
    }
}
