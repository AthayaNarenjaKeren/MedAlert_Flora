package com.example.medalert_flora.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.medalert_flora.databinding.ItemHealthcareBinding
import com.example.medalert_flora.model.Healthcare
import com.example.medalert_flora.openRouteTo

// Custom adapter untuk ListView (BaseAdapter + ViewHolder pattern memakai ViewBinding)
class HealthcareAdapter(
    private val context: Context,
    private var items: List<Healthcare>
) : BaseAdapter() {

    override fun getCount() = items.size
    override fun getItem(position: Int) = items[position]
    override fun getItemId(position: Int) = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val binding: ItemHealthcareBinding
        if (convertView == null) {
            // Baris baru: buat tampilan dan binding, lalu simpan binding di tag
            binding = ItemHealthcareBinding.inflate(LayoutInflater.from(context), parent, false)
            binding.root.tag = binding
        } else {
            // Baris bekas (daur ulang): ambil lagi binding yang tersimpan di tag
            binding = convertView.tag as ItemHealthcareBinding
        }

        val item = items[position]
        binding.tvName.text = item.name
        binding.tvDistance.text = item.distance
        binding.tvHours.text = " · ${item.hours}"
        // Rute langsung ke koordinat faskes (jika ada), bukan sekadar mencari nama
        binding.btnRoute.setOnClickListener {
            context.openRouteTo(item.name, item.address, item.latitude, item.longitude)
        }
        return binding.root
    }

    fun updateData(newItems: List<Healthcare>) {
        items = newItems
        notifyDataSetChanged()
    }
}
