package com.example.medalert_flora.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.medalert_flora.data.dao.SosHistoryDao
import com.example.medalert_flora.data.entity.SosHistoryEntity

// Menyatukan Entity dan DAO dalam satu database SQLite bernama "medalert_db"
@Database(
    entities = [SosHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sosHistoryDao(): SosHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Singleton: database hanya dibuat satu kali
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medalert_db"
                ).build().also { INSTANCE = it }
            }
    }
}
