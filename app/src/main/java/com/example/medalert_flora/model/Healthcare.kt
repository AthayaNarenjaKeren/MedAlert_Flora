package com.example.medalert_flora.model

// Satu baris di daftar Faskes Terdekat (sudah berisi jarak yang dihitung dari lokasi pengguna)
data class Healthcare(
    val name: String,
    val type: String,       // Rumah Sakit / Klinik / Apotek
    val distance: String,   // mis. "850 m" atau "3,2 km"; "-" jika lokasi belum diketahui
    val hours: String,
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)
