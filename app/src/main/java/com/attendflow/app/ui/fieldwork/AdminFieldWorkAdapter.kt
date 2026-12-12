package com.attendflow.app.ui.fieldwork

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.UserLocation
import com.attendflow.app.databinding.ItemAdminFieldWorkBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminFieldWorkAdapter(private var list: List<UserLocation>) :
    RecyclerView.Adapter<AdminFieldWorkAdapter.AdminViewHolder>() {

    fun updateList(newList: List<UserLocation>) {
        list = newList
        notifyDataSetChanged()
    }

    inner class AdminViewHolder(val binding: ItemAdminFieldWorkBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminViewHolder {
        val binding = ItemAdminFieldWorkBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AdminViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AdminViewHolder, position: Int) {
        val item = list[position]
        with(holder.binding) {
            tvEmployeeName.text = item.employeeName.ifBlank { "Employee ID: ${item.uid}" }
            tvTrackingStatus.text = item.trackingStatus
            tvTaskInfo.text = "Active Field Work ID: ${item.activeFieldWorkId.ifBlank { "N/A" }}"
            tvLocationCoords.text = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", item.latitude, item.longitude)

            val timeStr = if (item.timestamp > 0) {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp))
            } else {
                "Unknown"
            }
            tvLastUpdate.text = "Last Update: $timeStr"

            if (item.trackingStatus.equals("Tracking Active", ignoreCase = true)) {
                tvTrackingStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                tvTrackingStatus.setTextColor(Color.parseColor("#EF6C00"))
            } else {
                tvTrackingStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
                tvTrackingStatus.setTextColor(Color.parseColor("#C62828"))
            }
        }
    }

    override fun getItemCount(): Int = list.size
}
