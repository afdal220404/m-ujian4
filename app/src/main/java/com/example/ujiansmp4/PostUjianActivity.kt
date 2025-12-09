package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PostUjianActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_ujian)

        val nilaiAkhir = intent.getIntExtra("NILAI_AKHIR", 0)

        val textNilai = findViewById<TextView>(R.id.text_nilai_akhir)
        val buttonKembali = findViewById<Button>(R.id.button_kembali_home)

        textNilai.text = nilaiAkhir.toString()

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