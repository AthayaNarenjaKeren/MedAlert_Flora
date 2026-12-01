package com.example.medalert_flora.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Satu baris tabel "sos_history" = satu kejadian SOS (5 atribut)
@Entity(tableName = "sos_history")
data class SosHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,                                      // 1. kunci unik, otomatis
    val status: String,                                   // 2. "Terkirim" atau "Dibatalkan"
    val recipients: String,                               // 3. nama penerima, mis. "Ibu, Ayah, Kakak"
    val recipientCount: Int,                              // 4. jumlah penerima
    val createdAt: Long = System.currentTimeMillis()      // 5. waktu kejadian (milidetik)
)
