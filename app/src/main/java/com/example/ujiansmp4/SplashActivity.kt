package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen // <--- Import Ini

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {

        // 1. PASANG INI SEBELUM super.onCreate atau setContentView
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash) // Layout custom Anda (opsional sekarang)

        // 2. Logika Pindah Halaman (Tetap sama seperti kode lama Anda)
        Handler(Looper.getMainLooper()).postDelayed({
            // Cek apakah user sudah login atau belum (opsional)
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }, 2000) // Delay 2 detik
    }
}