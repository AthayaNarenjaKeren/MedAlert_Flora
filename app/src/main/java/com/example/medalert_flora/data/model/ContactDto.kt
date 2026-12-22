package com.example.medalert_flora.data.model

import com.google.gson.annotations.SerializedName

// Satu baris tabel "contacts" (data yang DITERIMA dari server)
data class ContactDto(
    val id: Long,
    val name: String,
    val phone: String,
    val relationship: String,
    @SerializedName("is_primary") val isPrimary: Boolean,
    @SerializedName("created_at") val createdAt: String? = null
)

// Data yang DIKIRIM saat menambah kontak (id dan created_at dibuat otomatis oleh server)
data class NewContactDto(
    val name: String,
    val phone: String,
    val relationship: String,
    @SerializedName("owner_phone") val ownerPhone: String,   // nomor HP akun pemilik kontak
    @SerializedName("is_primary") val isPrimary: Boolean = false
)

// Data yang DIKIRIM saat mengedit kontak (PATCH)
data class UpdateContactDto(
    val name: String,
    val phone: String,
    val relationship: String
)
