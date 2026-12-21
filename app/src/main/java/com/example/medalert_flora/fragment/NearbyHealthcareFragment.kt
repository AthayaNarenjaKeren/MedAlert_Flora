package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.HealthcareAdapter
import com.example.medalert_flora.data.api.ApiClient
import com.example.medalert_flora.databinding.FragmentNearbyHealthcareBinding
import com.example.medalert_flora.model.Healthcare
import kotlinx.coroutines.launch
import java.util.Locale

// Faskes Terdekat: data dari tabel healthcare_facilities lewat REST API, filter dilakukan di server
class NearbyHealthcareFragment : Fragment(R.layout.fragment_nearby_healthcare) {

    private var _binding: FragmentNearbyHealthcareBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: HealthcareAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentNearbyHealthcareBinding.bind(view)

        adapter = HealthcareAdapter(requireContext(), emptyList())
        binding.lvFaskes.adapter = adapter

        binding.btnBack.setOnClickListener {
            (activity as MainActivity).closeOverlay()
        }

        binding.chipFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            val type = when (checkedIds.firstOrNull()) {
                R.id.chipRs -> "Rumah Sakit"
                R.id.chipKlinik -> "Klinik"
                R.id.chipApotek -> "Apotek"
                else -> null
            }
            loadFacilities(type)
        }

        loadFacilities(null)
    }

    // GET .../healthcare_facilities?type=eq.<jenis>
    private fun loadFacilities(type: String?) {
        binding.tvCount.text = "Memuat data..."
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = ApiClient.api.getFacilities(typeFilter = type?.let { "eq.$it" })
                val list = result.map {
                    Healthcare(
                        name = it.name,
                        type = it.type,
                        distance = String.format(Locale("id", "ID"), "%.1f km", it.distanceKm),
                        hours = it.hours
                    )
                }
                adapter.updateData(list)
                binding.tvCount.text = "${list.size} fasilitas kesehatan di sekitar kamu"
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