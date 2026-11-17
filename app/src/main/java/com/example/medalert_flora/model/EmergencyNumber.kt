package com.example.medalert_flora.model

// Data satu nomor darurat
data class EmergencyNumber(
    val name: String,
    val number: String,
    val description: String
)

// Daftar nomor darurat (cek kembali nomornya sebelum dipakai)
val emergencyNumbers = listOf(
    EmergencyNumber("Darurat Umum", "112", "Layanan darurat terpadu"),
    EmergencyNumber("Ambulans", "119", "Panggilan ambulans dan gawat darurat medis"),
    EmergencyNumber("Polisi", "110", "Kecelakaan, kriminalitas, dan keamanan"),
    EmergencyNumber("Pemadam Kebakaran", "113", "Kebakaran dan penyelamatan"),
    EmergencyNumber("Basarnas", "115", "Pencarian dan pertolongan (SAR)")
)
