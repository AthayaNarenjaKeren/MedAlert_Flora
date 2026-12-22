package com.example.medalert_flora

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.medalert_flora.data.AccountStore
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.data.model.NewContactDto
import com.example.medalert_flora.databinding.ActivityRegisterBinding
import com.example.medalert_flora.model.MedicalProfile
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Pendaftaran akun pertama kali, 3 langkah:
// 0 = Akun (nama, no HP, password), 1 = Data medis, 2 = Kontak darurat pertama.
// Akun BARU disimpan di langkah terakhir, supaya pendaftaran yang berhenti di tengah
// tidak meninggalkan akun setengah jadi.
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    private var step = 0
    private lateinit var allergyPicker: AllergyPicker
    private val unknownBlood = "Belum tahu"
    private val bloods = listOf(unknownBlood, "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.spBlood.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, bloods)

        // Alergi: pilihan cepat + bisa mengetik alergi lain
        allergyPicker = AllergyPicker(binding.chipAllergy, binding.tilAllergyOther, binding.etAllergyOther)
        allergyPicker.setSelected(savedInstanceState?.getStringArrayList(KEY_ALLERGIES) ?: emptyList())

        // Nomor HP otomatis terformat per 4 digit
        binding.etRegPhone.formatPhone4444()
        binding.etContactPhone.formatPhone4444()

        binding.btnNext.setOnClickListener { onNext() }
        binding.btnBack.setOnClickListener { goToStep(step - 1) }
        binding.tvSkipContact.setOnClickListener { finishRegistration() }

        // Link ke Login hanya muncul jika di HP ini sudah ada akun
        if (AccountStore.isRegistered(this)) {
            binding.tvToLogin.visibility = View.VISIBLE
            binding.tvToLogin.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            // Aplikasi ini menyimpan satu akun per HP: daftar ulang = mengganti akun lama
            if (savedInstanceState == null) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Sudah ada akun")
                    .setMessage("Di HP ini sudah ada akun MedAlert. Jika kamu daftar lagi, akun lama akan diganti.")
                    .setPositiveButton("Daftar ulang", null)
                    .setNegativeButton("Ke Login") { _, _ ->
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }
                    .show()
            }
        }

        // Tombol Back HP: mundur satu langkah dulu, baru keluar di langkah pertama
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (step > 0) {
                    goToStep(step - 1)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        // Pulihkan langkah setelah layar diputar (isi kolom dipulihkan otomatis oleh Android)
        goToStep(savedInstanceState?.getInt(KEY_STEP) ?: 0)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_STEP, step)
        outState.putStringArrayList(KEY_ALLERGIES, ArrayList(allergyPicker.selected()))
    }

    // ---------- Pindah langkah ----------

    private fun goToStep(target: Int) {
        step = target.coerceIn(0, 2)
        binding.stepAccount.visibility = if (step == 0) View.VISIBLE else View.GONE
        binding.stepMedical.visibility = if (step == 1) View.VISIBLE else View.GONE
        binding.stepContact.visibility = if (step == 2) View.VISIBLE else View.GONE

        updateStepper()
        binding.btnBack.visibility = if (step > 0) View.VISIBLE else View.GONE
        binding.btnNext.text = if (step == 2) "Selesai" else "Lanjut"
        binding.scrollRegister.scrollTo(0, 0)
    }

    // Mewarnai penanda langkah di header:
    // sudah lewat = hijau + centang, sedang aktif = merah, belum = transparan
    private fun updateStepper() {
        val circles = listOf(binding.tvStep1, binding.tvStep2, binding.tvStep3)
        val labels = listOf(binding.tvStep1Label, binding.tvStep2Label, binding.tvStep3Label)
        val lines = listOf(binding.lineStep1, binding.lineStep2)

        val done = ContextCompat.getColor(this, R.color.medalert_green)
        val active = ContextCompat.getColor(this, R.color.medalert_red)
        val todo = Color.parseColor("#4DFFFFFF")

        circles.forEachIndexed { i, circle ->
            val color = when {
                i < step -> done
                i == step -> active
                else -> todo
            }
            circle.backgroundTintList = ColorStateList.valueOf(color)
            circle.text = if (i < step) "✓" else "${i + 1}"
            labels[i].setTextColor(if (i <= step) Color.WHITE else Color.parseColor("#99C9D3E3"))
        }
        lines.forEachIndexed { i, line ->
            line.setBackgroundColor(if (i < step) done else todo)
        }
    }

    private fun onNext() {
        when (step) {
            0 -> if (validateAccount()) goToStep(1)
            1 -> if (validateMedical()) goToStep(2)
            else -> if (validateContact()) saveContactThenFinish()
        }
    }

    // ---------- Validasi tiap langkah ----------

    private fun validateAccount(): Boolean {
        val name = binding.etRegName.text.toString().trim()
        val phone = binding.etRegPhone.text.toString().trim()
        val password = binding.etRegPassword.text.toString()
        val confirm = binding.etRegConfirm.text.toString()
        var ok = true

        binding.tilRegName.error =
            if (name.length < 3) "Nama minimal 3 huruf".also { ok = false } else null
        binding.tilRegPhone.error =
            if (!AccountStore.isValidPhone(phone)) "Nomor HP tidak valid".also { ok = false } else null
        binding.tilRegPassword.error =
            if (password.length < 6) "Password minimal 6 karakter".also { ok = false } else null
        binding.tilRegConfirm.error =
            if (confirm != password) "Password tidak sama".also { ok = false } else null

        return ok
    }

    private fun validateMedical(): Boolean {
        val age = binding.etAge.text.toString().toIntOrNull()
        val bpjs = binding.etBpjs.text.toString().trim()
        val genderChosen = binding.rgGender.checkedRadioButtonId != View.NO_ID
        var ok = true

        binding.tilAge.error =
            if (age == null || age !in 1..120) "Masukkan usia 1-120".also { ok = false } else null
        binding.tvGenderError.visibility = if (genderChosen) View.GONE else View.VISIBLE
        if (!genderChosen) ok = false
        binding.tilBpjs.error =
            if (bpjs.isNotEmpty() && bpjs.length != 13) "Nomor BPJS harus 13 digit".also { ok = false } else null

        return ok
    }

    private fun validateContact(): Boolean {
        val name = binding.etContactName.text.toString().trim()
        val phone = binding.etContactPhone.text.toString().trim()
        val myPhone = binding.etRegPhone.text.toString().trim()
        var ok = true

        binding.tilContactName.error =
            if (name.isEmpty()) "Nama kontak wajib diisi".also { ok = false } else null
        binding.tilContactPhone.error = when {
            !AccountStore.isValidPhone(phone) -> "Nomor HP tidak valid".also { ok = false }
            AccountStore.normalizePhone(phone) == AccountStore.normalizePhone(myPhone) ->
                "Tidak boleh sama dengan nomor kamu sendiri".also { ok = false }
            else -> null
        }
        return ok
    }

    // ---------- Simpan ----------

    // POST kontak pertama ke Supabase. Jika gagal (offline), tawarkan untuk dilewati.
    private fun saveContactThenFinish() {
        val contact = NewContactDto(
            name = binding.etContactName.text.toString().trim(),
            phone = binding.etContactPhone.text.toString().trim(),
            relationship = binding.etContactRelation.text.toString().trim().ifEmpty { "Keluarga" },
            ownerPhone = AccountStore.normalizePhone(binding.etRegPhone.text.toString()),
            isPrimary = true
        )
        setLoading(true)
        lifecycleScope.launch {
            try {
                ApiClient.api.addContact(contact)
                finishRegistration()   // cache kontak diambil ulang otomatis oleh MainActivity
            } catch (e: Exception) {
                setLoading(false)
                MaterialAlertDialogBuilder(this@RegisterActivity)
                    .setTitle("Kontak belum tersimpan")
                    .setMessage("Tidak bisa terhubung ke server. Coba lagi, atau lewati dulu dan tambahkan kontak nanti di tab Kontak.")
                    .setPositiveButton("Coba lagi") { _, _ -> saveContactThenFinish() }
                    .setNegativeButton("Lewati") { _, _ -> finishRegistration() }
                    .show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnNext.isEnabled = !loading
        binding.btnBack.isEnabled = !loading
        binding.btnNext.text = if (loading) "Menyimpan..." else "Selesai"
    }

    // Simpan akun + data medis, lalu langsung masuk ke Home
    private fun finishRegistration() {
        val name = binding.etRegName.text.toString().trim()

        MedicalProfile.save(
            this,
            MedicalProfile(
                name = name,
                age = binding.etAge.text.toString().toIntOrNull() ?: 0,
                gender = if (binding.rgGender.checkedRadioButtonId == binding.rbMale.id) "Laki-laki" else "Perempuan",
                blood = binding.spBlood.selectedItem.toString().let { if (it == unknownBlood) "" else it },
                allergies = allergyPicker.selected(),
                condition = binding.etCondition.text.toString().trim(),
                meds = binding.etMeds.text.toString().trim(),
                bpjsNumber = binding.etBpjs.text.toString().trim()
            )
        )
        ContactSync.clear(this)   // buang cache kontak milik akun sebelumnya (jika ada)
        AccountStore.register(
            this,
            name = name,
            phone = binding.etRegPhone.text.toString().trim(),
            password = binding.etRegPassword.text.toString()
        )

        Toast.makeText(this, "Selamat datang, ${name.split(" ").first()}!", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }

    companion object {
        private const val KEY_STEP = "register_step"
        private const val KEY_ALLERGIES = "register_allergies"
    }
}
