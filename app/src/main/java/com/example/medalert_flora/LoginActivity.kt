package com.example.medalert_flora

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.medalert_flora.data.AccountStore
import com.example.medalert_flora.databinding.ActivityLoginBinding

// Login memakai nomor HP + password dari akun yang didaftarkan di RegisterActivity
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.edtPhone.formatPhone4444()

        binding.btnLogin.setOnClickListener {
            val phone = binding.edtPhone.text.toString().trim()
            val pass = binding.edtPassword.text.toString()

            // 1. Cek kolom kosong
            if (phone.isEmpty() || pass.isEmpty()) {
                toast("Nomor HP dan password tidak boleh kosong")
                return@setOnClickListener
            }

            // 2. Belum ada akun di HP ini -> arahkan ke Daftar
            if (!AccountStore.isRegistered(this)) {
                toast("Belum ada akun di HP ini. Silakan daftar dulu.")
                openRegister()
                return@setOnClickListener
            }

            // 3. Cocokkan dengan akun yang tersimpan
            if (AccountStore.checkLogin(this, phone, pass)) {
                AccountStore.setLoggedIn(this, true)
                LockScreenCard.refresh(this)   // tampilkan lagi kartu medis setelah login
                toast("Selamat datang kembali, ${AccountStore.name(this).split(" ").first()}!")
                startActivity(Intent(this, MainActivity::class.java))
                finish()   // tutup Login supaya tombol Back tidak kembali ke sini
            } else {
                toast("Nomor HP atau password salah")
            }
        }

        binding.tvToRegister.setOnClickListener { openRegister() }
    }

    private fun openRegister() {
        startActivity(Intent(this, RegisterActivity::class.java))
        finish()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
