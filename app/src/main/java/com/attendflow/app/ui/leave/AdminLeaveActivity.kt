package com.attendflow.app.ui.leave

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.LeaveRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.databinding.ActivityAdminLeaveBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdminLeaveActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminLeaveBinding
    private val leaveRepository = LeaveRepository()
    private val authRepository = AuthRepository()
    private val userRepository = UserRepository()
    private lateinit var adapter: AdminLeaveAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminLeaveBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupRecyclerView()
        loadAllLeaves()
    }

    private fun setupRecyclerView() {
        adapter = AdminLeaveAdapter(
            listOf(),
            onApprove = { leave -> promptDecision(leave.leaveId, true) },
            onReject = { leave -> promptDecision(leave.leaveId, false) }
        )
        binding.recyclerViewAdminLeaves.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAdminLeaves.adapter = adapter
    }

    private fun promptDecision(leaveId: String, isApproval: Boolean) {
        val input = EditText(this).apply {
            hint = if (isApproval) "Approval comments (optional)" else "Rejection reason (required)"
        }

        AlertDialog.Builder(this)
            .setTitle(if (isApproval) "Approve Leave Request" else "Reject Leave Request")
            .setView(input)
            .setPositiveButton(if (isApproval) "Approve" else "Reject") { _, _ ->
                val comments = input.text.toString().trim()
                if (!isApproval && comments.isBlank()) {
                    Toast.makeText(this, "Rejection reason is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                processDecision(leaveId, isApproval, comments)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun processDecision(leaveId: String, isApproval: Boolean, comments: String) {
        val user = authRepository.currentUser ?: return
        binding.progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            val userProfileResult = userRepository.getUserProfile(user.uid)
            val approverName = userProfileResult.getOrNull()?.name ?: "Administrator"

            val result = if (isApproval) {
                leaveRepository.approveLeave(leaveId, user.uid, approverName, comments)
            } else {
                leaveRepository.rejectLeave(leaveId, user.uid, approverName, comments)
            }

            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (result.isSuccess) {
                    Toast.makeText(this@AdminLeaveActivity, if (isApproval) "Leave approved successfully" else "Leave rejected", Toast.LENGTH_SHORT).show()
                    loadAllLeaves()
                } else {
                    Toast.makeText(this@AdminLeaveActivity, result.exceptionOrNull()?.message ?: "Failed to process request", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun loadAllLeaves() {
        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val result = leaveRepository.getAllLeaves()
            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (result.isSuccess) {
                    adapter.updateList(result.getOrNull() ?: listOf())
                } else {
                    Toast.makeText(this@AdminLeaveActivity, result.exceptionOrNull()?.message ?: "Failed to load leaves", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
