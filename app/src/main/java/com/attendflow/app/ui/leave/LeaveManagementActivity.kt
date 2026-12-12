package com.attendflow.app.ui.leave

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.R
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
        viewModel.loadLeaveBalance()
    }

    private fun setupDropdown() {
        val leaveTypes = listOf("Sick", "Casual", "Annual", "Emergency")
        val adapter = ArrayAdapter(this, R.layout.item_dropdown, leaveTypes)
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
        leaveAdapter = LeaveAdapter(
            listOf(),
            onCancelClick = { leave -> viewModel.cancelLeave(leave.leaveId) },
            onViewAttachment = { leave ->
                if (leave.supportingDocumentUrl.isNotBlank()) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(leave.supportingDocumentUrl))
                        startActivity(intent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this, "No application found to open attachment", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "No attachment available", Toast.LENGTH_SHORT).show()
                }
            }
        )
        binding.recyclerViewLeaves.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewLeaves.adapter = leaveAdapter
    }

    private fun setupObservers() {
        viewModel.balanceState.observe(this) { resource ->
            when (resource) {
                is Resource.Success -> {
                    val bal = resource.data
                    if (bal != null) {
                        val sickRem = bal.sickTotal - bal.sickUsed
                        val casualRem = bal.casualTotal - bal.casualUsed
                        val annualRem = bal.annualTotal - bal.annualUsed
                        binding.tvLeaveBalance.text = "Balance: Sick ($sickRem/${bal.sickTotal}) | Casual ($casualRem/${bal.casualTotal}) | Annual ($annualRem/${bal.annualTotal})"
                    }
                }
                else -> {}
            }
        }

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
