package com.example.medalert_flora.data.api

// Isi dengan data dari Supabase
object SupabaseConfig {
    // Integrations -> Data API -> API URL. WAJIB diakhiri /rest/v1/
    const val BASE_URL = "https://jcunfuphboukzbzxaxuf.supabase.co/rest/v1/"

    // Project Settings -> API Keys -> Publishable key (sb_publishable_...).
    // JANGAN memakai secret key atau service_role di aplikasi Android.
    const val API_KEY = "sb_publishable_SqpiBjzHJPEhUZDvwzRwHw_Bat_-mMH"

    // Nama schema yang dibuat di Supabase (bukan "public")
    const val SCHEMA = "mobile"
}
