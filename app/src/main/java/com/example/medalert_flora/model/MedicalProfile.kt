package com.example.medalert_flora.model

import android.content.Context

// Data kartu medis, disimpan di SharedPreferences "medalert_pref".
// Nilai awal sengaja KOSONG: jangan sampai pesan darurat berisi data contoh
// (nama, alergi, golongan darah) yang bukan milik pengguna.
data class MedicalProfile(
    val name: String,
    val age: Int,                 // 0 = belum diisi
    val gender: String,
    val blood: String,
    val allergies: List<String>,
    val condition: String,
    val meds: String,
    val bpjsNumber: String
) {
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }

    val firstName: String
        get() = name.trim().split(" ").first()

    // Minimal nama sudah diisi (golongan darah boleh "belum tahu")
    val isComplete: Boolean
        get() = name.isNotBlank()

    val ageText: String
        get() = if (age > 0) "$age tahun" else "Usia -"

    companion object {
        private const val PREF = "medalert_pref"

        fun load(context: Context): MedicalProfile {
            val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val allergies = p.getString("mp_allergies", "").orEmpty()
            return MedicalProfile(
                name = p.getString("mp_name", "").orEmpty(),
                age = p.getInt("mp_age", 0),
                gender = p.getString("mp_gender", "").orEmpty(),
                blood = p.getString("mp_blood", "").orEmpty(),
                allergies = if (allergies.isBlank()) emptyList() else allergies.split(","),
                condition = p.getString("mp_condition", "").orEmpty(),
                meds = p.getString("mp_meds", "").orEmpty(),
                bpjsNumber = p.getString("mp_bpjs", "").orEmpty()
            )
        }

        fun save(context: Context, m: MedicalProfile) {
            context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putString("mp_name", m.name)
                .putInt("mp_age", m.age)
                .putString("mp_gender", m.gender)
                .putString("mp_blood", m.blood)
                .putString("mp_allergies", m.allergies.joinToString(","))
                .putString("mp_condition", m.condition)
                .putString("mp_meds", m.meds)
                .putString("mp_bpjs", m.bpjsNumber)
                .apply()
        }
    }
}
