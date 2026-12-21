package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.databinding.FragmentHomeBinding
import com.example.medalert_flora.dial
import com.example.medalert_flora.model.MedicalProfile

class HomeFragment : Fragment(R.layout.fragment_home) {

    // ViewBinding: kelas FragmentHomeBinding dibuat otomatis dari fragment_home.xml.
    // _binding boleh null karena view fragment bisa dihancurkan (mis. saat pindah tab)
    // sementara objek fragment-nya masih hidup.
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeBinding.bind(view)

        val main = activity as MainActivity
        val profile = MedicalProfile.load(requireContext())

        binding.tvGreeting.text =
            if (profile.name.isBlank()) "Halo!" else "Halo, ${profile.firstName}"
        binding.tvAvatar.text = profile.initials
        updateStatus()

        // SOS -> layar Konfirmasi SOS (hitung mundur)
        binding.tvSos.setOnClickListener { main.startSos() }

        // Menu GridLayout
        binding.cardCall.setOnClickListener { requireContext().dial("112") }
        binding.cardAmbulance.setOnClickListener { requireContext().dial("119") }
        binding.cardFaskes.setOnClickListener { main.openFaskes() }
        binding.cardPolice.setOnClickListener { requireContext().dial("110") }
        binding.cardFire.setOnClickListener { requireContext().dial("113") }
        binding.cardTips.setOnClickListener { main.openTips() }
    }

    // Status kelengkapan data: dipanggil juga oleh MainActivity setelah kontak tersinkron.
    // Memakai _binding (bukan binding) karena fungsi ini bisa dipanggil saat view sudah tidak ada.
    fun updateStatus() {
        val b = _binding ?: return
        val ctx = context ?: return
        val profile = MedicalProfile.load(ctx)
        val medical = if (profile.isComplete) "Data medis lengkap" else "Data medis belum diisi"
        val contactCount = ContactSync.cached(ctx).size
        b.tvStatus.text = "$medical  ·  $contactCount kontak darurat"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null   // lepaskan view lama supaya tidak tertahan di memori
    }
}