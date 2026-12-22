package com.example.medalert_flora

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.medalert_flora.data.AppDatabase
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.data.entity.SosHistoryEntity
import com.example.medalert_flora.databinding.ActivityMainBinding
import com.example.medalert_flora.fragment.EmergencyContactFragment
import com.example.medalert_flora.fragment.EmergencyModeFragment
import com.example.medalert_flora.fragment.HistoryFragment
import com.example.medalert_flora.fragment.HomeFragment
import com.example.medalert_flora.fragment.MedicalCardFragment
import com.example.medalert_flora.fragment.NearbyHealthcareFragment
import com.example.medalert_flora.fragment.SosConfirmFragment
import com.example.medalert_flora.fragment.WebViewFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var rootView: View
    private lateinit var toolbar: Toolbar
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var overlayBack: OnBackPressedCallback
    private var overlayBackAllowed = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rootView = binding.main
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        toolbar = binding.toolbar
        setSupportActionBar(toolbar)
        bottomNav = binding.bottomNav

        // Kartu medis di layar kunci: pasang lagi setiap aplikasi dibuka (mis. setelah HP restart)
        LockScreenCard.refresh(this)

        // Ambil kontak dari server (Supabase) saat aplikasi dibuka, lalu segarkan angka di Home
        lifecycleScope.launch {
            if (ContactSync.refresh(this@MainActivity) != null) {
                (supportFragmentManager.findFragmentById(R.id.fragment_container) as? HomeFragment)
                    ?.updateStatus()
                LockScreenCard.refresh(this@MainActivity)   // kontak darurat di kartu ikut terbaru
            }
        }

        // Tombol Back saat layar penuh (overlay) tampil
        overlayBack = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (overlayBackAllowed) closeOverlay()
                else Toast.makeText(this@MainActivity, "Tekan \"Akhiri Darurat\" untuk keluar", Toast.LENGTH_SHORT).show()
            }
        }
        onBackPressedDispatcher.addCallback(this, overlayBack)

        bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        } else {
            // Setelah layar diputar, fragment dipulihkan otomatis oleh sistem, tetapi
            // toolbar, bottom nav, dan aturan tombol Back harus dipasang ulang.
            when (supportFragmentManager.findFragmentById(R.id.fragment_container)) {
                is EmergencyModeFragment -> applyOverlayUi(false, R.color.medalert_red)
                is SosConfirmFragment -> applyOverlayUi(true, R.color.medalert_pink_bg)
                is NearbyHealthcareFragment, is WebViewFragment -> applyOverlayUi(true, R.color.medalert_bg)
            }
        }
    }

    // ---------- Tab bottom navigation ----------
    private fun showTab(menuId: Int) {
        when (menuId) {
            R.id.nav_home -> loadFragment(HomeFragment(), "MedAlert")
            R.id.nav_card -> loadFragment(MedicalCardFragment(), "Medical Card")
            R.id.nav_contact -> loadFragment(EmergencyContactFragment(), "Kontak Darurat")
            R.id.nav_history -> loadFragment(HistoryFragment(), "Riwayat Darurat")
        }
    }

    private fun loadFragment(fragment: Fragment, title: String) {
        supportActionBar?.title = title
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitAllowingStateLoss()
    }

    // ---------- Layar penuh (tanpa toolbar & bottom nav) ----------
    // topColorRes = warna area status bar supaya menyatu dengan layar
    private fun showOverlay(fragment: Fragment, allowBack: Boolean, topColorRes: Int) {
        applyOverlayUi(allowBack, topColorRes)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitAllowingStateLoss()
    }

    private fun applyOverlayUi(allowBack: Boolean, topColorRes: Int) {
        overlayBackAllowed = allowBack
        overlayBack.isEnabled = true
        rootView.setBackgroundColor(ContextCompat.getColor(this, topColorRes))
        toolbar.visibility = View.GONE
        bottomNav.visibility = View.GONE
    }

    fun closeOverlay() {
        overlayBack.isEnabled = false
        rootView.setBackgroundColor(Color.WHITE)
        toolbar.visibility = View.VISIBLE
        bottomNav.visibility = View.VISIBLE
        showTab(bottomNav.selectedItemId)
    }

    fun startSos() = showOverlay(SosConfirmFragment(), true, R.color.medalert_pink_bg)

    fun openFaskes() = showOverlay(NearbyHealthcareFragment(), true, R.color.medalert_bg)

    fun openTips() = showOverlay(WebViewFragment(), true, R.color.medalert_bg)

    // ---------- Riwayat SOS disimpan ke Room ----------
    // Dipanggil dengan lifecycleScope milik Activity supaya penyimpanan tidak ikut
    // batal saat fragment ditutup.
    fun saveHistory(status: String, recipients: String, recipientCount: Int) {
        lifecycleScope.launch {
            AppDatabase.getInstance(this@MainActivity).sosHistoryDao().insert(
                SosHistoryEntity(
                    status = status,
                    recipients = recipients,
                    recipientCount = recipientCount
                )
            )
        }
    }

    // Masuk Emergency Mode. Riwayat "Terkirim" BELUM dicatat di sini, karena pesan
    // baru benar-benar dibagikan saat pengguna memilih kontak dan WhatsApp/SMS.
    fun startEmergency() {
        showOverlay(EmergencyModeFragment(), false, R.color.medalert_red)
    }

    fun cancelSos() {
        val contacts = ContactSync.cached(this)
        saveHistory("Dibatalkan", contacts.joinToString(", ") { it.name }.ifEmpty { "-" }, contacts.size)
        closeOverlay()
    }

    // ---------- Menu toolbar: Tutorial dan Logout ----------
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        menu?.add(Menu.NONE, MENU_TUTORIAL, Menu.NONE, "Tutorial")
            ?.setIcon(R.drawable.ic_info)
            ?.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == MENU_TUTORIAL) {
            startActivity(Intent(this, TutorialActivity::class.java).putExtra("from_menu", true))
            return true
        }
        if (item.itemId == R.id.action_logout) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Keluar")
                .setMessage("Apakah kamu yakin ingin keluar?")
                .setPositiveButton("Ya") { _, _ ->
                    val pref = getSharedPreferences("medalert_pref", MODE_PRIVATE)
                    pref.edit().putBoolean("isLogin", false).apply()
                    LockScreenCard.hide(this)   // kartu medis tidak tampil setelah logout
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                .setNegativeButton("Tidak", null)
                .show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        private const val MENU_TUTORIAL = 1001
    }
}
