package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class PostUjianActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_ujian)

        // 1. Ambil Data dari Intent
        val nilaiAkhirStr = intent.getStringExtra("NILAI_AKHIR") ?: "0"
        val jumlahBenarStr = intent.getStringExtra("JUMLAH_BENAR") ?: "0"
        // Ambil Total Soal (pastikan langkah 3 sudah dilakukan)
        val totalSoalStr = intent.getStringExtra("TOTAL_SOAL") ?: "0"

        val hasilUjianId = intent.getIntExtra("HASIL_UJIAN_ID", 0)
        val siswaId = intent.getIntExtra("SISWA_ID", 0)

        // Konversi Data
        val nilaiAkhirDouble = nilaiAkhirStr.toDoubleOrNull() ?: 0.0
        val nilaiAkhirInt = nilaiAkhirDouble.toInt()
        val jumlahBenar = jumlahBenarStr.toIntOrNull() ?: 0
        val totalSoal = totalSoalStr.toIntOrNull() ?: 0

        // --- LOGIKA HITUNG SALAH ---
        // Jika totalSoal 0 (misal API belum update), maka salah = 0 untuk mencegah minus
        val jumlahSalah = if (totalSoal > 0) totalSoal - jumlahBenar else 0

        // 2. Binding Views
        val textNilai = findViewById<TextView>(R.id.text_nilai_akhir)
        val textGrade = findViewById<TextView>(R.id.text_grade_label)
        val textJmlBenar = findViewById<TextView>(R.id.text_jumlah_benar)
        val textJmlSalah = findViewById<TextView>(R.id.text_jumlah_salah)
        val btnKembali = findViewById<MaterialButton>(R.id.button_kembali_home)
        val btnCekDetail = findViewById<MaterialButton>(R.id.button_cek_detail)

        // 3. Set Tampilan
        textNilai.text = if (nilaiAkhirDouble % 1.0 == 0.0) {
            nilaiAkhirInt.toString()
        } else {
            String.format("%.1f", nilaiAkhirDouble)
        }

        textJmlBenar.text = "$jumlahBenar Soal"

        // Tampilkan Jumlah Salah
        textJmlSalah.text = "$jumlahSalah Soal"

        // 4. Logika Warna & Grade
        val (warna, label, bgWarna) = when (nilaiAkhirInt) {
            in 85..100 -> Triple(ContextCompat.getColor(this, android.R.color.holo_green_dark), "SANGAT BAIK", "#E8F5E9")
            in 70..84 -> Triple(ContextCompat.getColor(this, R.color.colorPrimary), "BAIK", "#E3F2FD")
            in 60..69 -> Triple(ContextCompat.getColor(this, android.R.color.holo_orange_dark), "CUKUP", "#FFF3E0")
            else -> Triple(ContextCompat.getColor(this, android.R.color.holo_red_dark), "KURANG", "#FFEBEE")
        }

        textNilai.setTextColor(warna)
        textGrade.text = label
        textGrade.setTextColor(warna)
        textGrade.background.setTint(android.graphics.Color.parseColor(bgWarna))

        // 5. Setup Tombol Kembali (PERBAIKAN REFRESH HOME)
        btnKembali.setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            // GANTI FLAG: Jangan hapus Home yang lama, tapi kembali ke sana
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }

        // 6. Tombol Pembahasan
        btnCekDetail.setOnClickListener {
            if (hasilUjianId != 0) {
                val intent = Intent(this, DetailUjianActivity::class.java).apply {
                    putExtra("HASIL_UJIAN_ID", hasilUjianId)
                    putExtra("SISWA_ID", siswaId)
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Data pembahasan belum tersedia.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}