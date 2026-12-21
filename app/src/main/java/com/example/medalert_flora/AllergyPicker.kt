package com.example.medalert_flora

import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

// Pemilih alergi yang dipakai di halaman Daftar dan dialog "Ubah Data" (Kartu Medis).
// - Alergi umum tampil sebagai chip yang tinggal diketuk.
// - Alergi lain bisa diketik di kolom, lalu ditambahkan sebagai chip baru (bisa dihapus dengan ✕).
class AllergyPicker(
    private val group: ChipGroup,
    private val inputLayout: TextInputLayout,
    private val input: TextInputEditText,
    private val onChange: () -> Unit = {}      // dipanggil setiap pilihan berubah
) {

    companion object {
        // Daftar pilihan cepat. Tambah atau ubah di sini saja.
        val COMMON = listOf(
            "Penisilin", "Aspirin", "Ibuprofen",        // obat
            "Kacang", "Seafood", "Susu", "Telur",       // makanan
            "Debu", "Lateks"                            // lainnya
        )
    }

    init {
        // Tombol + di ujung kolom, atau tombol "Selesai" di keyboard
        inputLayout.setEndIconOnClickListener { addFromInput() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addFromInput()
                true
            } else false
        }
    }

    // Tampilkan semua chip; yang ada di [selected] langsung tercentang
    fun setSelected(selected: List<String>) {
        group.removeAllViews()
        COMMON.forEach { addChip(it, checked = it in selected, removable = false) }
        // Alergi tambahan (bukan dari daftar umum) tampil sebagai chip yang bisa dihapus
        selected.filter { it !in COMMON }.forEach { addChip(it, checked = true, removable = true) }
    }

    // Semua alergi yang sedang tercentang
    fun selected(): List<String> =
        (0 until group.childCount)
            .map { group.getChildAt(it) }
            .filterIsInstance<Chip>()
            .filter { it.isChecked }
            .map { it.text.toString() }

    private fun addFromInput() {
        // Koma dibuang karena daftar alergi disimpan sebagai teks dipisah koma
        val text = input.text.toString().replace(",", " ").trim()
            .replaceFirstChar { it.uppercase() }
            .take(30)

        if (text.isEmpty()) {
            inputLayout.error = "Tulis nama alerginya dulu"
            return
        }
        inputLayout.error = null

        // Sudah ada (tidak peduli huruf besar/kecil)? Cukup centang chip-nya
        val existing = (0 until group.childCount)
            .map { group.getChildAt(it) }
            .filterIsInstance<Chip>()
            .firstOrNull { it.text.toString().equals(text, ignoreCase = true) }

        if (existing != null) existing.isChecked = true
        else addChip(text, checked = true, removable = true)

        input.text = null
        onChange()
    }

    private fun addChip(text: String, checked: Boolean, removable: Boolean) {
        val chip = LayoutInflater.from(group.context)
            .inflate(R.layout.item_allergy_chip, group, false) as Chip
        chip.text = text
        chip.isChecked = checked
        chip.isSaveEnabled = false   // chip dibuat dari kode, isinya dipulihkan oleh setSelected()
        chip.setOnCheckedChangeListener { _, _ -> onChange() }
        if (removable) {
            chip.isCloseIconVisible = true
            chip.setOnCloseIconClickListener {
                group.removeView(chip)
                onChange()
            }
        }
        group.addView(chip)
    }
}
