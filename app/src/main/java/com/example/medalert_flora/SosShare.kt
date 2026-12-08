package com.example.medalert_flora

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.medalert_flora.model.MedicalProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SosShare {

    // Membuat pesan darurat berdasarkan profil medis dan lokasi pengguna.
    // accuracyMeters (opsional) = perkiraan ketelitian GPS dalam meter.
    fun buildMessage(
        p: MedicalProfile,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float? = null
    ): String {

        // Waktu pembuatan pesan
        val time = SimpleDateFormat(
            "dd MMM yyyy, HH:mm",
            Locale("id", "ID")
        ).format(Date())

        // Memvalidasi koordinat lokasi
        val validLocation =
            latitude != null &&
                    longitude != null &&
                    latitude.isFinite() &&
                    longitude.isFinite() &&
                    latitude in -90.0..90.0 &&
                    longitude in -180.0..180.0

        // Membuat tautan Google Maps
        val locationText = if (validLocation) {
            val accuracy = accuracyMeters
                ?.takeIf { it > 0f }
                ?.let { "\n(perkiraan ketelitian ±${it.toInt()} m)" }
                .orEmpty()
            "https://maps.google.com/?q=$latitude,$longitude$accuracy"
        } else {
            "Lokasi GPS tidak tersedia. Segera telepon saya untuk menanyakan lokasi."
        }

        // Data yang kosong ditulis "-" supaya penerima tahu memang belum diisi
        val allergy = if (p.allergies.isEmpty()) "-" else p.allergies.joinToString(", ")

        val medicalInfo = if (p.isComplete) {
            """
            INFORMASI MEDIS
            Nama: ${p.name}
            Usia: ${if (p.age > 0) "${p.age} tahun" else "-"}
            Golongan darah: ${p.blood.ifBlank { "-" }}
            Alergi: $allergy
            Kondisi medis: ${p.condition.ifBlank { "-" }}
            Obat rutin: ${p.meds.ifBlank { "-" }}
            No. BPJS: ${p.bpjsNumber.ifBlank { "-" }}
            """.trimIndent()
        } else {
            "INFORMASI MEDIS\nBelum diisi oleh pengguna."
        }

        // Menyusun isi pesan
        return listOf(
            "🚨 DARURAT - MedAlert",
            "Saya membutuhkan bantuan segera.",
            medicalInfo,
            "LOKASI SAYA\n$locationText",
            "Waktu: $time",
            "Mohon segera hubungi saya atau telepon 112 / 119."
        ).joinToString("\n\n")
    }

    // Mengubah nomor telepon Indonesia menjadi format internasional (untuk wa.me)
    // Contoh: 0812-3456-7890 / +62 812 3456 7890 / 812 3456 7890  ->  6281234567890
    fun toInternational(phone: String): String {
        val digits = phone.filter { it.isDigit() }

        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62${digits.drop(1)}"
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    // Membuka WhatsApp dengan pesan yang sudah disiapkan
    // true berarti aplikasi berhasil dibuka, bukan pesan terkirim
    fun sendWhatsApp(
        context: Context,
        phone: String,
        message: String
    ): Boolean {

        val internationalPhone = toInternational(phone)

        if (internationalPhone.isBlank()) {
            Toast.makeText(
                context,
                "Nomor WhatsApp tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        val uri = Uri.parse(
            "https://wa.me/$internationalPhone?text=${Uri.encode(message)}"
        )

        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri)
            )
            true

        } catch (e: Exception) {
            Toast.makeText(
                context,
                "WhatsApp atau browser tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    // Membuka aplikasi SMS dengan pesan yang sudah disiapkan
    // true berarti aplikasi SMS berhasil dibuka, bukan SMS terkirim
    fun sendSms(
        context: Context,
        phone: String,
        message: String
    ): Boolean {

        val cleanPhone = phone.filter {
            it.isDigit() || it == '+'
        }

        if (cleanPhone.isBlank()) {
            Toast.makeText(
                context,
                "Nomor telepon tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        val intent = Intent(
            Intent.ACTION_SENDTO,
            Uri.parse("smsto:$cleanPhone")
        ).apply {
            putExtra("sms_body", message)
        }

        return try {
            context.startActivity(intent)
            true

        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Aplikasi SMS tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    // Membuka menu berbagi bawaan Android
    fun shareOther(
        context: Context,
        message: String
    ): Boolean {

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }

        return try {
            context.startActivity(
                Intent.createChooser(
                    intent,
                    "Kirim info darurat lewat"
                )
            )
            true

        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Aplikasi berbagi tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }
}
