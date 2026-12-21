package com.example.medalert_flora.fragment

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.example.medalert_flora.MainActivity
import com.example.medalert_flora.R
import com.example.medalert_flora.databinding.FragmentWebviewBinding

// Layar Tips P3K: menampilkan halaman web di dalam aplikasi memakai WebView
class WebViewFragment : Fragment(R.layout.fragment_webview) {

    private var _binding: FragmentWebviewBinding? = null
    private val binding get() = _binding!!

    @SuppressLint("SetJavaScriptEnabled")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentWebviewBinding.bind(view)

        binding.webView.settings.javaScriptEnabled = true

        // WebViewClient: link dibuka di dalam WebView, bukan di browser luar
        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                val b = _binding ?: return
                b.progressWeb.visibility = View.VISIBLE
                b.tvError.visibility = View.GONE
                b.webView.visibility = View.VISIBLE
            }

            override fun onPageFinished(v: WebView?, url: String?) {
                _binding?.progressWeb?.visibility = View.GONE
            }

            override fun onReceivedError(
                v: WebView, request: WebResourceRequest, error: WebResourceError
            ) {
                val b = _binding ?: return
                if (request.isForMainFrame) {
                    b.webView.visibility = View.INVISIBLE
                    b.tvError.visibility = View.VISIBLE
                }
            }
        }

        // WebChromeClient: menggerakkan garis loading
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView?, newProgress: Int) {
                _binding?.progressWeb?.setProgressCompat(newProgress, true)
            }
        }

        binding.webView.loadUrl(TIPS_URL)

        binding.btnBack.setOnClickListener { goBackOrClose() }

        // Tombol Back sistem: mundur di halaman web dulu, baru keluar dari layar ini
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = goBackOrClose()
            }
        )
    }

    private fun goBackOrClose() {
        val wv = _binding?.webView
        if (wv != null && wv.canGoBack()) wv.goBack()
        else (activity as MainActivity).closeOverlay()
    }

    override fun onDestroyView() {
        _binding?.webView?.destroy()   // 1. matikan WebView dulu (hemat memori)
        _binding = null                // 2. baru lepaskan binding
        super.onDestroyView()
    }

    companion object {
        // Ganti alamat ini kalau dosen meminta halaman tertentu
        const val TIPS_URL = "https://id.wikipedia.org/wiki/Pertolongan_pertama"
    }
}