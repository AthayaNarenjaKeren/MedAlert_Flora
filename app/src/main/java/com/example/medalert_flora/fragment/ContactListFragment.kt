package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.ContactRecyclerAdapter
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.data.model.NewContactDto
import com.example.medalert_flora.data.model.UpdateContactDto
import com.example.medalert_flora.databinding.DialogAddContactBinding
import com.example.medalert_flora.databinding.FragmentContactListBinding
import com.example.medalert_flora.dial
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Tab 1: kontak darurat. Data dibaca (GET), ditambah (POST), diedit (PATCH), dan dihapus (DELETE)
// lewat REST API Supabase
class ContactListFragment : Fragment(R.layout.fragment_contact_list) {

    private var _binding: FragmentContactListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ContactRecyclerAdapter
    private val contacts = mutableListOf<ContactDto>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentContactListBinding.bind(view)

        adapter = ContactRecyclerAdapter(
            contacts,
            onClick = { item ->
                val number = item.phone.filter { it.isDigit() || it == '+' }
                if (number.isEmpty()) snack("Nomor belum diisi")
                else requireContext().dial(number)
            },
            onLongClick = { item -> showOptions(item) }
        )
        binding.rvContacts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvContacts.adapter = adapter

        binding.fabAdd.setOnClickListener { showContactDialog(null) }

        loadContacts()
    }

    // GET: ambil semua kontak dari server
    private fun loadContacts() {
        binding.tvSubtitle.text = "Memuat data..."
        viewLifecycleOwner.lifecycleScope.launch {
            val result = ContactSync.refresh(requireContext())
            if (result == null) {
                binding.tvSubtitle.text = "Gagal memuat data"
                snack("Tidak bisa terhubung ke server. Cek internet, URL, dan kunci API.", Snackbar.LENGTH_LONG)
                return@launch
            }
            contacts.clear()
            contacts.addAll(result)
            adapter.notifyDataSetChanged()
            refreshInfo()
        }
    }

    private fun refreshInfo() {
        binding.tvSubtitle.text = "${contacts.size} kontak akan dihubungi saat SOS"
        binding.tvEmpty.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
    }

    // Snackbar singkat. Tidak tampil apa-apa jika tampilan sudah ditutup.
    private fun snack(msg: String, length: Int = Snackbar.LENGTH_SHORT) {
        val b = _binding ?: return
        Snackbar.make(b.root, msg, length).show()
    }

    // Tekan lama: pilih Edit atau Hapus
    private fun showOptions(item: ContactDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(item.name)
            .setItems(arrayOf("Edit", "Hapus")) { _, which ->
                if (which == 0) showContactDialog(item) else confirmDelete(item)
            }
            .show()
    }

    // DELETE: hapus satu kontak berdasarkan id
    private fun confirmDelete(item: ContactDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus kontak?")
            .setMessage("${item.name} - ${item.phone}")
            .setPositiveButton("Hapus") { _, _ ->
                if (_binding == null) return@setPositiveButton   // tampilan sudah ditutup
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = ApiClient.api.deleteContact("eq.${item.id}")
                        if (response.isSuccessful) {
                            loadContacts()
                            Snackbar.make(binding.root, "Kontak dihapus", Snackbar.LENGTH_LONG)
                                .setAction("Batalkan") { restore(item) }
                                .show()
                        } else {
                            snack("Gagal menghapus (kode ${response.code()})", Snackbar.LENGTH_LONG)
                        }
                    } catch (e: Exception) {
                        snack("Gagal terhubung ke server", Snackbar.LENGTH_LONG)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // POST ulang kontak yang baru dihapus (tombol Batalkan)
    private fun restore(item: ContactDto) {
        if (_binding == null) return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                ApiClient.api.addContact(
                    NewContactDto(item.name, item.phone, item.relationship, item.isPrimary)
                )
                loadContacts()
            } catch (e: Exception) {
                snack("Gagal mengembalikan kontak")
            }
        }
    }

    // Dialog tambah (existing == null) atau edit (existing != null)
    private fun showContactDialog(existing: ContactDto?) {
        // Binding untuk layout dialog: pakai inflate, karena view-nya belum ada
        val dialogBinding = DialogAddContactBinding.inflate(layoutInflater)

        if (existing != null) {
            dialogBinding.etContactName.setText(existing.name)
            dialogBinding.etContactPhone.setText(existing.phone)
            dialogBinding.etContactRelation.setText(existing.relationship)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Tambah Kontak Darurat" else "Edit Kontak")
            .setView(dialogBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val name = dialogBinding.etContactName.text.toString().trim()
                val phone = dialogBinding.etContactPhone.text.toString().trim()
                val relation = dialogBinding.etContactRelation.text.toString().trim().ifEmpty { "Keluarga" }
                if (name.isEmpty() || phone.isEmpty()) {
                    snack("Nama dan nomor HP wajib diisi")
                    return@setPositiveButton
                }
                if (_binding == null) return@setPositiveButton   // tampilan sudah ditutup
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
                        loadContacts()
                        snack(if (existing == null) "Kontak ditambahkan" else "Kontak diperbarui")
                    } catch (e: Exception) {
                        snack("Gagal menyimpan kontak", Snackbar.LENGTH_LONG)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}