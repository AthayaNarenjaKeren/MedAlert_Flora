package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.EmergencyNumberAdapter
import com.example.medalert_flora.dial
import com.example.medalert_flora.model.emergencyNumbers

// Tab 2: daftar nomor darurat memakai RecyclerView
class EmergencyNumberFragment : Fragment(R.layout.fragment_emergency_number) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<RecyclerView>(R.id.rvNumbers)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = EmergencyNumberAdapter(emergencyNumbers) { item ->
            requireContext().dial(item.number)       // klik -> buka aplikasi telepon
        }
    }
}
