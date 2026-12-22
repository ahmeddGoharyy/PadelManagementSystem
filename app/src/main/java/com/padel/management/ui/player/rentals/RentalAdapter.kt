package com.padel.management.ui.player.rentals

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padel.management.R
import com.padel.management.data.model.Rental
import com.padel.management.data.model.RentalStatus
import com.padel.management.databinding.ItemRentalBinding
import com.padel.management.ui.player.formatPrice
import java.text.DateFormat
import java.util.Date

class RentalAdapter : ListAdapter<Rental, RentalAdapter.ViewHolder>(Diff) {

    private val dateFormat: DateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemRentalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemRentalBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(rental: Rental) {
            val context = binding.root.context
            val returned = rental.status == RentalStatus.RETURNED

            binding.tvRentalId.text = context.getString(R.string.player_rental_number, rental.id.take(6).uppercase())
            binding.tvRentDate.text = context.getString(R.string.player_rented_on, dateFormat.format(Date(rental.rentDate)))

            binding.tvStatus.text = context.getString(
                if (returned) R.string.player_status_returned else R.string.player_status_rented
            )
            binding.tvStatus.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, if (returned) R.color.player_success else R.color.player_accent)
            )

            binding.tvItems.text = rental.items.joinToString("\n") { item ->
                context.getString(
                    R.string.player_rental_line,
                    item.qty,
                    item.name,
                    formatPrice(item.pricePerDay * item.qty)
                )
            }
            binding.tvDays.text = context.resources.getQuantityString(
                R.plurals.player_day_count, rental.days, rental.days
            )
            binding.tvTotal.text = formatPrice(rental.totalCost)

            val returnDate = rental.returnDate
            binding.tvReturnDate.isVisible = returned && returnDate != null
            if (returnDate != null) {
                binding.tvReturnDate.text = context.getString(R.string.player_returned_on, dateFormat.format(Date(returnDate)))
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Rental>() {
        override fun areItemsTheSame(old: Rental, new: Rental) = old.id == new.id
        override fun areContentsTheSame(old: Rental, new: Rental) = old == new
    }
}
