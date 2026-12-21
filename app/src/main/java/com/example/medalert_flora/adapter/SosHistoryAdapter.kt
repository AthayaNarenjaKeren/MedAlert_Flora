package com.example.medalert_flora.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.data.entity.SosHistoryEntity
import com.example.medalert_flora.databinding.ItemSosHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// RecyclerView.Adapter untuk riwayat SOS yang berasal dari Room
class SosHistoryAdapter(
    private val items: List<SosHistoryEntity>,
    private val onDelete: (SosHistoryEntity) -> Unit
) : RecyclerView.Adapter<SosHistoryAdapter.ViewHolder>() {

    // ViewHolder cukup menyimpan binding satu baris (item_sos_history.xml)
    class ViewHolder(val binding: ItemSosHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSosHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding

        b.tvStatus.text = item.status
        // Pengiriman WA/SMS dicatat per kontak, jadi jumlah hanya ditampilkan jika lebih dari 1
        b.tvDetail.text =
            if (item.recipientCount > 1) "${item.recipients} (${item.recipientCount} kontak)"
            else item.recipients
        b.tvTime.text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id"))
            .format(Date(item.createdAt))

        // Tampilan ikon berbeda untuk tiap status
        if (item.status == "Terkirim") {
            b.imgStatus.setBackgroundResource(R.drawable.bg_blood_red)
            b.imgStatus.setImageResource(R.drawable.ic_check)
        } else {
            b.imgStatus.setBackgroundResource(R.drawable.bg_icon_navy_circle)
            b.imgStatus.setImageResource(R.drawable.ic_close)
        }

        b.btnDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}