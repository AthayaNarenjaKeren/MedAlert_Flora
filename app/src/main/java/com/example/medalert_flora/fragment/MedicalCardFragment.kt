package com.example.medalert_flora.fragment

import android.Manifest
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.activity.result.contract.ActivityResultContracts
import com.example.medalert_flora.AllergyPicker
import com.example.medalert_flora.LockScreenCard
import com.example.medalert_flora.R
import com.example.medalert_flora.databinding.DialogEditMedicalBinding
import com.example.medalert_flora.databinding.FragmentMedicalCardBinding
import com.example.medalert_flora.model.MedicalProfile
import com.example.medalert_flora.pill
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class MedicalCardFragment : Fragment(R.layout.fragment_medical_card) {

    private var _binding: FragmentMedicalCardBinding? = null
    private val binding get() = _binding!!

    // Izin notifikasi (Android 13+), diminta saat switch layar kunci dinyalakan
    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val b = _binding ?: return@registerForActivityResult
        if (granted) {
            enableLockScreen(true)
        } else {
            setSwitchSilently(false)
            Snackbar.make(b.root, "Izin notifikasi ditolak, kartu tidak bisa tampil di layar kunci", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMedicalCardBinding.bind(view)
        showProfile()

        binding.btnEdit.setOnClickListener { showEditDialog() }

        // Switch "Tampilkan di layar kunci": kartu medis tampil sebagai notifikasi publik.
        // isSaveEnabled = false: posisinya selalu dibaca dari pengaturan, bukan dipulihkan otomatis saat layar diputar
        binding.switchLock.isSaveEnabled = false
        binding.switchLock.isChecked =
            LockScreenCard.isEnabled(requireContext()) && LockScreenCard.canPost(requireContext())
        binding.switchLock.setOnCheckedChangeListener { _, checked ->
            if (ignoreSwitch) return@setOnCheckedChangeListener
            if (checked && LockScreenCard.needsPermission(requireContext())) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)   // hasilnya diatur di atas
            } else {
                enableLockScreen(checked)
            }
        }
    }

    // Mengubah switch dari kode tanpa memicu listener-nya (supaya pesan error tidak tertimpa)
    private var ignoreSwitch = false
    private fun setSwitchSilently(checked: Boolean) {
        val b = _binding ?: return
        ignoreSwitch = true
        b.switchLock.isChecked = checked
        ignoreSwitch = false
    }

    private fun enableLockScreen(enabled: Boolean) {
        val b = _binding ?: return
        val ctx = requireContext()
        // Notifikasi aplikasi dimatikan di Pengaturan HP: switch tidak bisa dinyalakan
        if (enabled && !LockScreenCard.canPost(ctx)) {
            setSwitchSilently(false)
            Snackbar.make(b.root, "Notifikasi MedAlert dimatikan di Pengaturan HP", Snackbar.LENGTH_LONG).show()
            return
        }
        LockScreenCard.setEnabled(ctx, enabled)
        val msg = if (enabled) "Kartu medis tampil di layar kunci" else "Kartu medis disembunyikan dari layar kunci"
        Snackbar.make(b.root, msg, Snackbar.LENGTH_SHORT).show()
    }

    // Tampilkan data dari SharedPreferences ke layar
    // (dulu bernama bind(), diganti supaya tidak tertukar dengan ViewBinding)
    private fun showProfile() {
        val b = _binding ?: return
        val p = MedicalProfile.load(requireContext())
        b.tvInitials.text = p.initials
        b.tvName.text = p.name.ifBlank { "Belum diisi" }
        b.tvAgeGender.text = "${p.ageText} · ${p.gender.ifBlank { "-" }}"
        b.tvBlood.text = p.blood.ifBlank { "-" }
        b.tvMeds.text = p.meds.ifBlank { "-" }
        b.tvBpjs.text = "BPJS Kesehatan · ${p.bpjsNumber.ifBlank { "-" }}"

        fillChips(b.chipAllergy, p.allergies, "#FDE7EA", "#E63946")
        fillChips(b.chipCondition, listOf(p.condition).filter { it.isNotBlank() }, "#E8EEF5", "#1B365D")
    }

    private fun fillChips(group: ChipGroup, items: List<String>, bg: String, fg: String) {
        group.removeAllViews()
        for (item in items) group.addView(requireContext().pill(item, bg, fg))
    }

    // Dialog form "Ubah Data"
    private fun showEditDialog() {
        val ctx = requireContext()
        val p = MedicalProfile.load(ctx)

        // Binding untuk layout dialog: inflate, karena view-nya belum ada
        val d = DialogEditMedicalBinding.inflate(layoutInflater)

        // "Belum tahu" disimpan sebagai string kosong, supaya tidak tertulis golongan darah yang salah
        val unknownBlood = "Belum tahu"
        val bloods = listOf(unknownBlood, "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
        d.spBlood.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, bloods)

        fun updateAllergyCount(n: Int) {
            d.tvAllergyCount.text = if (n == 0) "Tidak ada alergi dipilih" else "$n alergi dipilih"
        }

        // Alergi: pilihan cepat + alergi lain yang diketik sendiri
        lateinit var allergyPicker: AllergyPicker
        allergyPicker = AllergyPicker(d.chipAllergy, d.tilAllergyOther, d.etAllergyOther) {
            updateAllergyCount(allergyPicker.selected().size)
        }

        // Isi data awal
        d.etName.setText(p.name)
        d.etAge.setText(if (p.age > 0) p.age.toString() else "")
        d.rgGender.check(if (p.gender == "Laki-laki") R.id.rbMale else R.id.rbFemale)
        d.spBlood.setSelection(bloods.indexOf(p.blood).coerceAtLeast(0))
        allergyPicker.setSelected(p.allergies)
        d.etCondition.setText(p.condition)
        d.etMeds.setText(p.meds)
        d.etBpjs.setText(p.bpjsNumber)

        fun gender() = if (d.rgGender.checkedRadioButtonId == R.id.rbMale) "Laki-laki" else "Perempuan"

        // Pratinjau kartu berubah langsung
        fun updatePreview() {
            val name = d.etName.text.toString().trim().ifEmpty { "Nama" }
            d.pvInitials.text = name.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercase() }
            d.pvName.text = name
            val age = d.etAge.text.toString().ifEmpty { "-" }
            d.pvAgeGender.text = "$age tahun · ${gender()}"
            d.pvBlood.text = d.spBlood.selectedItem.toString().let { if (it == unknownBlood) "-" else it }
        }

        d.etName.doAfterTextChanged { d.tilName.error = null; updatePreview() }
        d.etAge.doAfterTextChanged { d.tilAge.error = null; updatePreview() }
        d.rgGender.setOnCheckedChangeListener { _, _ -> updatePreview() }
        d.spBlood.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updatePreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        updatePreview()
        updateAllergyCount(allergyPicker.selected().size)

        // Dialog putih dengan sudut membulat
        val bg = GradientDrawable()
        bg.cornerRadius = 24 * resources.displayMetrics.density
        bg.setColor(Color.WHITE)

        val dialog = MaterialAlertDialogBuilder(ctx, R.style.ThemeOverlay_MedAlert_Dialog)
            .setView(d.root)
            .setBackground(bg)
            .setPositiveButton("Simpan", null)   // klik diatur di bawah supaya bisa menahan dialog
            .setNegativeButton("Batal", null)
            .create()
        dialog.show()

        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)
            .setTextColor(ContextCompat.getColor(ctx, R.color.medalert_gray))

        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val name = d.etName.text.toString().trim()
            val age = d.etAge.text.toString().toIntOrNull()
            val bpjs = d.etBpjs.text.toString().trim()
            var ok = true
            if (name.isEmpty()) { d.tilName.error = "Nama wajib diisi"; ok = false }
            if (age == null || age !in 1..120) { d.tilAge.error = "Masukkan usia 1-120"; ok = false }
            if (bpjs.isNotEmpty() && bpjs.length != 13) { d.tilBpjs.error = "Nomor BPJS harus 13 digit"; ok = false }
            else d.tilBpjs.error = null
            if (!ok) return@setOnClickListener   // dialog tetap terbuka

            val updated = p.copy(
                name = name,
                age = age!!,
                gender = gender(),
                blood = d.spBlood.selectedItem.toString().let { if (it == unknownBlood) "" else it },
                allergies = allergyPicker.selected(),
                condition = d.etCondition.text.toString().trim(),
                meds = d.etMeds.text.toString().trim(),
                bpjsNumber = bpjs
            )
            MedicalProfile.save(ctx, updated)
            LockScreenCard.refresh(ctx)   // isi kartu di layar kunci ikut diperbarui
            dialog.dismiss()

            // Tampilan kartu bisa saja sudah ditutup (pindah tab) saat dialog masih terbuka
            val b = _binding ?: return@setOnClickListener
            showProfile()
            Snackbar.make(b.root, "Data medis diperbarui", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
