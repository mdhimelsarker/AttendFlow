package com.attendflow.app.ui.leave

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.databinding.ActivityLeaveManagementBinding
import com.attendflow.app.utils.Resource
import java.util.Calendar

class LeaveManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaveManagementBinding
    private val viewModel: LeaveManagementViewModel by viewModels()
    private lateinit var leaveAdapter: LeaveAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLeaveManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDropdown()
        setupDatePickers()
        setupRecyclerView()
        setupObservers()
        setupListeners()

        viewModel.loadLeaveHistory()
    }

    private fun setupDropdown() {
        val leaveTypes = listOf("Sick", "Casual", "Annual", "Emergency")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, leaveTypes)
        binding.actvLeaveType.setAdapter(adapter)
    }

    private fun setupDatePickers() {
        val calendar = Calendar.getInstance()

        binding.etStartDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val dateStr = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    binding.etStartDate.setText(dateStr)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.etEndDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val dateStr = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    binding.etEndDate.setText(dateStr)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupRecyclerView() {
        leaveAdapter = LeaveAdapter(listOf())
        binding.recyclerViewLeaves.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewLeaves.adapter = leaveAdapter
    }

    private fun setupObservers() {
        viewModel.leaveListState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    leaveAdapter.updateList(resource.data ?: listOf())
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.applyState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSubmitLeave.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmitLeave.isEnabled = true
                    Toast.makeText(this, resource.data, Toast.LENGTH_SHORT).show()
                    binding.etStartDate.text?.clear()
                    binding.etEndDate.text?.clear()
                    binding.etReason.text?.clear()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmitLeave.isEnabled = true
                    Toast.makeText(this, resource.message ?: "Failed to apply leave", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnSubmitLeave.setOnClickListener {
            val leaveType = binding.actvLeaveType.text.toString().trim()
            val startDate = binding.etStartDate.text.toString().trim()
            val endDate = binding.etEndDate.text.toString().trim()
            val reason = binding.etReason.text.toString().trim()

            viewModel.applyLeave(leaveType, startDate, endDate, reason)
        }

        binding.btnFilterAll.setOnClickListener { viewModel.filterLeaves("All") }
        binding.btnFilterPending.setOnClickListener { viewModel.filterLeaves("Pending") }
        binding.btnFilterApproved.setOnClickListener { viewModel.filterLeaves("Approved") }
        binding.btnFilterRejected.setOnClickListener { viewModel.filterLeaves("Rejected") }
    }
}
