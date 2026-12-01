package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.SosHistoryAdapter
import com.example.medalert_flora.data.AppDatabase
import com.example.medalert_flora.data.entity.SosHistoryEntity
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Riwayat SOS: data dibaca dari Room, difilter dengan ChipGroup, ditampilkan di RecyclerView
class HistoryFragment : Fragment(R.layout.fragment_history) {

    private lateinit var db: AppDatabase
    private lateinit var adapter: SosHistoryAdapter
    private lateinit var tvEmpty: TextView
    private val items = mutableListOf<SosHistoryEntity>()
    private var filterStatus: String? = null          // null = semua

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = AppDatabase.getInstance(requireContext())
        tvEmpty = view.findViewById(R.id.tvEmptyHistory)

        val rv = view.findViewById<RecyclerView>(R.id.rvHistory)
        adapter = SosHistoryAdapter(items) { item -> confirmDelete(view, item) }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        // Filter dengan ChipGroup
        view.findViewById<ChipGroup>(R.id.chipGroupHistory)
            .setOnCheckedStateChangeListener { _, checkedIds ->
                filterStatus = when (checkedIds.firstOrNull()) {
                    R.id.chipHSent -> "Terkirim"
                    R.id.chipHCancel -> "Dibatalkan"
                    else -> null
                }
                loadData()
            }
    }

    // Data dimuat ulang setiap layar tampil (mis. setelah SOS terkirim)
    override fun onResume() {
        super.onResume()
        loadData()
    }

    // READ dari Room lewat coroutine
    private fun loadData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val dao = db.sosHistoryDao()
            val result = filterStatus?.let { dao.getByStatus(it) } ?: dao.getAll()
            items.clear()
            items.addAll(result)
            adapter.notifyDataSetChanged()
            tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // DELETE dari Room setelah konfirmasi
    private fun confirmDelete(root: View, item: SosHistoryEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Riwayat")
            .setMessage("Yakin ingin menghapus catatan ${item.status.lowercase()} ini?")
            .setPositiveButton("Ya") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    db.sosHistoryDao().delete(item)
                    loadData()
                    Snackbar.make(root, "Riwayat dihapus", Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
