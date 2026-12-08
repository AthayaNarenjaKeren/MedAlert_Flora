package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.dial
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.model.MedicalProfile

class HomeFragment : Fragment(R.layout.fragment_home) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val main = activity as MainActivity
        val profile = MedicalProfile.load(requireContext())

        view.findViewById<TextView>(R.id.tvGreeting).text =
            if (profile.name.isBlank()) "Halo!" else "Halo, ${profile.firstName}"
        view.findViewById<TextView>(R.id.tvAvatar).text = profile.initials
        updateStatus()

        // SOS -> layar Konfirmasi SOS (hitung mundur)
        view.findViewById<TextView>(R.id.tvSos).setOnClickListener { main.startSos() }

        // Menu GridLayout
        view.findViewById<View>(R.id.cardCall).setOnClickListener { requireContext().dial("112") }
        view.findViewById<View>(R.id.cardAmbulance).setOnClickListener { requireContext().dial("119") }
        view.findViewById<View>(R.id.cardFaskes).setOnClickListener { main.openFaskes() }
        view.findViewById<View>(R.id.cardPolice).setOnClickListener { requireContext().dial("110") }
        view.findViewById<View>(R.id.cardFire).setOnClickListener { requireContext().dial("113") }
        view.findViewById<View>(R.id.cardTips).setOnClickListener { main.openTips() }
    }

    // Status kelengkapan data: dipanggil juga oleh MainActivity setelah kontak tersinkron
    fun updateStatus() {
        val root = view ?: return
        val ctx = context ?: return
        val profile = MedicalProfile.load(ctx)
        val medical = if (profile.isComplete) "Data medis lengkap" else "Data medis belum diisi"
        val contactCount = ContactSync.cached(ctx).size
        root.findViewById<TextView>(R.id.tvStatus).text =
            "$medical  ·  $contactCount kontak darurat"
    }
}
