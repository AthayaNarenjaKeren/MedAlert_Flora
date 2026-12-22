package com.example.medalert_flora

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.medalert_flora.data.AccountStore
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.model.MedicalProfile

// Kartu medis di layar kunci (mirip "Medical ID" di iPhone).
// Ditampilkan sebagai notifikasi tetap dengan visibilitas PUBLIC, sehingga penolong
// bisa membaca golongan darah, alergi, dan kontak darurat TANPA membuka kunci HP.
object LockScreenCard {

    private const val CHANNEL_ID = "medical_card"
    private const val NOTIF_ID = 2001
    private const val PREF = "medalert_pref"
    private const val KEY_ENABLED = "lock_screen"

    // ---------- Pengaturan (switch di tab Kartu) ----------

    fun isEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
        refresh(ctx)
    }

    // Android 13 ke atas wajib minta izin POST_NOTIFICATIONS
    fun needsPermission(ctx: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED

    // Izin ada DAN notifikasi aplikasi tidak dimatikan di Pengaturan HP
    fun canPost(ctx: Context): Boolean =
        !needsPermission(ctx) && NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    // ---------- Tampilkan / sembunyikan ----------

    // Dipanggil setiap ada perubahan (data medis, kontak, login/logout, switch)
    fun refresh(ctx: Context) {
        if (isEnabled(ctx) && AccountStore.isLoggedIn(ctx)) show(ctx) else hide(ctx)
    }

    fun hide(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(NOTIF_ID)
    }

    private fun show(ctx: Context) {
        if (!canPost(ctx)) return
        createChannel(ctx)

        val p = MedicalProfile.load(ctx)
        val contact = ContactSync.cached(ctx).let { list -> list.firstOrNull { it.isPrimary } ?: list.firstOrNull() }

        val name = titleCase(p.name).ifBlank { "Pemilik HP" }
        val blood = p.blood.ifBlank { "-" }
        val allergy = if (p.allergies.isEmpty()) "Tidak ada" else p.allergies.joinToString(", ")

        // Isi lengkap saat notifikasi dibuka (diperluas). Label ditebalkan supaya cepat dibaca penolong.
        val detail = SpannableStringBuilder()
        fun line(label: String, value: String) {
            val start = detail.length
            detail.append(label)
            detail.setSpan(StyleSpan(Typeface.BOLD), start, detail.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            detail.append(" ").append(value).append("\n")
        }
        line("Golongan darah:", blood)
        line("Alergi:", allergy)
        if (p.condition.isNotBlank()) line("Kondisi medis:", p.condition)
        if (p.meds.isNotBlank()) line("Obat rutin:", p.meds)
        if (contact != null) line("Kontak darurat:", "${titleCase(contact.name)} · ${contact.phone}")
        detail.append("Dalam keadaan darurat, hubungi 112 / 119.")

        // Ketuk notifikasi -> buka aplikasi
        val openApp = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, SplashActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_medalert_logo_mono)   // siluet perisai di status bar
            .setLargeIcon(logoBitmap(ctx))                      // logo berwarna di sisi kanan notifikasi
            .setColor(ContextCompat.getColor(ctx, R.color.medalert_red))
            .setContentTitle("Kartu Medis · $name")
            .setContentText("Gol. darah $blood · Alergi: $allergy")
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)   // isi tetap terbaca di layar kunci
            .setOngoing(true)                                        // tidak hilang saat "hapus semua"
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openApp)
            .build()

        try {
            NotificationManagerCompat.from(ctx).notify(NOTIF_ID, notification)
        } catch (e: SecurityException) {
            // Izin dicabut di tengah jalan: abaikan, switch akan meminta lagi
        }
    }

    // Logo perisai berwarna sebagai gambar persegi (notifikasi butuh Bitmap, bukan vector).
    // Logo diletakkan di tengah kanvas persegi supaya tidak gepeng saat ditampilkan.
    private fun logoBitmap(ctx: Context): Bitmap? {
        val logo = ContextCompat.getDrawable(ctx, R.drawable.ic_medalert_logo) ?: return null
        val size = (64 * ctx.resources.displayMetrics.density).toInt()
        val h = (size * 0.86).toInt()
        val w = h * logo.intrinsicWidth / logo.intrinsicHeight
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        logo.setBounds((size - w) / 2, (size - h) / 2, (size + w) / 2, (size + h) / 2)
        logo.draw(Canvas(bitmap))
        return bitmap
    }

    // "abay setiawan" -> "Abay Setiawan"
    private fun titleCase(text: String): String =
        text.trim().split(" ").filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    // Channel notifikasi (wajib sejak Android 8). Tanpa suara dan getar,
    // tetapi bukan "senyap" supaya tetap tampil di layar kunci.
    private fun createChannel(ctx: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Kartu Medis di Layar Kunci", NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Menampilkan info medis darurat untuk penolong"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}