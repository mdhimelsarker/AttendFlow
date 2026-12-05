package com.attendflow.app.ui.attendance

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.databinding.ActivityAttendanceHistoryBinding
import com.attendflow.app.utils.Resource

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private val viewModel: AttendanceHistoryViewModel by viewModels()
    private lateinit var adapter: AttendanceAdapter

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
        adapter = AttendanceAdapter(listOf())
        binding.recyclerViewAttendance.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAttendance.adapter = adapter
    }

    private fun setupObservers() {
        viewModel.attendanceListState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = resource.data ?: listOf()
                    adapter.updateList(list)
                    if (list.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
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
    }
}
