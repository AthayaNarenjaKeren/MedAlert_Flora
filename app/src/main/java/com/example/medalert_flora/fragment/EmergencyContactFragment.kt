package com.example.medalert_flora.fragment

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.medalert_flora.R
import com.example.medalert_flora.adapter.ContactPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

// Tab Kontak: TabLayout + ViewPager2 dengan 2 menu
class EmergencyContactFragment : Fragment(R.layout.fragment_emergency_contact) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tabLayout = view.findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = view.findViewById<ViewPager2>(R.id.viewPager)

        viewPager.adapter = ContactPagerAdapter(this)

        // TabLayoutMediator: menghubungkan tab dengan halaman ViewPager2
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = if (position == 0) "Kontak Keluarga" else "Nomor Darurat"
        }.attach()
    }
}
