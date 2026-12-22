package com.example.medalert_flora.fragment

import android.Manifest
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.medalert_flora.FacilityLocator
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.HealthcareAdapter
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.databinding.FragmentNearbyHealthcareBinding
import com.example.medalert_flora.model.Healthcare
import kotlinx.coroutines.launch

// Faskes Terdekat: data dari tabel healthcare_facilities (REST API),
// lalu jaraknya dihitung dari lokasi GPS pengguna dan diurutkan dari yang terdekat.
class NearbyHealthcareFragment : Fragment(R.layout.fragment_nearby_healthcare) {

    private var _binding: FragmentNearbyHealthcareBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: HealthcareAdapter
    private var currentType: String? = null      // filter yang sedang dipilih (null = semua)

    // Izin lokasi: setelah dijawab, daftar dimuat ulang supaya jaraknya muncul
    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (_binding != null) loadFacilities(currentType)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentNearbyHealthcareBinding.bind(view)

        adapter = HealthcareAdapter(requireContext(), emptyList())
        binding.lvFaskes.adapter = adapter

        binding.btnBack.setOnClickListener {
            (activity as MainActivity).closeOverlay()
        }

        binding.chipFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentType = when (checkedIds.firstOrNull()) {
                R.id.chipRs -> "Rumah Sakit"
                R.id.chipKlinik -> "Klinik"
                R.id.chipApotek -> "Apotek"
                else -> null
            }
            loadFacilities(currentType)
        }

        loadFacilities(null)

        // Minta izin lokasi sekali; daftar tetap tampil (tanpa jarak) jika ditolak
        if (!FacilityLocator.hasPermission(requireContext())) {
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // GET .../healthcare_facilities?type=eq.<jenis>, lalu hitung jarak dari lokasi pengguna
    private fun loadFacilities(type: String?) {
        binding.tvCount.text = "Mencari fasilitas kesehatan terdekat..."
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val ctx = requireContext()
                val result = ApiClient.api.getFacilities(typeFilter = type?.let { "eq.$it" })
                val here = FacilityLocator.currentLocation(ctx)
                val sorted = FacilityLocator.withDistances(ctx, result, here)

                val list = sorted.map {
                    Healthcare(
                        name = it.facility.name,
                        type = it.facility.type,
                        distance = it.distanceKm?.let { km -> FacilityLocator.formatDistance(km) } ?: "-",
                        hours = it.facility.hours,
                        address = it.facility.address,
                        latitude = it.latitude,
                        longitude = it.longitude
                    )
                }
                adapter.updateData(list)
                binding.tvCount.text = when {
                    list.isEmpty() -> "Belum ada fasilitas kesehatan"
                    here == null -> "${list.size} fasilitas · izinkan lokasi untuk melihat jarak"
                    else -> "${list.size} fasilitas, diurutkan dari yang terdekat"
                }
            } catch (e: Exception) {
                binding.tvCount.text = "Gagal memuat data. Periksa internet dan kunci API."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
