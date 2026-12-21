package com.example.medalert_flora.tutorial

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

// Adapter ViewPager2: membuat fragment BARU untuk tiap halaman tutorial.
// Fragment tidak dibuat di luar lalu dioper ke sini, karena saat layar diputar
// Android akan membuat ulang fragment-nya sendiri.
class TutorialFragmentAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = PAGE_COUNT

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> Tutorial1Fragment()
        1 -> Tutorial2Fragment()
        else -> Tutorial3Fragment()
    }

    companion object {
        const val PAGE_COUNT = 3
    }
}