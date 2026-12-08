package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.data.entity.SosHistoryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// RecyclerView.Adapter untuk riwayat SOS yang berasal dari Room
class SosHistoryAdapter(
    private val items: List<SosHistoryEntity>,
    private val onDelete: (SosHistoryEntity) -> Unit
) : RecyclerView.Adapter<SosHistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.imgStatus)
        val status: TextView = view.findViewById(R.id.tvStatus)
        val detail: TextView = view.findViewById(R.id.tvDetail)
        val time: TextView = view.findViewById(R.id.tvTime)
        val delete: ImageView = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sos_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.status.text = item.status
        // Pengiriman WA/SMS dicatat per kontak, jadi jumlah hanya ditampilkan jika lebih dari 1
        holder.detail.text =
            if (item.recipientCount > 1) "${item.recipients} (${item.recipientCount} kontak)"
            else item.recipients
        holder.time.text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id"))
            .format(Date(item.createdAt))

        // Tampilan ikon berbeda untuk tiap status
        if (item.status == "Terkirim") {
            holder.icon.setBackgroundResource(R.drawable.bg_blood_red)
            holder.icon.setImageResource(R.drawable.ic_check)
        } else {
            holder.icon.setBackgroundResource(R.drawable.bg_icon_navy_circle)
            holder.icon.setImageResource(R.drawable.ic_close)
        }

        holder.delete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}
