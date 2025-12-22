package com.example.ujiansmp4.fragment // Sesuaikan package jika perlu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.adapter.NilaiMapelAdapter
import com.example.ujiansmp4.api.RetrofitClient
import kotlinx.coroutines.launch

class NilaiFragment : Fragment() {

    // 1. Definisi Variabel untuk Komponen UI
    private lateinit var rvNilai: RecyclerView
    private lateinit var progressBar: ProgressBar

    // View Baru untuk Statistik & Empty State
    private lateinit var tvTotalUjian: TextView
    private lateinit var tvRataRata: TextView
    private lateinit var cardStats: CardView
    private lateinit var layoutEmpty: LinearLayout

    private var siswaId: Int = 0
    private var kelasId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_nilai, container, false)

        // 2. Inisialisasi View
        rvNilai = view.findViewById(R.id.rv_nilai_mapel)
        progressBar = view.findViewById(R.id.progress_bar_nilai)

        tvTotalUjian = view.findViewById(R.id.tv_total_ujian)
        tvRataRata = view.findViewById(R.id.tv_rata_rata)
        cardStats = view.findViewById(R.id.card_stats)
        layoutEmpty = view.findViewById(R.id.layout_empty_nilai)

        rvNilai.layoutManager = LinearLayoutManager(context)

        arguments?.let {
            siswaId = it.getInt("SISWA_ID", 0)
            kelasId = it.getInt("KELAS_ID", 0)
        }

        if (siswaId != 0 && kelasId != 0) {
            loadDataNilai()
        } else {
            Toast.makeText(context, "Data siswa tidak ditemukan", Toast.LENGTH_SHORT).show()
        }

        return view
    }

    private fun loadDataNilai() {
        progressBar.visibility = View.VISIBLE
        layoutEmpty.visibility = View.GONE
        rvNilai.visibility = View.GONE
        cardStats.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getNilaiSiswa(siswaId, kelasId)
                progressBar.visibility = View.GONE

                if (response.isSuccessful && response.body()?.status == "success") {
                    // List NilaiMapel (Mapel -> Riwayat Ujian)
                    val listMapel = response.body()?.data ?: emptyList()

                    if (listMapel.isNotEmpty()) {
                        rvNilai.visibility = View.VISIBLE
                        cardStats.visibility = View.VISIBLE
                        layoutEmpty.visibility = View.GONE

                        // Setup Adapter (Menampilkan List Mapel)
                        rvNilai.adapter = NilaiMapelAdapter(listMapel)

                        // --- PERBAIKAN LOGIKA HITUNG ---

                        // 1. Ambil semua ujian dari semua mapel (Flat Map)
                        // Dari List<NilaiMapel> menjadi List<RiwayatUjian>
                        val semuaUjian = listMapel.flatMap { it.riwayat_ujian }

                        // 2. Hitung Total Ujian
                        val totalUjian = semuaUjian.size
                        tvTotalUjian.text = totalUjian.toString()

                        // 3. Hitung Rata-Rata Nilai
                        // Sekarang kita punya list RiwayatUjian, yang punya properti 'nilai' (Double)
                        if (semuaUjian.isNotEmpty()) {
                            val rataRata = semuaUjian.map { it.nilai }.average()
                            tvRataRata.text = String.format("%.1f", rataRata)
                        } else {
                            tvRataRata.text = "0.0"
                        }

                    } else {
                        tampilkanEmptyState()
                    }
                } else {
                    tampilkanEmptyState()
                }
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                tampilkanEmptyState()
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun tampilkanEmptyState() {
        rvNilai.visibility = View.GONE
        cardStats.visibility = View.GONE
        layoutEmpty.visibility = View.VISIBLE
    }
}