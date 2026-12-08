package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.ContactRecyclerAdapter
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.data.model.NewContactDto
import com.example.medalert_flora.data.model.UpdateContactDto
import com.example.medalert_flora.dial
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

// Tab 1: kontak darurat. Data dibaca (GET), ditambah (POST), diedit (PATCH), dan dihapus (DELETE)
// lewat REST API Supabase
class ContactListFragment : Fragment(R.layout.fragment_contact_list) {

    private lateinit var adapter: ContactRecyclerAdapter
    private lateinit var tvSubtitle: TextView
    private lateinit var tvEmpty: TextView
    private val contacts = mutableListOf<ContactDto>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<RecyclerView>(R.id.rvContacts)
        val fab = view.findViewById<FloatingActionButton>(R.id.fabAdd)
        tvSubtitle = view.findViewById(R.id.tvSubtitle)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        adapter = ContactRecyclerAdapter(
            contacts,
            onClick = { item ->
                val number = item.phone.filter { it.isDigit() || it == '+' }
                if (number.isEmpty()) Snackbar.make(view, "Nomor belum diisi", Snackbar.LENGTH_SHORT).show()
                else requireContext().dial(number)
            },
            onLongClick = { item -> showOptions(view, item) }
        )
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        fab.setOnClickListener { showContactDialog(view, null) }

        loadContacts(view)
    }

    // GET: ambil semua kontak dari server
    private fun loadContacts(root: View) {
        tvSubtitle.text = "Memuat data..."
        viewLifecycleOwner.lifecycleScope.launch {
            val result = ContactSync.refresh(requireContext())
            if (result == null) {
                tvSubtitle.text = "Gagal memuat data"
                Snackbar.make(root, "Tidak bisa terhubung ke server. Cek internet, URL, dan kunci API.", Snackbar.LENGTH_LONG).show()
                return@launch
            }
            contacts.clear()
            contacts.addAll(result)
            adapter.notifyDataSetChanged()
            refreshInfo()
        }
    }

    private fun refreshInfo() {
        tvSubtitle.text = "${contacts.size} kontak akan dihubungi saat SOS"
        tvEmpty.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
    }

    // Tekan lama: pilih Edit atau Hapus
    private fun showOptions(root: View, item: ContactDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(item.name)
            .setItems(arrayOf("Edit", "Hapus")) { _, which ->
                if (which == 0) showContactDialog(root, item) else confirmDelete(root, item)
            }
            .show()
    }

    // DELETE: hapus satu kontak berdasarkan id
    private fun confirmDelete(root: View, item: ContactDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus kontak?")
            .setMessage("${item.name} - ${item.phone}")
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = ApiClient.api.deleteContact("eq.${item.id}")
                        if (response.isSuccessful) {
                            loadContacts(root)
                            Snackbar.make(root, "Kontak dihapus", Snackbar.LENGTH_LONG)
                                .setAction("Batalkan") { restore(root, item) }
                                .show()
                        } else {
                            Snackbar.make(root, "Gagal menghapus (kode ${response.code()})", Snackbar.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Snackbar.make(root, "Gagal terhubung ke server", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // POST ulang kontak yang baru dihapus (tombol Batalkan)
    private fun restore(root: View, item: ContactDto) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                ApiClient.api.addContact(
                    NewContactDto(item.name, item.phone, item.relationship, item.isPrimary)
                )
                loadContacts(root)
            } catch (e: Exception) {
                Snackbar.make(root, "Gagal mengembalikan kontak", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    // Dialog tambah (existing == null) atau edit (existing != null)
    private fun showContactDialog(root: View, existing: ContactDto?) {
        val v = layoutInflater.inflate(R.layout.dialog_add_contact, null)
        val etName = v.findViewById<TextInputEditText>(R.id.etContactName)
        val etPhone = v.findViewById<TextInputEditText>(R.id.etContactPhone)
        val etRelation = v.findViewById<TextInputEditText>(R.id.etContactRelation)

        if (existing != null) {
            etName.setText(existing.name)
            etPhone.setText(existing.phone)
            etRelation.setText(existing.relationship)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Tambah Kontak Darurat" else "Edit Kontak")
            .setView(v)
            .setPositiveButton("Simpan") { _, _ ->
                val name = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val relation = etRelation.text.toString().trim().ifEmpty { "Keluarga" }
                if (name.isEmpty() || phone.isEmpty()) {
                    Snackbar.make(root, "Nama dan nomor HP wajib diisi", Snackbar.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        if (existing == null) {
                            // POST: tambah baris baru
                            ApiClient.api.addContact(NewContactDto(name, phone, relation))
                        } else {
                            // PATCH: ubah baris dengan id tertentu
                            ApiClient.api.updateContact(
                                "eq.${existing.id}", UpdateContactDto(name, phone, relation)
                            )
                        }
                        loadContacts(root)
                        Snackbar.make(
                            root,
                            if (existing == null) "Kontak ditambahkan" else "Kontak diperbarui",
                            Snackbar.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Snackbar.make(root, "Gagal menyimpan kontak", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
