package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.model.EmergencyNumber

// RecyclerView.Adapter untuk daftar nomor darurat
class EmergencyNumberAdapter(
    private val items: List<EmergencyNumber>,
    private val onClick: (EmergencyNumber) -> Unit
) : RecyclerView.Adapter<EmergencyNumberAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvName)
        val desc: TextView = view.findViewById(R.id.tvDesc)
        val number: TextView = view.findViewById(R.id.tvNumber)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_emergency_number, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.name.text = item.name
        holder.desc.text = item.description
        holder.number.text = item.number
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
