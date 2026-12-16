package com.padel.management.ui.player.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.data.model.Category
import com.padel.management.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val onClick: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(category: Category) {
            binding.tvIcon.text = iconFor(category)
            binding.tvName.text = category.name
            binding.root.setOnClickListener { onClick(category) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(old: Category, new: Category) = old.id == new.id
        override fun areContentsTheSame(old: Category, new: Category) = old == new
    }

    companion object {
        /** Categories have no uploaded images (Storage needs a paid plan), so show an emoji. */
        fun iconFor(category: Category): String {
            val key = "${category.id} ${category.name}".lowercase()
            return when {
                "racket" in key -> "🎾"    // 🎾
                "ball" in key -> "🥎"      // 🥎
                "shoe" in key -> "👟"      // 👟
                "bag" in key -> "🎒"       // 🎒
                "access" in key -> "🧢"    // 🧢
                else -> category.name.take(1).uppercase()
            }
        }
    }
}
