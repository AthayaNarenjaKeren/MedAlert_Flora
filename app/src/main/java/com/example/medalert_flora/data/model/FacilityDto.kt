package com.example.medalert_flora.data.model

import com.google.gson.annotations.SerializedName

// Satu baris tabel "healthcare_facilities"
data class FacilityDto(
    val id: Long,
    val name: String,
    val type: String,
    val address: String,
    @SerializedName("distance_km") val distanceKm: Double,
    val hours: String
)
