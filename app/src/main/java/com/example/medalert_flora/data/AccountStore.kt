package com.example.medalert_flora.data

import android.content.Context
import com.example.medalert_flora.LoginActivity
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.RegisterActivity
import java.security.MessageDigest
import java.security.SecureRandom

// Menyimpan akun pengguna di SharedPreferences (di HP saja, tanpa server).
// Password TIDAK disimpan apa adanya, tetapi di-hash dengan SHA-256 + salt acak,
// sehingga isi password asli tidak bisa dibaca walaupun file preferensinya dibuka.
object AccountStore {

    private const val PREF = "medalert_pref"
    private const val KEY_REGISTERED = "acc_registered"
    private const val KEY_NAME = "acc_name"
    private const val KEY_PHONE = "acc_phone"
    private const val KEY_SALT = "acc_salt"
    private const val KEY_HASH = "acc_hash"
    private const val KEY_LOGIN = "isLogin"     // nama lama tetap dipakai (MainActivity -> Logout)

    private fun pref(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    // ---------- Nomor HP ----------

    // Menyeragamkan nomor: 0812-3456-7890 / +62 812... / 812...  ->  6281234567890
    fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62${digits.drop(1)}"
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    // Nomor HP Indonesia: diawali 628 dan totalnya 11–15 digit
    fun isValidPhone(phone: String): Boolean {
        val n = normalizePhone(phone)
        return n.startsWith("628") && n.length in 11..15
    }

    // ---------- Akun ----------

    fun isRegistered(ctx: Context): Boolean = pref(ctx).getBoolean(KEY_REGISTERED, false)

    fun isLoggedIn(ctx: Context): Boolean = pref(ctx).getBoolean(KEY_LOGIN, false)

    fun name(ctx: Context): String = pref(ctx).getString(KEY_NAME, "").orEmpty()

    // Nomor HP akun (format 628...), kosong jika belum daftar
    fun phone(ctx: Context): String = pref(ctx).getString(KEY_PHONE, "").orEmpty()

    // Filter Supabase untuk kolom owner_phone, mis. "eq.6281234567890"
    fun ownerFilter(ctx: Context): String = "eq.${phone(ctx)}"

    // Menyimpan akun baru (dipanggil sekali di akhir pendaftaran), lalu langsung login
    fun register(ctx: Context, name: String, phone: String, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        pref(ctx).edit()
            .putBoolean(KEY_REGISTERED, true)
            .putString(KEY_NAME, name)
            .putString(KEY_PHONE, normalizePhone(phone))
            .putString(KEY_SALT, salt)
            .putString(KEY_HASH, hash(salt, password))
            .putBoolean(KEY_LOGIN, true)
            .apply()
    }

    // true jika nomor HP dan password cocok dengan akun yang terdaftar
    fun checkLogin(ctx: Context, phone: String, password: String): Boolean {
        val p = pref(ctx)
        if (!isRegistered(ctx)) return false
        val savedPhone = p.getString(KEY_PHONE, null) ?: return false
        val salt = p.getString(KEY_SALT, null) ?: return false
        val savedHash = p.getString(KEY_HASH, null) ?: return false
        return normalizePhone(phone) == savedPhone && hash(salt, password) == savedHash
    }

    fun setLoggedIn(ctx: Context, loggedIn: Boolean) {
        pref(ctx).edit().putBoolean(KEY_LOGIN, loggedIn).apply()
    }

    // ---------- Tujuan setelah Splash / Tutorial ----------

    // Belum punya akun -> Daftar; sudah login -> Home; sudah punya akun tapi logout -> Login
    fun nextScreen(ctx: Context): Class<*> = when {
        !isRegistered(ctx) -> RegisterActivity::class.java
        isLoggedIn(ctx) -> MainActivity::class.java
        else -> LoginActivity::class.java
    }

    // ---------- Hash password ----------

    private fun hash(salt: String, password: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + password).toByteArray(Charsets.UTF_8))
            .toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
