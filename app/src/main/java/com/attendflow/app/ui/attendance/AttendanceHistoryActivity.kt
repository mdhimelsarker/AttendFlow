package com.attendflow.app.ui.attendance

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.databinding.ActivityAttendanceHistoryBinding
import com.attendflow.app.utils.Resource
import java.util.Locale

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private val viewModel: AttendanceHistoryViewModel by viewModels()
    private lateinit var adapter: AttendanceAdapter

    companion object {
        private const val TAG = "AttendanceHistory"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupObservers()
        setupListeners()

        viewModel.loadAttendanceHistory()
    }

    private fun setupRecyclerView() {
        adapter = AttendanceAdapter(listOf()) { attendance ->
            showAttendanceDetailsDialog(attendance)
        }
        binding.recyclerViewAttendance.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAttendance.adapter = adapter
    }

    private fun showAttendanceDetailsDialog(item: com.attendflow.app.data.model.Attendance) {
        val details = buildString {
            append("Date: ${item.date}\n")
            append("Status: ${item.status}\n")
            append("Check-In Time: ${item.checkInTime.ifBlank { "--" }}\n")
            append("Check-Out Time: ${item.checkOutTime.ifBlank { "--" }}\n")
            append("Working Hours: ${item.totalWorkingHours.ifBlank { "--" }}\n")
            append("Overtime: ${item.overtimeHours.ifBlank { "0 hrs 0 mins" }}\n")
            append("Workplace: ${item.workplaceName.ifBlank { "Office" }}\n")
            append("Late Arrival: ${if (item.isLate) "Yes" else "No"}\n")
            append("Early Departure: ${if (item.isEarlyDeparture) "Yes" else "No"}\n")
            append("Face Verified: ${if (item.faceVerified) "Yes" else "No"}\n")
            append(String.format(Locale.getDefault(), "Check-In Location: %.4f, %.4f", item.checkInLat, item.checkInLng))
            if (item.checkOutLat != 0.0 || item.checkOutLng != 0.0) {
                append(String.format(Locale.getDefault(), "\nCheck-Out Location: %.4f, %.4f", item.checkOutLat, item.checkOutLng))
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Attendance Details")
            .setMessage(details)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun setupObservers() {
        viewModel.summaryState.observe(this) { summary ->
            binding.tvSummary?.text = summary.summaryText
            binding.tvSummary?.visibility = View.VISIBLE
        }

        viewModel.attendanceListState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.tvEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = resource.data ?: listOf()
                    adapter.updateList(list)
                    if (list.isEmpty()) {
                        binding.tvEmpty.text = "No attendance records found"
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    val errorMsg = resource.message ?: "Failed to load attendance history"
                    Log.e(TAG, "Error loading attendance history: $errorMsg")
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                    binding.tvEmpty.text = "Error: $errorMsg\n\nTap here to retry."
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.tvEmpty.setOnClickListener {
                        viewModel.loadAttendanceHistory()
                    }
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnFilterAll.setOnClickListener {
            viewModel.filterHistory("All")
        }
        binding.btnFilterWeek.setOnClickListener {
            viewModel.filterHistory("Week")
        }
        binding.btnFilterMonth.setOnClickListener {
            viewModel.filterHistory("Month")
        }
        binding.tvEmpty.setOnClickListener {
            viewModel.loadAttendanceHistory()
        }
    }
}
