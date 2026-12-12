package com.attendflow.app.ui.attendance

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.Attendance
import com.attendflow.app.databinding.ItemAttendanceBinding

class AttendanceAdapter(
    private var attendanceList: List<Attendance>,
    private val onItemClick: (Attendance) -> Unit
) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    fun updateList(newList: List<Attendance>) {
        attendanceList = newList
        notifyDataSetChanged()
    }

    inner class AttendanceViewHolder(val binding: ItemAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val binding = ItemAttendanceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AttendanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val item = attendanceList[position]
        with(holder.binding) {
            tvDate.text = item.date
            tvCheckIn.text = "In: ${if (item.checkInTime.isBlank()) "--" else item.checkInTime}"
            tvCheckOut.text = "Out: ${if (item.checkOutTime.isBlank()) "--" else item.checkOutTime}"
            tvWorkingHours.text = "Working Hours: ${if (item.totalWorkingHours.isBlank()) "--" else item.totalWorkingHours}"
            tvStatus.text = item.status

            if (item.status.equals("Late", ignoreCase = true)) {
                tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                tvStatus.setTextColor(Color.parseColor("#EF6C00"))
            } else {
                tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
                tvStatus.setTextColor(Color.parseColor("#2E7D32"))
            }

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = attendanceList.size
}
