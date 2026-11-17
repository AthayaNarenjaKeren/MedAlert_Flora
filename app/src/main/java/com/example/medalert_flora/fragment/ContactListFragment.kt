package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.ContactRecyclerAdapter
import com.example.medalert_flora.dial
import com.example.medalert_flora.model.DummyData
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

// Tab 1: daftar kontak keluarga memakai RecyclerView
class ContactListFragment : Fragment(R.layout.fragment_contact_list) {

    private lateinit var adapter: ContactRecyclerAdapter
    private lateinit var tvSubtitle: TextView
    private lateinit var tvEmpty: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<RecyclerView>(R.id.rvContacts)
        val fab = view.findViewById<FloatingActionButton>(R.id.fabAdd)
        tvSubtitle = view.findViewById(R.id.tvSubtitle)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        adapter = ContactRecyclerAdapter(
            DummyData.contacts,
            onClick = { raw ->                       // klik -> telepon
                val number = raw.substringAfter(" - ", "").filter { it.isDigit() || it == '+' }
                if (number.isEmpty()) Snackbar.make(view, "Nomor belum diisi", Snackbar.LENGTH_SHORT).show()
                else requireContext().dial(number)
            },
            onLongClick = { position -> confirmDelete(view, position) }   // tekan lama -> hapus
        )

        // LayoutManager mengatur susunan baris (vertikal)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        refreshInfo()

        fab.setOnClickListener { showAddDialog(view) }
    }

    private fun refreshInfo() {
        tvSubtitle.text = "${DummyData.contacts.size} kontak akan dihubungi saat SOS"
        tvEmpty.visibility = if (DummyData.contacts.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmDelete(root: View, position: Int) {
        if (position < 0) return
        val item = DummyData.contacts[position]
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus kontak?")
            .setMessage(item)
            .setPositiveButton("Hapus") { _, _ ->
                DummyData.contacts.removeAt(position)
                adapter.notifyItemRemoved(position)
                refreshInfo()
                Snackbar.make(root, "Kontak dihapus", Snackbar.LENGTH_LONG)
                    .setAction("Batalkan") {
                        DummyData.contacts.add(position, item)
                        adapter.notifyItemInserted(position)
                        refreshInfo()
                    }.show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAddDialog(root: View) {
        val v = layoutInflater.inflate(R.layout.dialog_add_contact, null)
        val etName = v.findViewById<TextInputEditText>(R.id.etContactName)
        val etPhone = v.findViewById<TextInputEditText>(R.id.etContactPhone)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah Kontak Darurat")
            .setView(v)
            .setPositiveButton("Simpan") { _, _ ->
                val name = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                if (name.isEmpty() || phone.isEmpty()) {
                    Snackbar.make(root, "Nama dan nomor HP wajib diisi", Snackbar.LENGTH_SHORT).show()
                } else {
                    DummyData.contacts.add("$name - $phone")
                    adapter.notifyItemInserted(DummyData.contacts.size - 1)
                    refreshInfo()
                    Snackbar.make(root, "Kontak ditambahkan", Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
