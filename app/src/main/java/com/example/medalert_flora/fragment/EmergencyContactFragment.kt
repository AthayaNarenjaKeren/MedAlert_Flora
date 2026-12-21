package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.ContactPagerAdapter
import com.example.medalert_flora.databinding.FragmentEmergencyContactBinding
import com.google.android.material.tabs.TabLayoutMediator

// Tab Kontak: TabLayout + ViewPager2 dengan 2 menu
class EmergencyContactFragment : Fragment(R.layout.fragment_emergency_contact) {

    private var _binding: FragmentEmergencyContactBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEmergencyContactBinding.bind(view)

        binding.viewPager.adapter = ContactPagerAdapter(this)

        // TabLayoutMediator: menghubungkan tab dengan halaman ViewPager2
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = if (position == 0) "Kontak Keluarga" else "Nomor Darurat"
        }.attach()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}