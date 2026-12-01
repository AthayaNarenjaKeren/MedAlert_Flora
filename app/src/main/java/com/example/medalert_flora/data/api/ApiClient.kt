package com.example.medalert_flora.data.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Membuat objek Retrofit satu kali dan memasang header di setiap permintaan
object ApiClient {

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request()
            val builder = request.newBuilder()
                .addHeader("apikey", SupabaseConfig.API_KEY)

            // Schema selain "public" harus disebut lewat header profile:
            // GET memakai Accept-Profile, POST/PATCH/DELETE memakai Content-Profile
            if (request.method == "GET") {
                builder.addHeader("Accept-Profile", SupabaseConfig.SCHEMA)
            } else {
                builder.addHeader("Content-Profile", SupabaseConfig.SCHEMA)
            }

            // Kunci lama (anon) berupa JWT dan juga dikirim sebagai Bearer
            if (SupabaseConfig.API_KEY.startsWith("eyJ")) {
                builder.addHeader("Authorization", "Bearer ${SupabaseConfig.API_KEY}")
            }
            chain.proceed(builder.build())
        }
        .build()

    val api: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())   // JSON <-> data class
            .build()
            .create(SupabaseApi::class.java)
    }
}
