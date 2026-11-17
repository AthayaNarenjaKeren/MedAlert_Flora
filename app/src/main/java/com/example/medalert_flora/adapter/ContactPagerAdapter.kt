package com.example.medalert_flora.adapter

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.medalert_flora.fragment.ContactListFragment
import com.example.medalert_flora.fragment.EmergencyNumberFragment

// Adapter ViewPager2: halaman 0 = Kontak Keluarga, halaman 1 = Nomor Darurat
class ContactPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment =
        if (position == 0) ContactListFragment() else EmergencyNumberFragment()
}
