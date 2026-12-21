package com.example.medalert_flora

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

// Buka aplikasi telepon dengan nomor terisi (tidak butuh izin)
fun Context.dial(number: String) {
    try {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Aplikasi telepon tidak ditemukan", Toast.LENGTH_SHORT).show()
    }
}

// Buka aplikasi peta untuk mencari nama faskes
fun Context.openRoute(place: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Aplikasi peta tidak ditemukan", Toast.LENGTH_SHORT).show()
    }
}

fun Context.pill(text: String, bgHex: String, fgHex: String): TextView {
    val d = resources.displayMetrics.density
    val tv = TextView(this)
    tv.text = text
    tv.textSize = 13f
    tv.setTextColor(Color.parseColor(fgHex))
    val bg = GradientDrawable()
    bg.cornerRadius = 100 * d
    bg.setColor(Color.parseColor(bgHex))
    tv.background = bg
    tv.setPadding((14 * d).toInt(), (7 * d).toInt(), (14 * d).toInt(), (7 * d).toInt())
    return tv
}

// Memformat nomor HP otomatis per 4 digit saat diketik: 081293028492 -> 0812 9302 8492
fun EditText.formatPhone4444() {
    addTextChangedListener(object : TextWatcher {
        private var editing = false        // mencegah watcher memanggil dirinya sendiri
        private var removedSpaceAt = -1    // posisi spasi yang baru dihapus (tombol hapus)

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            // Jika yang dihapus hanya sebuah spasi, catat posisinya
            removedSpaceAt =
                if (!editing && count == 1 && after == 0 && s?.getOrNull(start) == ' ') start else -1
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

        override fun afterTextChanged(s: Editable?) {
            if (editing || s == null) return
            editing = true

            // Menghapus spasi = sekalian hapus angka sebelumnya (kalau tidak, spasinya muncul lagi)
            if (removedSpaceAt > 0 && removedSpaceAt <= s.length) {
                s.delete(removedSpaceAt - 1, removedSpaceAt)
            }
            removedSpaceAt = -1

            // Ingat ada berapa angka di kiri kursor, supaya kursor tidak lompat
            val cursor = selectionEnd.coerceIn(0, s.length)
            val digitsBeforeCursor = (0 until cursor).count { s[it].isDigit() }

            // Ambil angkanya saja, lalu beri spasi tiap 4 digit
            val formatted = s.filter { it.isDigit() }.chunked(4).joinToString(" ")
            if (formatted != s.toString()) s.replace(0, s.length, formatted)

            // Kembalikan kursor ke posisi yang sama (setelah angka ke-N)
            var pos = 0
            var seen = 0
            while (pos < s.length && seen < digitsBeforeCursor) {
                if (s[pos].isDigit()) seen++
                pos++
            }
            setSelection(pos.coerceAtMost(s.length))

            editing = false
        }
    })
}