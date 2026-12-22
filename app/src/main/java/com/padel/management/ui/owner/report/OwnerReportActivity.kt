package com.padel.management.ui.owner.report

import com.padel.management.ui.owner.isOnline
import com.padel.management.ui.owner.ownerErrorMessage
import com.padel.management.ui.owner.OwnerValidator
import com.padel.management.data.repository.OwnerRepository
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Rental
import com.padel.management.databinding.ActivityOwnerReportBinding
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.formatPrice
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Shows the rentals and returns of one day.
class OwnerReportActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, OwnerReportActivity::class.java)
    }

    // Gives access to the views in the XML layout.
    private lateinit var binding: ActivityOwnerReportBinding
    // The helper class that reads and writes the owner's data in Firebase.
    private val repository = OwnerRepository()
    private var selectedDateMillis = System.currentTimeMillis()
    private val adapter = OwnerReportAdapter(::confirmMarkReturned)
    private val headerDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        // Connect this file to its XML layout and show it.
        binding = ActivityOwnerReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the content away from the status bar and navigation bar.
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvRentals)

        // The back arrow closes this screen.
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvRentals.layoutManager = LinearLayoutManager(this)
        binding.rvRentals.adapter = adapter
        binding.btnPickDate.setOnClickListener { openDatePicker() }
        binding.btnRetry.setOnClickListener { loadReport() }

        updateSelectedDateLabel(selectedDateMillis)
        loadReport()
    }

    private fun openDatePicker() {
        val localCal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        val utcSelection = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.owner_report_picker_title)
            .setSelection(utcSelection)
            .build()

        picker.addOnPositiveButtonClickListener { pickedUtcMillis ->
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = pickedUtcMillis
            }
            val localPicked = Calendar.getInstance().apply {
                clear()
                set(
                    utcCal.get(Calendar.YEAR),
                    utcCal.get(Calendar.MONTH),
                    utcCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis

            updateSelectedDateLabel(localPicked)
            selectedDateMillis = localPicked
            loadReport()
        }
        picker.show(supportFragmentManager, "owner_report_date_picker")
    }

    private fun updateSelectedDateLabel(millis: Long) {
        binding.tvSelectedDate.text = headerDateFormat.format(Date(millis))
    }

    // Reads the rentals of the chosen day and counts them.
    private fun loadReport() {
        showLoading()
        val (start, end) = OwnerValidator.dayBoundsMillis(selectedDateMillis)
        repository.getRentalsForDateRange(start, end)
            .addOnSuccessListener { showReport(it, start, end) }
            .addOnFailureListener { showError(it.localizedMessage) }
    }

    private fun showLoading() {
        binding.progress.isVisible = true
        binding.groupError.isVisible = false
        binding.tvEmpty.isVisible = false
        binding.rvRentals.isVisible = false
    }

    private fun showReport(rentals: List<Rental>, start: Long, end: Long) {
        val rented = rentals.filter { it.rentDate in start until end }
        val returned = rentals.count {
            val date = it.returnDate
            date != null && date in start until end
        }
        binding.progress.isVisible = false
        binding.cardSummary.isVisible = true
        binding.tvRentedCount.text = rented.size.toString()
        binding.tvReturnedCount.text = returned.toString()
        binding.tvRevenue.text = formatPrice(rented.sumOf { it.totalCost })
        binding.tvEmpty.isVisible = rentals.isEmpty()
        binding.rvRentals.isVisible = rentals.isNotEmpty()
        adapter.submitList(rentals)
    }

    private fun showError(message: String?) {
        binding.progress.isVisible = false
        binding.cardSummary.isVisible = false
        binding.groupError.isVisible = true
        binding.tvError.text = message ?: getString(R.string.owner_error_report)
    }

    private fun confirmMarkReturned(rental: Rental) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_mark_returned_title)
            .setMessage(R.string.owner_mark_returned_message)
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_mark_returned) { _, _ ->
                markReturned(rental.id)
            }
            .show()
    }

    // Puts the items back in stock, then reloads the report.
    private fun markReturned(rentalId: String) {
        if (!isOnline()) {
            showMessage(getString(R.string.owner_error_offline))
            return
        }
        repository.markReturned(rentalId)
            .addOnSuccessListener {
                // The "returned" count belongs to the day of the return, which is today.
                val (start, end) = OwnerValidator.dayBoundsMillis(selectedDateMillis)
                val viewingToday = System.currentTimeMillis() in start until end
                showMessage(
                    getString(
                        if (viewingToday) R.string.owner_marked_returned
                        else R.string.owner_marked_returned_today
                    )
                )
                loadReport()
            }
            .addOnFailureListener {
                showMessage(ownerErrorMessage(it))
            }
    }

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }
}
