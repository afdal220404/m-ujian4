package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class PostUjianActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_ujian)

        // 1. Ambil nilai sebagai String (karena dikirim sebagai String dari UjianActivity)
        val nilaiAkhirStr = intent.getStringExtra("NILAI_AKHIR") ?: "0.0"

        // Konversi ke Int untuk grading (membuang desimal, misalnya 85.50 -> 85)
        val nilaiAkhirInt = nilaiAkhirStr.toDoubleOrNull()?.toInt() ?: 0

        val textNilai = findViewById<TextView>(R.id.text_nilai_akhir)
        val buttonKembali = findViewById<Button>(R.id.button_kembali_home)

        // Tampilkan nilai yang sudah dikonversi ke String
        textNilai.text = nilaiAkhirStr // Tampilkan nilai desimal aslinya ("85.50") atau nilai Int-nya ("85")

        // 3. Implementasi Logika Grading dan Pewarnaan
        val colorToUse = when (nilaiAkhirInt) {
            in 80..100 -> {
                // Hijau
                ContextCompat.getColor(this, android.R.color.holo_green_dark)
            }
            in 70..79 -> {
                // Kuning/Oranye
                ContextCompat.getColor(this, android.R.color.holo_orange_dark)
            }
            else -> { // 0-69
                // Merah
                ContextCompat.getColor(this, android.R.color.holo_red_dark)
            }
        }

        // Terapkan warna
        textNilai.setTextColor(colorToUse)


        buttonKembali.setOnClickListener {
            // Kembali ke HomeActivity dan hapus semua Activity di atasnya
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        // TODO: Implementasi Cek Detail Ujian
    }
}