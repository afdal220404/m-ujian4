package com.example.ujiansmp4.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.adapter.NilaiMapelAdapter
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.Siswa
import com.google.gson.Gson
import kotlinx.coroutines.launch

class NilaiFragment : Fragment() {

    private lateinit var rvNilai: RecyclerView
    private lateinit var progressBar: ProgressBar
    private var siswaId: Int = 0
    private var kelasId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_nilai, container, false)

        rvNilai = view.findViewById(R.id.rv_nilai_mapel)
        progressBar = view.findViewById(R.id.progress_bar_nilai)
        rvNilai.layoutManager = LinearLayoutManager(context)

        // Ambil Data Siswa dari SharedPreferences (atau arguments)
        // Disarankan menyimpan data user login di SharedPreferences agar mudah diakses di fragment
        arguments?.let {
            siswaId = it.getInt("SISWA_ID", 0)
            kelasId = it.getInt("KELAS_ID", 0)
        }

        if (siswaId != 0 && kelasId != 0) {
            // Jika ada, muat data nilai
            loadDataNilai()
        } else {
            // Jika 0, berarti gagal menerima data
            Toast.makeText(context, "Gagal memuat profil siswa.", Toast.LENGTH_SHORT).show()
        }

        return view
    }

    private fun loadDataNilai() {
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getNilaiSiswa(siswaId, kelasId)
                if (response.isSuccessful && response.body()?.status == "success") {
                    val listMapel = response.body()?.data ?: emptyList()
                    rvNilai.adapter = NilaiMapelAdapter(listMapel)
                } else {
                    Toast.makeText(context, "Gagal memuat nilai", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error koneksi: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
}