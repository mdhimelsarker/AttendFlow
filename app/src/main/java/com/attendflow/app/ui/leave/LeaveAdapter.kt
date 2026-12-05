package com.attendflow.app.ui.leave

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.Leave
import com.attendflow.app.databinding.ItemLeaveBinding

class LeaveAdapter(private var leaveList: List<Leave>) :
    RecyclerView.Adapter<LeaveAdapter.LeaveViewHolder>() {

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
            tvLeaveType.text = item.leaveType
            tvDates.text = "From: ${item.startDate} To: ${item.endDate}"
            tvReason.text = "Reason: ${item.reason}"
            tvAppliedAt.text = "Applied on: ${item.appliedAt}"
            tvStatus.text = item.status

            when (item.status.lowercase()) {
                "approved" -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
                    tvStatus.setTextColor(Color.parseColor("#2E7D32"))
                }
                "rejected" -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
                    tvStatus.setTextColor(Color.parseColor("#C62828"))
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
