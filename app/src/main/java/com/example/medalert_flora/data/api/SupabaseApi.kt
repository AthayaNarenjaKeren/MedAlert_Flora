package com.example.medalert_flora.data.api

import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.data.model.FacilityDto
import com.example.medalert_flora.data.model.NewContactDto
import com.example.medalert_flora.data.model.UpdateContactDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

// Daftar endpoint REST API Supabase (PostgREST). Alamat dasar: SupabaseConfig.BASE_URL
interface SupabaseApi {

    // GET    .../contacts?owner_phone=eq.62812...&select=*&order=created_at.asc
    // ownerFilter diisi "eq.<nomor HP pemilik>" supaya hanya kontak milik akun ini yang diambil
    @GET("contacts")
    suspend fun getContacts(
        @Query("owner_phone") ownerFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.asc"
    ): List<ContactDto>

    // POST   .../contacts   (body JSON). Prefer: return=representation -> server mengembalikan baris baru
    @Headers("Prefer: return=representation")
    @POST("contacts")
    suspend fun addContact(@Body body: NewContactDto): List<ContactDto>

    // PATCH  .../contacts?id=eq.5&owner_phone=eq.62812...   (hanya bisa mengubah kontak milik sendiri)
    @Headers("Prefer: return=representation")
    @PATCH("contacts")
    suspend fun updateContact(
        @Query("id") idFilter: String,
        @Query("owner_phone") ownerFilter: String,
        @Body body: UpdateContactDto
    ): List<ContactDto>

    // DELETE .../contacts?id=eq.5&owner_phone=eq.62812...   (hanya bisa menghapus kontak milik sendiri)
    @DELETE("contacts")
    suspend fun deleteContact(
        @Query("id") idFilter: String,
        @Query("owner_phone") ownerFilter: String
    ): Response<Unit>

    // GET    .../healthcare_facilities?select=*&type=eq.Klinik&order=distance_km.asc
    @GET("healthcare_facilities")
    suspend fun getFacilities(
        @Query("select") select: String = "*",
        @Query("type") typeFilter: String? = null,      // null = tanpa filter
        @Query("order") order: String = "distance_km.asc"
    ): List<FacilityDto>
}
