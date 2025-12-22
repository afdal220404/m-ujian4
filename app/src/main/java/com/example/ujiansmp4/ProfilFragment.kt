package com.example.ujiansmp4.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ujiansmp4.LoginActivity
import com.example.ujiansmp4.R
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.Siswa
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {

    // Variables UI
    private lateinit var tvNama: TextView
    private lateinit var tvKelas: TextView
    private lateinit var tvNisn: TextView

    // Stats UI
    private lateinit var tvAvgUts: TextView
    private lateinit var tvAvgUas: TextView
    private lateinit var tvAvgKuis: TextView
    private lateinit var tvBestMapel: TextView

    private lateinit var btnLogout: MaterialButton
    private lateinit var btnGantiPass: MaterialButton

    private var currentSiswa: Siswa? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profil, container, false)

        // Init UI
        tvNama = view.findViewById(R.id.tv_prof_nama)
        tvKelas = view.findViewById(R.id.tv_prof_kelas)
        tvNisn = view.findViewById(R.id.tv_prof_nisn)

        tvAvgUts = view.findViewById(R.id.tv_avg_uts)
        tvAvgUas = view.findViewById(R.id.tv_avg_uas)
        tvAvgKuis = view.findViewById(R.id.tv_avg_kuis)
        tvBestMapel = view.findViewById(R.id.tv_best_mapel)

        btnLogout = view.findViewById(R.id.btn_logout)
        btnGantiPass = view.findViewById(R.id.btn_ganti_password)

        // Ambil Data dari Arguments
        arguments?.let {
            val json = it.getString("SISWA_DATA")
            if (json != null) {
                currentSiswa = Gson().fromJson(json, Siswa::class.java)
            }
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Tampilkan Data Profil Dasar
        currentSiswa?.let {
            tvNama.text = it.nama_lengkap
            tvKelas.text = "Kelas ${getNamaKelas(it.kelas_id)}"
            tvNisn.text = it.nisn

            // Load Statistik Akademik
            loadStatistik(it.id, it.kelas_id)
        }

        // Logic Tombol
        btnLogout.setOnClickListener {
            // val sharedPref = activity?.getPreferences(Context.MODE_PRIVATE)
            // with (sharedPref?.edit()) {
            //    clear()
            //    apply()
            // }

            // Kembali ke Login
            val intent = Intent(activity, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        btnGantiPass.setOnClickListener {
            Toast.makeText(context, "Fitur Ganti Password (TODO)", Toast.LENGTH_SHORT).show()
            // Bisa panggil DialogGantiPassword di sini
        }
    }

    private fun loadStatistik(siswaId: Int, kelasId: Int) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getNilaiSiswa(siswaId, kelasId)
                if (response.isSuccessful && response.body()?.status == "success") {
                    val listMapel = response.body()?.data ?: emptyList()

                    // Kumpulkan semua ujian dari semua mapel
                    val allUjian = listMapel.flatMap { it.riwayat_ujian }

                    if (allUjian.isNotEmpty()) {
                        // 1. FILTER UTS
                        val utsList = allUjian.filter {
                            val nama = it.nama_ujian.lowercase()
                            nama.contains("uts") || nama.contains("tengah") || nama.contains("mid")
                        }

                        // 2. FILTER UAS
                        val uasList = allUjian.filter {
                            val nama = it.nama_ujian.lowercase()
                            nama.contains("uas") || nama.contains("akhir") || nama.contains("final") ||
                                    nama.contains("pas") || nama.contains("pat") // PAS/PAT = Penilaian Akhir Tahun
                        }

                        // 3. FILTER KUIS (DIPERBARUI: Menambahkan "test" dan "tes")
                        val kuisList = allUjian.filter {
                            val nama = it.nama_ujian.lowercase()
                            nama.contains("kuis") || nama.contains("quiz") ||
                                    nama.contains("harian") || nama.contains("latihan") ||
                                    nama.contains("tugas") || nama.contains("uh") ||
                                    nama.contains("ph") || nama.contains("ulangan") ||
                                    nama.contains("ujian") ||
                                    nama.contains("test") ||  // <--- Tambahan untuk "test 19 des"
                                    nama.contains("tes") ||   // <--- Tambahan untuk "tes"
                                    nama.contains("try out") ||
                                    nama.contains("to")
                        }

                        // Fungsi hitung rata-rata aman
                        fun hitungAvg(list: List<com.example.ujiansmp4.model.RiwayatUjian>): Double {
                            return if (list.isNotEmpty()) list.map { it.nilai }.average() else 0.0
                        }

                        val avgUts = hitungAvg(utsList)
                        val avgUas = hitungAvg(uasList)
                        val avgKuis = hitungAvg(kuisList)

                        // Update UI
                        tvAvgUts.text = if (avgUts > 0) String.format("%.1f", avgUts) else "-"
                        tvAvgUas.text = if (avgUas > 0) String.format("%.1f", avgUas) else "-"
                        tvAvgKuis.text = if (avgKuis > 0) String.format("%.1f", avgKuis) else "-"

                        // 4. MAPEL TERKUAT
                        val bestMapel = listMapel.maxByOrNull { mapel ->
                            if (mapel.riwayat_ujian.isNotEmpty()) {
                                mapel.riwayat_ujian.map { it.nilai }.average()
                            } else {
                                0.0
                            }
                        }

                        tvBestMapel.text = bestMapel?.nama_mapel ?: "-"
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun getNamaKelas(id: Int): String {
        return when (id) {
            1 -> "VII"
            2 -> "VIII"
            3 -> "IX"
            else -> id.toString()
        }
    }
}