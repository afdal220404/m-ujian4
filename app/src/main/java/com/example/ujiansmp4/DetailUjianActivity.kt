package com.example.ujiansmp4

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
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
        btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        hasilUjianId = intent.getIntExtra("HASIL_UJIAN_ID", 0)

        if (hasilUjianId == 0) {
            Toast.makeText(this, "Data ujian tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadDetailUjian()
    }

    private fun loadDetailUjian() {
        val progressBar      = findViewById<ProgressBar>(R.id.progress_detail)
        val cardScoreBox     = findViewById<CardView>(R.id.card_score_box)
        val layoutPrivasi    = findViewById<LinearLayout>(R.id.layout_privasi_uts_uas)
        val tvLabelNilai     = findViewById<TextView>(R.id.tv_label_privasi_nilai)
        val tvLabelReview    = findViewById<TextView>(R.id.tv_label_privasi_pembahasan)
        
        val tvNilai          = findViewById<TextView>(R.id.text_nilai_total)
        val tvNamaUjian      = findViewById<TextView>(R.id.tv_det_nama_ujian)
        val tvJenis          = findViewById<TextView>(R.id.tv_det_jenis)
        val tvTanggal        = findViewById<TextView>(R.id.tv_det_tanggal)
        val tvJadwal         = findViewById<TextView>(R.id.tv_det_jadwal)
        val tvMhsMulai       = findViewById<TextView>(R.id.tv_det_mhs_mulai)
        val tvMhsSelesai     = findViewById<TextView>(R.id.tv_det_mhs_selesai)
        val layoutSkorWrapper= findViewById<LinearLayout>(R.id.layout_skor_wrapper)
        val tvSkorPecahan    = findViewById<TextView>(R.id.tv_det_skor_pecahan)
        val labelReviewHeader= findViewById<TextView>(R.id.label_review)
        val rvReview         = findViewById<RecyclerView>(R.id.rv_review_soal)

        rvReview.layoutManager = LinearLayoutManager(this)
        rvReview.setHasFixedSize(true)
        rvReview.isNestedScrollingEnabled = false
        ViewCompat.setNestedScrollingEnabled(rvReview, false)

        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getDetailHasil(hasilUjianId)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val data = response.body()?.data

                    if (data != null) {
                        val info = data.info

                        // Cek apakah UTS/UAS
                        val jenis = info.jenis_ujian.uppercase()
                        val isUtsUas = jenis.contains("UTS") || jenis.contains("UAS")
                        val labelJenis = if (jenis.contains("UAS")) "UAS" else "UTS"

                        val jamJadwalMulai   = try { info.jadwal_mulai.split(" ")[1].take(5) } catch(e:Exception){"-"}
                        val jamJadwalSelesai = try { info.jadwal_selesai.split(" ")[1].take(5) } catch(e:Exception){"-"}
                        val jamMhsMulai      = try { info.mhs_mulai.split(" ")[1].take(5) } catch(e:Exception){"-"}
                        val jamMhsSelesai    = try { info.mhs_selesai?.split(" ")?.get(1)?.take(5) ?: "-" } catch(e:Exception){"-"}

                        // Binding info umum (selalu tampil)
                        tvNamaUjian.text = info.nama_ujian
                        tvJenis.text     = info.jenis_ujian
                        tvTanggal.text   = info.tanggal_ujian
                        tvJadwal.text    = "$jamJadwalMulai - $jamJadwalSelesai WIB"
                        tvMhsMulai.text  = "$jamMhsMulai WIB"
                        tvMhsSelesai.text = "$jamMhsSelesai WIB"

                        if (isUtsUas) {
                            // --- MODE UTS/UAS: SEMBUNYIKAN SEMUA PEMBAHASAN & SKOR ---
                            cardScoreBox.visibility      = View.GONE
                            layoutSkorWrapper.visibility = View.GONE
                            labelReviewHeader.visibility = View.GONE
                            rvReview.visibility          = View.GONE
                            
                            // Tampilkan Banner Privasi
                            layoutPrivasi.visibility     = View.VISIBLE
                            tvLabelNilai.text            = "Nilai tidak ditampilkan untuk $labelJenis"
                            tvLabelReview.text           = "Pembahasan soal untuk ujian $labelJenis tidak ditampilkan kepada siswa."
                            
                        } else {
                            // --- MODE KUIS: TAMPILKAN NORMAL ---
                            cardScoreBox.visibility      = View.VISIBLE
                            layoutSkorWrapper.visibility = View.VISIBLE
                            labelReviewHeader.visibility = View.VISIBLE
                            rvReview.visibility          = View.VISIBLE
                            layoutPrivasi.visibility     = View.GONE

                            tvNilai.text = info.nilai.toString()
                            val colorRes = when {
                                info.nilai >= 85 -> android.R.color.holo_green_dark
                                info.nilai >= 70 -> android.R.color.holo_orange_dark
                                else             -> android.R.color.holo_red_dark
                            }
                            tvNilai.setTextColor(ContextCompat.getColor(this@DetailUjianActivity, colorRes))
                            tvSkorPecahan.text = "${info.jumlah_benar} / ${info.total_soal} Benar"

                            // List soal hanya tampil untuk kuis
                            if (data.detail.isNotEmpty()) {
                                rvReview.adapter = ReviewSoalAdapter(data.detail)
                            } else {
                                Toast.makeText(this@DetailUjianActivity, "Tidak ada detail soal", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    val errorMsg = response.body()?.message ?: response.message()
                    Toast.makeText(this@DetailUjianActivity, "Gagal: $errorMsg", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailUjianActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
}