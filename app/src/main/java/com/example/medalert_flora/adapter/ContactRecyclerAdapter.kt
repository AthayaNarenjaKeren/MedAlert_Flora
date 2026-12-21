package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.databinding.ItemContactBinding

// RecyclerView.Adapter untuk daftar kontak yang datanya dari REST API
class ContactRecyclerAdapter(
    private val data: List<ContactDto>,
    private val onClick: (ContactDto) -> Unit,
    private val onLongClick: (ContactDto) -> Unit
) : RecyclerView.Adapter<ContactRecyclerAdapter.ViewHolder>() {

    // ViewHolder cukup menyimpan binding satu baris (item_contact.xml)
    class ViewHolder(val binding: ItemContactBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemContactBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = data[position]
        holder.binding.tvAvatar.text = item.name.trim().firstOrNull()?.uppercase() ?: "?"
        holder.binding.tvName.text = item.name
        holder.binding.tvNumber.text =
            "${item.phone} · ${item.relationship}" + if (item.isPrimary) " · Utama" else ""

        holder.itemView.setOnClickListener { onClick(item) }
        holder.itemView.setOnLongClickListener {
            onLongClick(item)
            true
        }
    }

    override fun getItemCount(): Int = data.size
}