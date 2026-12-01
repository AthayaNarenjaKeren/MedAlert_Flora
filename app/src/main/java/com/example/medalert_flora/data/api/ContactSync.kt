package com.example.medalert_flora.data.api

import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.model.DummyData

// Mengambil kontak dari server, lalu menyalinnya ke DummyData.contacts
// supaya layar lain (Home, Konfirmasi SOS, Emergency Mode) ikut memakai data terbaru.
object ContactSync {
    suspend fun refresh(): List<ContactDto>? {
        return try {
            val list = ApiClient.api.getContacts()
            DummyData.contacts.clear()
            DummyData.contacts.addAll(list.map { "${it.name} - ${it.phone}" })
            list
        } catch (e: Exception) {
            null      // gagal (offline, kunci salah, dll.): tetap pakai data yang ada
        }
    }
}
