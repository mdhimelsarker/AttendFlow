package com.attendflow.app.ui.fieldwork

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.attendflow.app.data.model.FieldWork
import com.attendflow.app.databinding.ItemFieldWorkBinding

class FieldWorkAdapter(private var list: List<FieldWork>) :
    RecyclerView.Adapter<FieldWorkAdapter.FieldWorkViewHolder>() {

    fun updateList(newList: List<FieldWork>) {
        list = newList
        notifyDataSetChanged()
    }

    inner class FieldWorkViewHolder(val binding: ItemFieldWorkBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FieldWorkViewHolder {
        val binding = ItemFieldWorkBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FieldWorkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FieldWorkViewHolder, position: Int) {
        val item = list[position]
        with(holder.binding) {
            tvTaskDescription.text = item.taskDescription
            tvStartTime.text = "Start: ${item.startTime}"
            tvDuration.text = "Duration: ${item.duration}"
            tvStatus.text = item.status

            if (item.status.equals("Active", ignoreCase = true)) {
                tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
                tvStatus.setTextColor(Color.parseColor("#EF6C00"))
            } else {
                tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
                tvStatus.setTextColor(Color.parseColor("#2E7D32"))
            }
        }
    }

    override fun getItemCount(): Int = list.size
}
