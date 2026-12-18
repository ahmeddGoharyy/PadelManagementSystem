package com.padel.management.ui.owner.report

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
import com.padel.management.databinding.ItemOwnerReportRentalBinding
import com.padel.management.ui.player.formatPrice
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OwnerReportAdapter(
    private val onMarkReturned: (Rental) -> Unit
) : ListAdapter<Rental, OwnerReportAdapter.ViewHolder>(DIFF) {

    private val dateTimeFormat = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOwnerReportRentalBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemOwnerReportRentalBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(rental: Rental) {
            val context = binding.root.context
            val isRented = rental.status == RentalStatus.RENTED

            binding.tvStatus.text = context.getString(
                if (isRented) R.string.owner_status_rented else R.string.owner_status_returned
            )
            binding.tvStatus.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isRented) R.color.owner_status_rented else R.color.owner_status_returned
                )
            )

            binding.tvTotal.text = formatPrice(rental.totalCost)
            binding.tvRentDate.text = context.getString(
                R.string.owner_report_rented_at,
                dateTimeFormat.format(Date(rental.rentDate))
            )

            val returnMillis = rental.returnDate
            binding.tvReturnDate.isVisible = returnMillis != null
            if (returnMillis != null) {
                binding.tvReturnDate.text = context.getString(
                    R.string.owner_report_returned_at,
                    dateTimeFormat.format(Date(returnMillis))
                )
            }

            val itemsSummary = rental.items.joinToString("\n") { item ->
                "${item.qty}× ${item.name} (${formatPrice(item.pricePerDay)}/day)"
            }
            binding.tvItems.text = itemsSummary
            binding.tvDays.text = context.resources.getQuantityString(
                R.plurals.owner_report_days,
                rental.days,
                rental.days
            )

            binding.btnMarkReturned.isVisible = isRented
            binding.btnMarkReturned.setOnClickListener { onMarkReturned(rental) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Rental>() {
            override fun areItemsTheSame(oldItem: Rental, newItem: Rental): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Rental, newItem: Rental): Boolean =
                oldItem == newItem
        }
    }
}
