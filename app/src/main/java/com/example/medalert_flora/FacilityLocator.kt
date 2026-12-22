package com.example.medalert_flora

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.medalert_flora.data.model.FacilityDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

// Mencari faskes TERDEKAT secara sungguhan:
// 1. Ambil lokasi GPS pengguna.
// 2. Ambil koordinat tiap faskes: dari kolom latitude/longitude di Supabase, atau jika kosong,
//    dicari otomatis dari nama + alamat memakai Geocoder Android (hasilnya disimpan di HP).
// 3. Hitung jarak dengan Location.distanceBetween, lalu urutkan dari yang paling dekat.
object FacilityLocator {

    // Satu faskes beserta koordinat dan jaraknya dari pengguna (null = belum diketahui)
    data class FacilityWithDistance(
        val facility: FacilityDto,
        val latitude: Double?,
        val longitude: Double?,
        val distanceKm: Double?
    )

    private const val PREF = "facility_geocode_cache"

    // Batas wilayah Kota Pekanbaru (perkiraan). Hasil Geocoder di luar kotak ini dianggap salah.
    private const val LAT_MIN = 0.35
    private const val LAT_MAX = 0.72
    private const val LNG_MIN = 101.30
    private const val LNG_MAX = 101.62

    // ---------- Lokasi pengguna ----------

    fun hasPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    // Lokasi terakhir (<= 10 menit) dipakai langsung; jika tidak ada, tunggu GPS maksimal 8 detik.
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(ctx: Context): Location? {
        if (!hasPermission(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        val last = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (e: Exception) { null } }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time <= 10 * 60 * 1000L) return last

        val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { p -> try { lm.isProviderEnabled(p) } catch (e: Exception) { false } }
            ?: return last

        val fresh = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Android 11 ke atas
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(ctx)) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } else {
                    // Android 10
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                }
            }
        }
        return fresh ?: last
    }

    // ---------- Koordinat faskes ----------

    // Koordinat dari Supabase jika ada; jika kosong, dicari dari nama + alamat (sekali, lalu disimpan)
    private suspend fun coordinatesOf(ctx: Context, f: FacilityDto): Pair<Double, Double>? {
        if (f.latitude != null && f.longitude != null) return f.latitude to f.longitude

        val prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val key = "${f.id}|${f.name}|${f.address}"   // berubah jika nama/alamat diubah -> dicari ulang
        prefs.getString(key, null)?.split(",")?.let { parts ->
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lng = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lng != null) return lat to lng
        }

        val found = geocode(ctx, "${f.name}, ${f.address}, Pekanbaru, Riau")
            ?: geocode(ctx, "${f.address}, Pekanbaru, Riau")      // cadangan: alamatnya saja
        if (found != null) prefs.edit().putString(key, "${found.first},${found.second}").apply()
        return found
    }

    @Suppress("DEPRECATION")
    private suspend fun geocode(ctx: Context, query: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            try {
                Geocoder(ctx, Locale("id", "ID")).getFromLocationName(query, 1)
                    ?.firstOrNull()
                    ?.let { it.latitude to it.longitude }
                    ?.takeIf { (lat, lng) -> lat in LAT_MIN..LAT_MAX && lng in LNG_MIN..LNG_MAX }
            } catch (e: Exception) {
                null   // offline atau layanan Geocoder tidak tersedia
            }
        }

    // ---------- Jarak + urutan ----------

    // Faskes diurutkan dari yang terdekat; yang jaraknya belum diketahui ditaruh di akhir
    suspend fun withDistances(ctx: Context, facilities: List<FacilityDto>, from: Location?): List<FacilityWithDistance> =
        facilities.map { f ->
            val coords = coordinatesOf(ctx, f)
            val km = if (from != null && coords != null) {
                val result = FloatArray(1)
                Location.distanceBetween(from.latitude, from.longitude, coords.first, coords.second, result)
                result[0] / 1000.0
            } else null
            FacilityWithDistance(f, coords?.first, coords?.second, km)
        }.sortedWith(compareBy<FacilityWithDistance> { it.distanceKm == null }.thenBy { it.distanceKm }.thenBy { it.facility.name })

    // 0.85 -> "850 m", 3.24 -> "3,2 km"
    fun formatDistance(km: Double): String =
        if (km < 1.0) "${(km * 1000).toInt()} m"
        else String.format(Locale("id", "ID"), "%.1f km", km)
}

// Buka aplikasi peta ke faskes: langsung ke koordinatnya jika ada (tidak mungkin salah cabang),
// jika tidak ada, cari berdasarkan nama + alamat.
fun Context.openRouteTo(name: String, address: String, latitude: Double?, longitude: Double?) {
    val uri = if (latitude != null && longitude != null) {
        Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(name)})")
    } else {
        Uri.parse("geo:0,0?q=" + Uri.encode("$name, $address"))
    }
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Aplikasi peta tidak ditemukan", Toast.LENGTH_SHORT).show()
    }
}
