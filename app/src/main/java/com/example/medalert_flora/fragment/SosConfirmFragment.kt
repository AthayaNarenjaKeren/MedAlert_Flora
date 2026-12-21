package com.example.medalert_flora.fragment

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import androidx.fragment.app.Fragment
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.data.api.ContactSync
import com.example.medalert_flora.databinding.FragmentSosConfirmBinding
import com.example.medalert_flora.pill

// Layar Konfirmasi SOS: hitung mundur 5 detik, lalu otomatis masuk Emergency Mode
class SosConfirmFragment : Fragment(R.layout.fragment_sos_confirm) {

    private var _binding: FragmentSosConfirmBinding? = null
    private val binding get() = _binding!!

    private var timer: CountDownTimer? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSosConfirmBinding.bind(view)
        val main = activity as MainActivity

        // Kontak yang nanti bisa dikirimi info darurat (dari cache hasil sinkron Supabase)
        val contacts = ContactSync.cached(requireContext())
        if (contacts.isEmpty()) {
            binding.chipRecipients.addView(
                requireContext().pill("Belum ada kontak darurat", "#FDE7EA", "#E63946")
            )
        }
        for (c in contacts) {
            binding.chipRecipients.addView(requireContext().pill(c.name, "#E8EEF5", "#1B365D"))
        }

        // Tutup / Batalkan -> catat "Dibatalkan" ke Room, lalu kembali ke Home
        binding.btnClose.setOnClickListener { main.cancelSos() }
        binding.btnCancel.setOnClickListener { main.cancelSos() }

        // Kirim sekarang -> langsung ke Emergency Mode
        binding.btnSendNow.setOnClickListener {
            timer?.cancel()
            main.startEmergency()
        }

        // Hitung mundur 5 detik
        timer = object : CountDownTimer(5000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                // Pakai _binding (boleh null): timer berjalan terpisah dari tampilan,
                // jadi jaga-jaga kalau tampilan sudah dihancurkan.
                val b = _binding ?: return
                val sec = ((millisUntilFinished + 999) / 1000).toInt()
                b.tvCount.text = sec.toString()
                b.ringCountdown.setProgressCompat(sec * 20, true)
            }

            override fun onFinish() {
                main.startEmergency()
            }
        }.start()
    }

    override fun onDestroyView() {
        timer?.cancel()   // 1. hentikan timer dulu
        _binding = null   // 2. baru lepaskan binding
        super.onDestroyView()
    }
}