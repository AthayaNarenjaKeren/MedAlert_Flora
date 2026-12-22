package com.example.medalert_flora.data.api

import android.content.Context
import com.example.medalert_flora.data.AccountStore
import com.example.medalert_flora.data.model.ContactDto
import com.google.gson.Gson

// Mengambil kontak dari server, lalu menyimpan salinannya (cache) di SharedPreferences.
// Cache dipakai layar Home, Konfirmasi SOS, dan Emergency Mode, sehingga
// info darurat tetap bisa dikirim lewat SMS walaupun internet sedang mati.
object ContactSync {

    private const val PREF = "medalert_pref"
    private const val KEY_CACHE = "contacts_cache"
    private val gson = Gson()

    // Kontak terakhir yang berhasil diambil dari server (kosong jika belum pernah sinkron)
    fun cached(context: Context): List<ContactDto> {
        val json = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY_CACHE, null) ?: return emptyList()
        return try {
            gson.fromJson(json, Array<ContactDto>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Ambil kontak MILIK AKUN INI dari server lalu perbarui cache.
    // null = gagal (offline, kunci salah, dll.)
    suspend fun refresh(context: Context): List<ContactDto>? {
        val appContext = context.applicationContext
        if (AccountStore.phone(appContext).isBlank()) return emptyList()   // belum punya akun
        return try {
            val list = ApiClient.api.getContacts(ownerFilter = AccountStore.ownerFilter(appContext))
            appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putString(KEY_CACHE, gson.toJson(list))
                .apply()
            list
        } catch (e: Exception) {
            null
        }
    }

    // Hapus cache (dipakai saat akun baru dibuat, supaya kontak akun lama tidak ikut tampil)
    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY_CACHE).apply()
    }
}
