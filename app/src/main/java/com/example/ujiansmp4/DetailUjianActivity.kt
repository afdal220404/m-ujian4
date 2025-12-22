package com.example.ujiansmp4

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import com.example.ujiansmp4.adapter.ReviewSoalAdapter
import com.example.ujiansmp4.api.RetrofitClient
import kotlinx.coroutines.launch

class DetailUjianActivity : AppCompatActivity() {
    private var hasilUjianId: Int = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_ujian)

        val btnBack = findViewById<ImageView>(R.id.btn_back)
        btnBack.setOnClickListener {
            finish() // Menutup activity ini dan kembali ke activity sebelumnya (Nilai)
        }
        // Ambil ID dari Intent
        hasilUjianId = intent.getIntExtra("HASIL_UJIAN_ID", 0)

        if (hasilUjianId == 0) {
            Toast.makeText(this, "Data ujian tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadDetailUjian()
    }

    private fun loadDetailUjian() {
        // --- 1. DEFINISI VARIABEL (Sesuai yang Anda minta) ---
        val progressBar = findViewById<ProgressBar>(R.id.progress_detail)
        val tvNilai = findViewById<TextView>(R.id.text_nilai_total)
        val tvNamaUjian = findViewById<TextView>(R.id.tv_det_nama_ujian)
        val tvJenis = findViewById<TextView>(R.id.tv_det_jenis)
        val tvTanggal = findViewById<TextView>(R.id.tv_det_tanggal)
        val tvJadwal = findViewById<TextView>(R.id.tv_det_jadwal)
        val tvMhsMulai = findViewById<TextView>(R.id.tv_det_mhs_mulai)
        val tvMhsSelesai = findViewById<TextView>(R.id.tv_det_mhs_selesai)
        val tvSkorPecahan = findViewById<TextView>(R.id.tv_det_skor_pecahan)

        // Tambahan wajib untuk list soal (jangan lupa variabel ini)
        val rvReview = findViewById<RecyclerView>(R.id.rv_review_soal)
        rvReview.layoutManager = LinearLayoutManager(this)
        // Tampilkan loading sebelum proses mulai

        progressBar.visibility = View.VISIBLE

        // --- 2. MULAI LIFECYCLESCOPE ---
        lifecycleScope.launch {
            try {
                // Panggil API
                val response = RetrofitClient.instance.getDetailHasil(hasilUjianId)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val data = response.body()?.data

                    if (data != null) {
                        val info = data.info

                        // --- 3. LOGIKA FORMAT JAM (AMBIL JAM:MENIT SAJA) ---
                        // Data asli: "2025-12-17 08:00:00" -> Jadi: "08:00"

                        // Ambil jam jadwal
                        val jamJadwalMulai = info.jadwal_mulai.substringAfter(' ').take(5)
                        val jamJadwalSelesai = info.jadwal_selesai.substringAfter(' ').take(5)

                        // Ambil jam siswa mengerjakan
                        val jamMhsMulai = info.mhs_mulai.substringAfter(' ').take(5)

                        // Cek null safe untuk waktu selesai siswa (jika error/belum selesai)
                        val jamMhsSelesai = info.mhs_selesai?.substringAfter(' ')?.take(5) ?: "-"

                        // --- 4. SET DATA KE TAMPILAN (BINDING) ---

                        // A. Header Nilai & Warna
                        tvNilai.text = info.nilai.toString()
                        val colorRes = when {
                            info.nilai >= 81 -> android.R.color.holo_green_dark
                            info.nilai >= 70 -> android.R.color.holo_orange_dark
                            else -> android.R.color.holo_red_dark
                        }
                        tvNilai.setTextColor(
                            ContextCompat.getColor(
                                this@DetailUjianActivity,
                                colorRes
                            )
                        )

                        // B. Card Detail Pelaksanaan
                        tvNamaUjian.text = info.nama_ujian
                        tvJenis.text = info.jenis_ujian
                        tvTanggal.text = info.tanggal_ujian

                        // Tampilkan Jam yang sudah dipotong tadi
                        tvJadwal.text = "$jamJadwalMulai - $jamJadwalSelesai WIB"
                        tvMhsMulai.text = "$jamMhsMulai WIB"
                        tvMhsSelesai.text = "$jamMhsSelesai WIB"

                        // Skor Benar/Total
                        tvSkorPecahan.text = "${info.jumlah_benar} / ${info.total_soal} Benar"

                        // C. Setup Adapter List Soal
                        rvReview.adapter = ReviewSoalAdapter(data.detail)
                    }
                } else {
                    Toast.makeText(
                        this@DetailUjianActivity,
                        "Gagal memuat data",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailUjianActivity, "Error: ${e.message}", Toast.LENGTH_SHORT)
                    .show()
                e.printStackTrace()
            } finally {
                // Sembunyikan loading setelah selesai (sukses/gagal)
                progressBar.visibility = View.GONE
            }
        }
    }
}