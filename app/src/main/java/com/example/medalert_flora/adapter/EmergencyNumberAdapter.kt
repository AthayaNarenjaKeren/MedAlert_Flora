package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.databinding.ItemEmergencyNumberBinding
import com.example.medalert_flora.model.EmergencyNumber

// RecyclerView.Adapter untuk daftar nomor darurat
class EmergencyNumberAdapter(
    private val items: List<EmergencyNumber>,
    private val onClick: (EmergencyNumber) -> Unit
) : RecyclerView.Adapter<EmergencyNumberAdapter.ViewHolder>() {

    // ViewHolder cukup menyimpan binding satu baris (item_emergency_number.xml)
    class ViewHolder(val binding: ItemEmergencyNumberBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEmergencyNumberBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvName.text = item.name
        holder.binding.tvDesc.text = item.description
        holder.binding.tvNumber.text = item.number
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}