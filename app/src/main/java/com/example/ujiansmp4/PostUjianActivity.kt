package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class PostUjianActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_ujian)

        // 1. Ambil Data dari Intent
        val nilaiAkhirStr  = intent.getStringExtra("NILAI_AKHIR")  ?: "0"
        val jumlahBenarStr = intent.getStringExtra("JUMLAH_BENAR") ?: "0"
        val totalSoalStr   = intent.getStringExtra("TOTAL_SOAL")   ?: "0"
        val namaUjian      = intent.getStringExtra("NAMA_UJIAN")   ?: ""
        val jenisUjian     = intent.getStringExtra("JENIS_UJIAN")  ?: ""

        val hasilUjianId = intent.getIntExtra("HASIL_UJIAN_ID", 0)
        val siswaId      = intent.getIntExtra("SISWA_ID", 0)

        // Konversi Data
        val nilaiAkhirDouble = nilaiAkhirStr.toDoubleOrNull() ?: 0.0
        val nilaiAkhirInt    = nilaiAkhirDouble.toInt()
        val jumlahBenar      = jumlahBenarStr.toIntOrNull() ?: 0
        val totalSoal        = totalSoalStr.toIntOrNull() ?: 0
        val jumlahSalah      = if (totalSoal > 0) totalSoal - jumlahBenar else 0

        // Cek apakah UTS / UAS
        val isUtsUas = jenisUjian.uppercase().let { it.contains("UTS") || it.contains("UAS") }

        // 2. Binding Views
        val cardScore      = findViewById<CardView>(R.id.card_score)
        val cardThankyou   = findViewById<CardView>(R.id.card_thankyou)
        val textNilai      = findViewById<TextView>(R.id.text_nilai_akhir)
        val textGrade      = findViewById<TextView>(R.id.text_grade_label)
        val textJmlBenar   = findViewById<TextView>(R.id.text_jumlah_benar)
        val textJmlSalah   = findViewById<TextView>(R.id.text_jumlah_salah)
        val tvThankyouNama = findViewById<TextView>(R.id.tv_thankyou_ujian_nama)
        val tvTotalSoal    = findViewById<TextView>(R.id.tv_thankyou_total_soal)
        val btnKembali     = findViewById<MaterialButton>(R.id.button_kembali_home)
        val btnCekDetail   = findViewById<MaterialButton>(R.id.button_cek_detail)

        if (isUtsUas) {
            // === Mode UTS/UAS: tampilkan card Terima Kasih, sembunyikan skor ===
            cardScore.visibility    = View.GONE
            cardThankyou.visibility = View.VISIBLE
            btnCekDetail.visibility = View.GONE   // Tidak ada pembahasan untuk UTS/UAS

            tvThankyouNama.text = namaUjian
            tvTotalSoal.text    = "$totalSoal Butir"

        } else {
            // === Mode Kuis: tampilkan skor normal ===
            cardScore.visibility    = View.VISIBLE
            cardThankyou.visibility = View.GONE
            btnCekDetail.visibility = View.VISIBLE

            textNilai.text = if (nilaiAkhirDouble % 1.0 == 0.0) {
                nilaiAkhirInt.toString()
            } else {
                String.format("%.1f", nilaiAkhirDouble)
            }

            textJmlBenar.text = "$jumlahBenar Soal"
            textJmlSalah.text = "$jumlahSalah Soal"

            val (warna, label, bgWarna) = when (nilaiAkhirInt) {
                in 85..100 -> Triple(ContextCompat.getColor(this, android.R.color.holo_green_dark), "SANGAT BAIK", "#E8F5E9")
                in 70..84  -> Triple(ContextCompat.getColor(this, R.color.colorPrimary),            "BAIK",        "#E3F2FD")
                in 60..69  -> Triple(ContextCompat.getColor(this, android.R.color.holo_orange_dark),"CUKUP",       "#FFF3E0")
                else       -> Triple(ContextCompat.getColor(this, android.R.color.holo_red_dark),   "KURANG",      "#FFEBEE")
            }

            textNilai.setTextColor(warna)
            textGrade.text = label
            textGrade.setTextColor(warna)
            textGrade.background.setTint(android.graphics.Color.parseColor(bgWarna))
        }

        // 3. Tombol Kembali
        btnKembali.setOnClickListener {
            val i = Intent(this, HomeActivity::class.java)
            i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(i)
            finish()
        }

        // 4. Tombol Lihat Pembahasan (hanya tampil untuk non UTS/UAS)
        btnCekDetail.setOnClickListener {
            if (hasilUjianId != 0) {
                val i = Intent(this, DetailUjianActivity::class.java).apply {
                    putExtra("HASIL_UJIAN_ID", hasilUjianId)
                    putExtra("SISWA_ID", siswaId)
                }
                startActivity(i)
            } else {
                Toast.makeText(this, "Data pembahasan belum tersedia.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}