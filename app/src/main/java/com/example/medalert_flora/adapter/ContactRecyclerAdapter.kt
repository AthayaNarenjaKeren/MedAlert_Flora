package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.data.model.ContactDto

// RecyclerView.Adapter untuk daftar kontak yang datanya dari REST API
class ContactRecyclerAdapter(
    private val data: List<ContactDto>,
    private val onClick: (ContactDto) -> Unit,
    private val onLongClick: (ContactDto) -> Unit
) : RecyclerView.Adapter<ContactRecyclerAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.tvAvatar)
        val name: TextView = view.findViewById(R.id.tvName)
        val number: TextView = view.findViewById(R.id.tvNumber)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = data[position]
        holder.avatar.text = item.name.trim().firstOrNull()?.uppercase() ?: "?"
        holder.name.text = item.name
        holder.number.text = "${item.phone} · ${item.relationship}" + if (item.isPrimary) " · Utama" else ""

        holder.itemView.setOnClickListener { onClick(item) }
        holder.itemView.setOnLongClickListener {
            onLongClick(item)
            true
        }
    }

    override fun getItemCount(): Int = data.size
}
