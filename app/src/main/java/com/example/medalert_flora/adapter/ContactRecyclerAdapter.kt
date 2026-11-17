package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R

// RecyclerView.Adapter untuk daftar kontak. Data berbentuk teks "Nama - Nomor"
class ContactRecyclerAdapter(
    private val data: MutableList<String>,
    private val onClick: (String) -> Unit,
    private val onLongClick: (Int) -> Unit
) : RecyclerView.Adapter<ContactRecyclerAdapter.ViewHolder>() {

    // ViewHolder: menyimpan referensi komponen satu baris
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.tvAvatar)
        val name: TextView = view.findViewById(R.id.tvName)
        val number: TextView = view.findViewById(R.id.tvNumber)
    }

    // Membuat tampilan satu baris dari item_contact.xml
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ViewHolder(view)
    }

    // Mengisi data ke baris pada posisi tertentu
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val raw = data[position]
        val name = raw.substringBefore(" - ")
        val number = if (raw.contains(" - ")) raw.substringAfter(" - ") else ""

        holder.avatar.text = name.trim().firstOrNull()?.uppercase() ?: "?"
        holder.name.text = name
        holder.number.text = number.ifBlank { "-" }

        holder.itemView.setOnClickListener { onClick(raw) }
        holder.itemView.setOnLongClickListener {
            onLongClick(holder.bindingAdapterPosition)
            true
        }
    }

    override fun getItemCount(): Int = data.size
}
