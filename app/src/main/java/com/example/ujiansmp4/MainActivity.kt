package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Tampilkan layout Splash Screen yang baru dibuat
        setContentView(R.layout.activity_splash)

        // 2. Buat delay selama 3 detik (3000 ms) sebelum pindah
        Handler(Looper.getMainLooper()).postDelayed({
            // Pindah ke LoginActivity
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)

            // Tutup MainActivity agar user tidak bisa kembali ke splash screen saat tekan Back
            finish()
        }, 3000)
    }
}