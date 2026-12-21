package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.EmergencyNumberAdapter
import com.example.medalert_flora.databinding.FragmentEmergencyNumberBinding
import com.example.medalert_flora.dial
import com.example.medalert_flora.model.emergencyNumbers

// Tab 2: daftar nomor darurat memakai RecyclerView
class EmergencyNumberFragment : Fragment(R.layout.fragment_emergency_number) {

    private var _binding: FragmentEmergencyNumberBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEmergencyNumberBinding.bind(view)

        binding.rvNumbers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNumbers.adapter = EmergencyNumberAdapter(emergencyNumbers) { item ->
            requireContext().dial(item.number)       // klik -> buka aplikasi telepon
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}