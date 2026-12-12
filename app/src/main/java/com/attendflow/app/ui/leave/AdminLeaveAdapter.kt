package com.attendflow.app.ui.leave

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.Leave
import com.attendflow.app.databinding.ItemAdminLeaveBinding

class AdminLeaveAdapter(
    private var list: List<Leave>,
    private val onApprove: (Leave) -> Unit,
    private val onReject: (Leave) -> Unit
) : RecyclerView.Adapter<AdminLeaveAdapter.AdminLeaveViewHolder>() {

    fun updateList(newList: List<Leave>) {
        list = newList
        notifyDataSetChanged()
    }

    inner class AdminLeaveViewHolder(val binding: ItemAdminLeaveBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminLeaveViewHolder {
        val binding = ItemAdminLeaveBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AdminLeaveViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AdminLeaveViewHolder, position: Int) {
        val item = list[position]
        with(holder.binding) {
            tvEmployeeName.text = item.employeeName.ifBlank { "Employee ID: ${item.uid}" }
            tvLeaveType.text = "Type: ${item.leaveType} (${item.durationDays} days)"
            tvDates.text = "From: ${item.startDate} To: ${item.endDate}"
            tvReason.text = "Reason: ${item.reason}"
            tvStatus.text = item.status

            if (item.status.equals("Pending", ignoreCase = true)) {
                layoutAdminActions.visibility = View.VISIBLE
                btnApprove.setOnClickListener { onApprove(item) }
                btnReject.setOnClickListener { onReject(item) }
            } else {
                layoutAdminActions.visibility = View.GONE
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
                else -> {
                    tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                    tvStatus.setTextColor(Color.parseColor("#EF6C00"))
                }
            }
        }
    }

    override fun getItemCount(): Int = list.size
}
