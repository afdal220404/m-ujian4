package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.ujiansmp4.model.Ujian
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class PreUjianActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pre_ujian)

        // 1. Ambil Data
        val ujianJson = intent.getStringExtra("UJIAN_DATA")
        val siswaId = intent.getIntExtra("SISWA_ID", 0)

        if (ujianJson == null || siswaId == 0) {
            Toast.makeText(this, "Data ujian tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val ujian = Gson().fromJson(ujianJson, Ujian::class.java)

        // 2. Binding Views
        val tvNamaUjian = findViewById<TextView>(R.id.text_nama_ujian_pre)
        val tvMapel = findViewById<TextView>(R.id.text_mapel_pre)
        val tvSisaWaktu = findViewById<TextView>(R.id.text_durasi_pre) // ID tetap sama, tapi fungsi berubah
        val tvJam = findViewById<TextView>(R.id.text_jam_pre)
        val btnStart = findViewById<MaterialButton>(R.id.button_mulai_ujian)
        val btnBack = findViewById<ImageView>(R.id.btn_back)

        // 3. Set Data Tampilan
        tvNamaUjian.text = ujian.nama_ujian
        tvMapel.text = ujian.nama_mapel

        // Format Jam
        val jamMulai = try { ujian.waktu_mulai.split(" ")[1].substring(0, 5) } catch(e:Exception) { "00:00" }
        val jamSelesai = try { ujian.waktu_selesai.split(" ")[1].substring(0, 5) } catch(e:Exception) { "00:00" }
        tvJam.text = "$jamMulai - $jamSelesai WIB"

        // --- HITUNG SISA WAKTU (Update Logic) ---
        val sisaMenit = hitungSisaWaktu(ujian.waktu_mulai, ujian.waktu_selesai)

        if (sisaMenit > 0) {
            tvSisaWaktu.text = "$sisaMenit Menit"
        } else {
            tvSisaWaktu.text = "Waktu Habis"
            btnStart.isEnabled = false // Matikan tombol jika waktu habis
            btnStart.text = "UJIAN BERAKHIR"
        }

        // 4. Navigasi
        btnBack.setOnClickListener { finish() }

        btnStart.setOnClickListener {
            val intent = Intent(this, UjianActivity::class.java).apply {
                putExtra("SISWA_ID", siswaId)
                putExtra("UJIAN_ID", ujian.ujian_id)
                // Penting: Kirim sisa waktu yang real-time agar timer di soal sinkron
                putExtra("DURASI_MENIT", sisaMenit.toInt())
                putExtra("WAKTU_SELESAI_STR", ujian.waktu_selesai)
                putExtra("JENIS_UJIAN", ujian.jenis_ujian)
                putExtra("NAMA_UJIAN", ujian.nama_ujian)
            }
            startActivity(intent)
            finish()
        }
    }

    private fun hitungSisaWaktu(start: String, end: String): Long {
        return try {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val startTime = LocalDateTime.parse(start, formatter)
            val endTime = LocalDateTime.parse(end, formatter)
            val now = LocalDateTime.now()

            // Jika belum mulai, tampilkan durasi penuh (selisih mulai & selesai)
            if (now.isBefore(startTime)) {
                return Duration.between(startTime, endTime).toMinutes()
            }

            // Jika sedang berjalan, hitung sisa dari SEKARANG sampai SELESAI
            val diff = Duration.between(now, endTime).toMinutes()
            if (diff < 0) 0 else diff
        } catch (e: Exception) {
            0L
        }
    }
}