package com.padel.management.ui.owner.report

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
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.padel.management.R
import com.padel.management.data.model.Rental
import com.padel.management.databinding.ActivityOwnerReportBinding
import com.padel.management.ui.player.UiState
import com.padel.management.ui.player.applySystemBarInsets
import com.padel.management.ui.player.formatPrice
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OwnerReportActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, OwnerReportActivity::class.java)
    }

    private lateinit var binding: ActivityOwnerReportBinding
    private val viewModel: OwnerReportViewModel by viewModels()
    private val adapter = OwnerReportAdapter(::confirmMarkReturned)
    private val headerDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        binding = ActivityOwnerReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets(binding.root, top = binding.appBar, bottom = binding.rvRentals)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvRentals.layoutManager = LinearLayoutManager(this)
        binding.rvRentals.adapter = adapter
        binding.btnPickDate.setOnClickListener { openDatePicker() }
        binding.btnRetry.setOnClickListener { viewModel.loadReport() }

        updateSelectedDateLabel(viewModel.selectedDateMillis)
        viewModel.report.observe(this, ::renderReport)
        viewModel.returnEvent.observe(this, ::handleReturnEvent)
    }

    private fun openDatePicker() {
        val localCal = Calendar.getInstance().apply { timeInMillis = viewModel.selectedDateMillis }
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
            viewModel.selectDate(localPicked)
        }
        picker.show(supportFragmentManager, "owner_report_date_picker")
    }

    private fun updateSelectedDateLabel(millis: Long) {
        binding.tvSelectedDate.text = headerDateFormat.format(Date(millis))
    }

    private fun renderReport(state: UiState<DateReportData>) {
        binding.progress.isVisible = state is UiState.Loading
        binding.groupError.isVisible = state is UiState.Error
        when (state) {
            is UiState.Success -> {
                val data = state.data
                updateSelectedDateLabel(data.selectedDateMillis)
                binding.cardSummary.isVisible = true
                binding.tvRentedCount.text = data.rentedOnDateCount.toString()
                binding.tvReturnedCount.text = data.returnedOnDateCount.toString()
                binding.tvRevenue.text = formatPrice(data.revenueOnDate)
                binding.tvEmpty.isVisible = data.rentals.isEmpty()
                binding.rvRentals.isVisible = data.rentals.isNotEmpty()
                adapter.submitList(data.rentals)
            }
            is UiState.Error -> {
                binding.cardSummary.isVisible = false
                binding.tvEmpty.isVisible = false
                binding.rvRentals.isVisible = false
                binding.tvError.text = state.message ?: getString(R.string.owner_error_report)
            }
            UiState.Loading -> {
                binding.tvEmpty.isVisible = false
                binding.rvRentals.isVisible = false
            }
        }
    }

    private fun confirmMarkReturned(rental: Rental) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.owner_mark_returned_title)
            .setMessage(R.string.owner_mark_returned_message)
            .setNegativeButton(R.string.owner_cancel, null)
            .setPositiveButton(R.string.owner_mark_returned) { _, _ ->
                viewModel.markReturned(rental.id)
            }
            .show()
    }

    private fun handleReturnEvent(event: ReturnActionEvent?) {
        if (event == null) return
        val message = when (event) {
            ReturnActionEvent.Returned -> getString(R.string.owner_marked_returned)
            is ReturnActionEvent.Failed -> event.message ?: getString(R.string.owner_error_action)
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        viewModel.clearReturnEvent()
    }
}
