package com.example.ujiansmp4.fragment

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.DetailUjianActivity
import com.example.ujiansmp4.R
import com.example.ujiansmp4.adapter.NilaiMapelAdapter
import com.example.ujiansmp4.api.RetrofitClient

// IMPORT WAJIB UNTUK GSON
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// PENTING: Sesuaikan import ini dengan nama file Model Anda jika berbeda!
import com.example.ujiansmp4.model.NilaiMapel

import kotlinx.coroutines.launch

class NilaiFragment : Fragment() {

    private lateinit var rvNilai: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var layoutEmpty: LinearLayout
    private lateinit var llFilterKelas: LinearLayout

    private var siswaId: Int = 0
    private var kelasId: Int = 0

    // Simpan data asli secara kuat (Strongly Typed)
    private var allDataNilai: List<NilaiMapel> = emptyList()
    private var currentFilter: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_nilai, container, false)

        rvNilai = view.findViewById(R.id.rv_nilai_mapel)
        progressBar = view.findViewById(R.id.progress_bar_nilai)
        layoutEmpty = view.findViewById(R.id.layout_empty_nilai)
        llFilterKelas = view.findViewById(R.id.ll_filter_kelas)

        rvNilai.layoutManager = LinearLayoutManager(context)

        arguments?.let {
            siswaId = it.getInt("SISWA_ID", 0)
            kelasId = it.getInt("KELAS_ID", 0)
        }

        if (siswaId != 0) {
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
        llFilterKelas.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getNilaiSiswa(siswaId, kelasId)
                progressBar.visibility = View.GONE

                if (response.isSuccessful && response.body()?.status == "success") {
                    val rawData = response.body()?.data

                    if (rawData != null && rawData.toString().length > 5) {
                        try {
                            val gson = Gson()
                            val jsonString = gson.toJson(rawData)

                            val type = object : TypeToken<List<NilaiMapel>>() {}.type
                            val parsedList: List<NilaiMapel> = gson.fromJson(jsonString, type)

                            allDataNilai = parsedList

                            if (allDataNilai.isNotEmpty()) {
                                llFilterKelas.visibility = View.VISIBLE
                                
                                // Set default filter ke kelas yang ada datanya
                                if (currentFilter.isEmpty()) {
                                    val firstMapel = allDataNilai.firstOrNull()
                                    val rawNamaKelas = firstMapel?.nama_kelas ?: "VII"
                                    currentFilter = if (rawNamaKelas.lowercase().startsWith("kelas")) rawNamaKelas else "Kelas $rawNamaKelas"
                                }

                                setupFilterButtons()
                                filterDanTampilkanData(currentFilter)
                            } else {
                                tampilkanEmptyState()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            tampilkanEmptyState()
                            Toast.makeText(context, "Error Parsing Data: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        tampilkanEmptyState()
                    }
                } else {
                    // --- BACA PESAN ERROR DARI SERVER JIKA ADA ---
                    val errorMsg = response.body()?.message ?: response.message()
                    Toast.makeText(context, "API Error: $errorMsg", Toast.LENGTH_LONG).show()
                    tampilkanEmptyState()
                }
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                tampilkanEmptyState()
                // --- ERROR JARINGAN / KONEKSI / PHP FATAL ERROR ---
                Toast.makeText(context, "System Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun getNamaKelasDariObjek(mapel: NilaiMapel): String {
        val rawNamaKelas = mapel.nama_kelas ?: "Lainnya"
        return if (rawNamaKelas.lowercase().startsWith("kelas")) rawNamaKelas else "Kelas $rawNamaKelas"
    }

    private fun setupFilterButtons() {
        llFilterKelas.removeAllViews()

        // Ambil daftar kelas dari model
        val dataKelasAda = allDataNilai.map { getNamaKelasDariObjek(it) }.distinct()

        val daftarKelasTetap = listOf("Kelas VII", "Kelas VIII", "Kelas IX")

        for (kelas in daftarKelasTetap) {
            val adaData = dataKelasAda.contains(kelas)
            tambahTombolFilter(kelas, adaData)
        }
    }

    private fun tambahTombolFilter(label: String, isEnabledLabel: Boolean = true) {
        val textView = TextView(context).apply {
            text = label
            textSize = 14f
            setPadding(48, 20, 48, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 24, 0) }

            if (!isEnabledLabel) {
                background = getFilterDrawable(false, true)
                setTextColor(Color.parseColor("#BDBDBD"))
                isEnabled = false
            } else if (label == currentFilter) {
                background = getFilterDrawable(true, false)
                setTextColor(Color.WHITE)
                isEnabled = true
            } else {
                background = getFilterDrawable(false, false)
                setTextColor(Color.parseColor("#757575"))
                isEnabled = true
            }

            if (isEnabledLabel) {
                setOnClickListener {
                    currentFilter = label
                    setupFilterButtons()
                    filterDanTampilkanData(label)
                }
            }
        }
        llFilterKelas.addView(textView)
    }

    private fun filterDanTampilkanData(filterKelas: String) {
        var filteredList = allDataNilai.filter { getNamaKelasDariObjek(it) == filterKelas }

        if (filteredList.isNotEmpty()) {
            // Sort agar mapel yang ada nilainya tampil di atas
            filteredList = filteredList.sortedByDescending { it.riwayat_ujian.isNotEmpty() }

            // Data sudah pasti List<NilaiMapel>, jadi Adapter tidak akan crash
            val adapter = NilaiMapelAdapter(filteredList) { hasilUjianId ->
                val intent = android.content.Intent(context, DetailUjianActivity::class.java)
                intent.putExtra("HASIL_UJIAN_ID", hasilUjianId)
                startActivity(intent)
            }

            rvNilai.adapter = adapter
            rvNilai.visibility = View.VISIBLE
            layoutEmpty.visibility = View.GONE
        } else {
            tampilkanEmptyState()
        }
    }

    private fun getFilterDrawable(isActive: Boolean, isDisabled: Boolean): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.RECTANGLE
        drawable.cornerRadius = 50f
        if (isDisabled) {
            drawable.setColor(Color.parseColor("#F5F5F5"))
        } else if (isActive) {
            drawable.setColor(ContextCompat.getColor(requireContext(), R.color.colorPrimary))
        } else {
            drawable.setColor(Color.parseColor("#E0E0E0"))
        }
        return drawable
    }

    private fun tampilkanEmptyState() {
        rvNilai.visibility = View.GONE
        layoutEmpty.visibility = View.VISIBLE
    }
}