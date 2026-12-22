package com.example.medalert_flora.fragment

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.SosShare
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.data.model.ContactDto
import com.example.medalert_flora.FacilityLocator
import com.example.medalert_flora.databinding.FragmentEmergencyBinding
import com.example.medalert_flora.dial
import com.example.medalert_flora.model.MedicalProfile
import com.example.medalert_flora.openRouteTo
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Emergency Mode + FITUR TAMBAHAN: membagikan info darurat (profil medis + lokasi GPS)
// ke kontak darurat lewat WhatsApp, SMS, atau aplikasi lain.
class EmergencyModeFragment : Fragment(R.layout.fragment_emergency) {

    private var _binding: FragmentEmergencyBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val CHANNEL_WHATSAPP = 0
        private const val CHANNEL_SMS = 1
        private const val CHANNEL_OTHER = 2

        // Batas waktu menunggu GPS. Saat darurat, pesan lebih baik cepat terkirim.
        private const val LOCATION_TIMEOUT_MS = 10_000L

        // Lokasi terakhir yang umurnya <= 1 menit langsung dipakai tanpa menunggu GPS
        private const val QUICK_LOCATION_AGE_MS = 60 * 1000L

        // Lokasi terakhir yang umurnya > 2 menit dianggap terlalu lama
        private const val MAX_LOCATION_AGE_MS = 2 * 60 * 1000L

        private const val KEY_SENT_TO = "sent_to"
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    // Aksi yang dijalankan setelah dialog izin lokasi ditutup
    private var pendingAction: (() -> Unit)? = null

    // Untuk menghentikan pencarian GPS jika layar ditutup di tengah proses
    private var cancelLocationRequest: (() -> Unit)? = null

    // Kontak: diisi dari cache dulu (bisa offline), lalu diperbarui dari Supabase
    private var emergencyContacts = emptyList<ContactDto>()

    // Mencegah tombol ditekan berkali-kali saat lokasi sedang dicari
    private var isSending = false

    // Daftar penerima yang sudah dikirimi pada sesi darurat ini, mis. "Ibu (WhatsApp)"
    private val sentTo = mutableListOf<String>()

    private var selectedFacility: FacilityLocator.FacilityWithDistance? = null

    // Izin lokasi. Jika ditolak, pesan tetap bisa dibagikan tanpa lokasi.
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (isAdded) pendingAction?.invoke()
        pendingAction = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEmergencyBinding.bind(view)

        // Pulihkan daftar penerima jika layar baru diputar
        savedInstanceState?.getStringArrayList(KEY_SENT_TO)?.let {
            sentTo.clear()
            sentTo.addAll(it)
        }

        val p = MedicalProfile.load(requireContext())
        val time = SimpleDateFormat("HH:mm", Locale("id")).format(Date())

        // Status awal Emergency Mode
        binding.tvTime.text = "Mode darurat aktif pukul $time"
        updateSentStatus(null)

        // Informasi medis untuk penolong
        binding.tvBloodBadge.text = p.blood.ifBlank { "-" }
        binding.tvInfoName.text = p.name.ifBlank { "Belum diisi" }
        binding.tvInfoAllergy.text =
            if (p.allergies.isEmpty()) "-" else p.allergies.joinToString(", ")
        binding.tvInfoCondition.text = p.condition.ifBlank { "-" }
        binding.tvInfoMeds.text = p.meds.substringBefore(" (").ifBlank { "-" }
        binding.tvInfoBpjs.text = "BPJS ${p.bpjsNumber.ifBlank { "-" }}"

        // Memuat data
        loadEmergencyContacts()
        loadNearbyFacility()

        // Tombol telepon darurat
        binding.btnCall.setOnClickListener { requireContext().dial("112") }
        binding.btnAmbulance.setOnClickListener { requireContext().dial("119") }

        // Tombol rute fasilitas kesehatan
        binding.btnRoute.apply {
            isEnabled = false
            setOnClickListener {
                val facility = selectedFacility
                if (facility != null) {
                    // Rute ke koordinat faskes terdekat (cadangan: nama + alamat)
                    requireContext().openRouteTo(
                        facility.facility.name, facility.facility.address,
                        facility.latitude, facility.longitude
                    )
                } else {
                    toast("Data fasilitas kesehatan belum tersedia")
                }
            }
        }

        // FITUR TAMBAHAN: bagikan info darurat
        binding.btnShare.setOnClickListener { chooseContact() }

