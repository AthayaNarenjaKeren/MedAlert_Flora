package com.example.medalert_flora.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.medalert_flora.data.entity.SosHistoryEntity

// DAO: daftar operasi yang boleh dilakukan aplikasi pada tabel sos_history
@Dao
interface SosHistoryDao {

    // READ: semua riwayat, terbaru di atas
    @Query("SELECT * FROM sos_history ORDER BY createdAt DESC")
    suspend fun getAll(): List<SosHistoryEntity>

    // READ: riwayat berdasarkan status (untuk filter chip)
    @Query("SELECT * FROM sos_history WHERE status = :status ORDER BY createdAt DESC")
    suspend fun getByStatus(status: String): List<SosHistoryEntity>

    // CREATE
    @Insert
    suspend fun insert(item: SosHistoryEntity)

    // DELETE satu baris
    @Delete
    suspend fun delete(item: SosHistoryEntity)
}
