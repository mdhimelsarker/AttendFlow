package com.attendflow.app.ui.leave

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.Leave
import com.attendflow.app.databinding.ItemLeaveBinding

class LeaveAdapter(
    private var leaveList: List<Leave>,
    private val onCancelClick: (Leave) -> Unit,
    private val onViewAttachment: (Leave) -> Unit
) : RecyclerView.Adapter<LeaveAdapter.LeaveViewHolder>() {

    fun updateList(newList: List<Leave>) {
        leaveList = newList
        notifyDataSetChanged()
    }

    inner class LeaveViewHolder(val binding: ItemLeaveBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeaveViewHolder {
        val binding = ItemLeaveBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LeaveViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LeaveViewHolder, position: Int) {
        val item = leaveList[position]
        with(holder.binding) {
            tvLeaveType.text = "${item.leaveType} (${item.durationDays} days)"
            tvDates.text = "From: ${item.startDate} To: ${item.endDate}"
            tvReason.text = "Reason: ${item.reason}"
            tvAppliedAt.text = "Applied on: ${item.appliedAt}"
            tvStatus.text = item.status

            if (item.decisionComments.isNotBlank()) {
                tvComments.visibility = View.VISIBLE
                tvComments.text = "Comments: ${item.decisionComments} (by ${item.approverName})"
            } else {
                tvComments.visibility = View.GONE
            }

            if (item.supportingDocumentUrl.isNotBlank()) {
                btnViewAttachment.visibility = View.VISIBLE
                btnViewAttachment.setOnClickListener { onViewAttachment(item) }
            } else {
                btnViewAttachment.visibility = View.GONE
            }

            if (item.status.equals("Pending", ignoreCase = true) || item.status.equals("Approved", ignoreCase = true)) {
                btnCancel.visibility = View.VISIBLE
                btnCancel.setOnClickListener { onCancelClick(item) }
            } else {
                btnCancel.visibility = View.GONE
            }

            when (item.status.lowercase()) {
                "approved" -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
                    tvStatus.setTextColor(Color.parseColor("#2E7D32"))
                }
                "rejected" -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
                    tvStatus.setTextColor(Color.parseColor("#C62828"))
                }
                "cancelled" -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#ECEFF1"))
                    tvStatus.setTextColor(Color.parseColor("#455A64"))
                }
                else -> { // Pending
                    tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                    tvStatus.setTextColor(Color.parseColor("#EF6C00"))
                }
            }
        }
    }

    override fun getItemCount(): Int = leaveList.size
}