        // Akhiri mode darurat
        binding.btnEnd.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Akhiri Darurat")
                .setMessage("Apakah bantuan sudah datang?")
                .setPositiveButton("Ya") { _, _ ->
                    toast("Mode darurat diakhiri")
                    (activity as MainActivity).closeOverlay()
                }
                .setNegativeButton("Tidak", null)
                .show()
        }
    }

    // ==========================================
    // 1. KONTAK DARURAT (cache dulu, lalu Supabase)
    // ==========================================

    private fun loadEmergencyContacts() {
        // Langsung tersedia walaupun offline
        emergencyContacts = ContactSync.cached(requireContext())

        // Perbarui dari server di latar belakang. Jika gagal, tetap memakai cache.
        viewLifecycleOwner.lifecycleScope.launch {
            val fresh = ContactSync.refresh(requireContext())
            if (fresh != null) emergencyContacts = fresh
        }
    }

    // Memilih penerima. Item terakhir selalu "Aplikasi lain" supaya pesan tetap
    // bisa dibagikan walaupun daftar kontak kosong.
    private fun chooseContact() {
        if (isSending) {
            toast("Sedang menyiapkan pesan, tunggu sebentar...")
            return
        }

        val contacts = emergencyContacts
        val items = contacts.map { c ->
            val mark = if (sentTo.any { it.startsWith("${c.name} (") }) "  ✓" else ""
            "${c.name} - ${c.phone}$mark"
        } + "Aplikasi lain (pilih sendiri)"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(
                if (contacts.isEmpty()) "Belum ada kontak darurat tersimpan"
                else "Kirim info darurat ke siapa?"
            )
            .setItems(items.toTypedArray()) { _, which ->
                if (which < contacts.size) chooseChannel(contacts[which])
                else requestLocationThenSend(CHANNEL_OTHER, null)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ==========================================
    // 2. MEMILIH METODE PENGIRIMAN
    // ==========================================

    private fun chooseChannel(contact: ContactDto) {
        if (contact.phone.isBlank()) {
            toast("Nomor kontak belum diisi")
            return
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Kirim ke ${contact.name}")
            .setItems(arrayOf("WhatsApp (butuh internet)", "SMS (tanpa internet)")) { _, which ->
                requestLocationThenSend(
                    if (which == 0) CHANNEL_WHATSAPP else CHANNEL_SMS,
                    contact
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ==========================================
    // 3. MEMINTA IZIN LOKASI
    // ==========================================

    private fun requestLocationThenSend(channel: Int, contact: ContactDto?) {
        if (hasLocationPermission()) {
            collectAndSend(channel, contact)
        } else {
            pendingAction = { collectAndSend(channel, contact) }
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Memakai context yang boleh null: fungsi ini juga dipanggil dari callback GPS
    // yang bisa datang setelah layar ditutup (requireContext() akan crash).
    private fun hasLocationPermission(): Boolean {
        val ctx = context ?: return false
        val fine = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    // ==========================================
    // 4. MENGAMBIL LOKASI LALU MEMBUKA WA / SMS
    // ==========================================

    private fun collectAndSend(channel: Int, contact: ContactDto?) {
        isSending = true
        toast("Mengambil lokasi terkini...")

        getLocation { loc ->
            isSending = false
            if (!isAdded) return@getLocation
            val ctx = requireContext()

            val message = SosShare.buildMessage(
                MedicalProfile.load(ctx),
                loc?.latitude,
                loc?.longitude,
                loc?.takeIf { it.hasAccuracy() }?.accuracy
            )

            val opened = when (channel) {
                CHANNEL_WHATSAPP -> SosShare.sendWhatsApp(ctx, contact!!.phone, message)
                CHANNEL_SMS -> SosShare.sendSms(ctx, contact!!.phone, message)
                else -> SosShare.shareOther(ctx, message)
            }
            if (!opened) {
                updateSentStatus("Aplikasi pengiriman tidak dapat dibuka")
                return@getLocation
            }

            val channelName = when (channel) {
                CHANNEL_WHATSAPP -> "WhatsApp"
                CHANNEL_SMS -> "SMS"
                else -> "aplikasi lain"
            }
            val recipient = "${contact?.name ?: "Dibagikan"} ($channelName)"
            sentTo.add(recipient)

            // Catat ke Room. Status "Terkirim" = pesan sudah diserahkan ke WA/SMS.
            (activity as? MainActivity)?.saveHistory("Terkirim", recipient, 1)

            updateSentStatus(if (loc == null) "tanpa lokasi GPS" else null)
            toast(
                if (loc == null) "Lokasi tidak tersedia. Pesan disiapkan tanpa lokasi. Tekan Kirim."
                else "Pesan siap. Tekan tombol Kirim di $channelName."
            )
        }
    }

    // Menampilkan siapa saja yang sudah dikirimi info darurat
    private fun updateSentStatus(note: String?) {
        // _binding: fungsi ini juga dipanggil dari callback GPS yang bisa datang terlambat
        val tv = _binding?.tvLocationSent ?: return
        val base = if (sentTo.isEmpty()) "Belum ada info darurat yang dibagikan"
        else "Info dibagikan ke: ${sentTo.joinToString(", ")}"
        tv.text = if (note == null) base else "$base · $note"
    }

    // ==========================================
    // 5. FASILITAS KESEHATAN DARI SUPABASE
    // ==========================================

    private fun loadNearbyFacility() {
        val tvName = binding.tvNearName
        val tvDistance = binding.tvNearDistance
        val tvHours = binding.tvNearHours
        val btnRoute = binding.btnRoute

        tvName.text = "Memuat fasilitas kesehatan..."
        tvDistance.text = ""
        tvHours.text = ""
        btnRoute.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val ctx = requireContext()
                val all = ApiClient.api.getFacilities()
                // Faskes terdekat = urutan pertama setelah jarak dihitung dari GPS pengguna
                val here = FacilityLocator.currentLocation(ctx)
                val nearest = FacilityLocator.withDistances(ctx, all, here).firstOrNull()
                if (_binding == null) return@launch
                selectedFacility = nearest
                if (nearest != null) {
                    tvName.text = nearest.facility.name
                    tvDistance.text = nearest.distanceKm?.let { FacilityLocator.formatDistance(it) } ?: "Jarak belum diketahui"
                    tvHours.text = " · ${nearest.facility.hours}"
                    btnRoute.isEnabled = true
                } else {
                    tvName.text = "Belum ada fasilitas kesehatan"
                }
            } catch (e: Exception) {
                if (_binding == null) return@launch
                selectedFacility = null
                tvName.text = "Gagal memuat fasilitas kesehatan"
            }
        }
    }

    // ==========================================
    // 6. LOKASI: PROVIDER DAN VALIDASI
    // ==========================================

    private fun chooseProvider(lm: LocationManager): String? {
        val ctx = context ?: return null
        val fineGranted = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val providers = if (fineGranted) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        }
        return providers.firstOrNull { provider ->
            try { lm.isProviderEnabled(provider) } catch (e: Exception) { false }
        }
    }

    private fun locationAge(location: Location) = System.currentTimeMillis() - location.time

    private fun isFreshLocation(location: Location, maxAgeMs: Long = MAX_LOCATION_AGE_MS): Boolean {
        val age = locationAge(location)
        return age >= -30_000L &&
                age <= maxAgeMs &&
                location.latitude in -90.0..90.0 &&
                location.longitude in -180.0..180.0
    }

    // Lokasi terakhir yang tersimpan di HP dan masih cukup baru
    @SuppressLint("MissingPermission")
    private fun freshLastKnown(lm: LocationManager, maxAgeMs: Long = MAX_LOCATION_AGE_MS): Location? {
        if (!hasLocationPermission()) return null
        return listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            try { lm.getLastKnownLocation(provider) } catch (e: Exception) { null }
        }
            .filter { isFreshLocation(it, maxAgeMs) }
            .maxByOrNull { it.time }
    }

    // ==========================================
    // 7. MENGAMBIL LOKASI TERKINI
    // ==========================================

    @SuppressLint("MissingPermission")
    private fun getLocation(callback: (Location?) -> Unit) {
        val ctx = context
        if (ctx == null || !hasLocationPermission()) {
            callback(null)
            return
        }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // Jalur cepat: lokasi yang baru saja didapat (<= 1 menit) langsung dipakai
        freshLastKnown(lm, QUICK_LOCATION_AGE_MS)?.let {
            callback(it)
            return
        }

        val provider = chooseProvider(lm)
        if (provider == null) {
            // GPS dan jaringan mati: pakai lokasi terakhir (<= 2 menit) jika ada
            callback(freshLastKnown(lm))
            return
        }

        var completed = false

        // Dipanggil SEKALI saja: dari hasil GPS, timeout, atau error
        fun finish(location: Location?) {
            if (completed) return
            completed = true
            cancelLocationRequest = null
            mainHandler.removeCallbacksAndMessages(null)
            if (!isAdded) return     // layar sudah ditutup: jangan lanjut
            val result = location?.takeIf { isFreshLocation(it) } ?: freshLastKnown(lm)
            callback(result)
        }

        mainHandler.postDelayed({
            cancelLocationRequest?.invoke()
            finish(null)
        }, LOCATION_TIMEOUT_MS)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Android 11 ke atas
                val signal = CancellationSignal()
                cancelLocationRequest = { signal.cancel() }
                lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(ctx)) { location ->
                    finish(location)
                }
            } else {
                // Android 10
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        try { lm.removeUpdates(this) } catch (e: Exception) { }
                        finish(location)
                    }
                }
                cancelLocationRequest = {
                    try { lm.removeUpdates(listener) } catch (e: Exception) { }
                }
                lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            cancelLocationRequest?.invoke()
            finish(null)
        }
    }

    private fun toast(msg: String) {
        context?.let { Toast.makeText(it, msg, Toast.LENGTH_SHORT).show() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_SENT_TO, ArrayList(sentTo))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Hentikan pencarian GPS supaya tidak boros baterai dan tidak memanggil layar yang sudah hilang
        cancelLocationRequest?.invoke()
        cancelLocationRequest = null
        pendingAction = null
        isSending = false
        mainHandler.removeCallbacksAndMessages(null)
        selectedFacility = null
        _binding = null   // paling akhir: setelah GPS dan timer dihentikan
    }
}
