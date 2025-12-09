package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Segera alihkan pengguna ke LoginActivity
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)

        // Tutup MainActivity agar pengguna tidak bisa kembali ke layar ini
        finish()
    }
}
// HAPUS SEMUA FUNGSI @Composable DAN KODE COMPOSE LAINNYA DARI FILE INI