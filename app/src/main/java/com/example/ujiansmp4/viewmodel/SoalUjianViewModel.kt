package com.example.ujiansmp4.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.JawabanSiswa
import com.example.ujiansmp4.model.Soal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.lang.Exception

class SoalUjianViewModel : ViewModel() {
    private val apiService = RetrofitClient.instance

    // Daftar semua soal yang dimuat dari API
    private val _daftarSoal = MutableStateFlow<List<Soal>>(emptyList())
    val daftarSoal: StateFlow<List<Soal>> = _daftarSoal

    // Index soal yang sedang ditampilkan di layar
    private val _currentSoalIndex = MutableStateFlow(0)
    val currentSoalIndex: StateFlow<Int> = _currentSoalIndex

    // Tempat menyimpan semua jawaban siswa (map soal_id ke jawaban)
    private val _jawabanMap = MutableStateFlow<Map<Int, JawabanSiswa>>(emptyMap())
    val jawabanMap: StateFlow<Map<Int, JawabanSiswa>> = _jawabanMap

    // Status
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Map untuk menyimpan urutan opsi yang sudah diacak
    // Key: Soal ID, Value: List of Triple(Kunci Asli "A", Teks, Url Gambar)
    // Ini penting agar saat bolak-balik soal, urutan jawaban tidak berubah-ubah lagi
    private val _randomizedOptionsMap = mutableMapOf<Int, List<Triple<String, String?, String?>>>()

    fun loadSoal(ujianId: Int) {
        if (ujianId == 0) return

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = apiService.getSoalUjian(ujianId)

                if (response.isSuccessful) {
                    val soalResponse = response.body()
                    if (soalResponse?.status == "success" && soalResponse.data != null) {

                        // 1. ACAK URUTAN SOAL DISINI (.shuffled())
                        val soalAcak = soalResponse.data.shuffled()
                        _daftarSoal.value = soalAcak

                        // Reset map opsi acak untuk sesi baru
                        _randomizedOptionsMap.clear()

                        // Inisialisasi peta jawaban berdasarkan daftar soal yang sudah diacak
                        val initialJawaban = soalAcak.associate { soal ->
                            soal.soal_id to JawabanSiswa(soal.soal_id)
                        }
                        _jawabanMap.value = initialJawaban
                        _currentSoalIndex.value = 0
                    }
                } else {
                    // Handle error API
                }
            } catch (e: Exception) {
                // Handle error koneksi
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Fungsi mengambil opsi acak (Triple: key, teks, url gambar)
    fun getShuffledOptions(soal: Soal): List<Triple<String, String?, String?>> {
        // Jika sudah pernah diacak, kembalikan urutan yang sama
        if (_randomizedOptionsMap.containsKey(soal.soal_id)) {
            return _randomizedOptionsMap[soal.soal_id]!!
        }

        val rawOptions = mutableListOf<Triple<String, String?, String?>>()
        val dataSoalStr = soal.data_soal?.trim()

        // Prioritaskan opsi dinamis JSON jika ada (hanya jika berupa format JSON Object)
        if (!dataSoalStr.isNullOrEmpty() && dataSoalStr != "null" && dataSoalStr.startsWith("{")) {
            try {
                val dbJson = org.json.JSONObject(dataSoalStr)
                val optionsArr = dbJson.optJSONArray("options")
                if (optionsArr != null && optionsArr.length() > 0) {
                    for (i in 0 until optionsArr.length()) {
                        val item = optionsArr.getJSONObject(i)
                        val id = item.optString("id", "")
                        val text = item.optString("text", "")
                        val gambar = item.optString("gambar", "")
                        
                        // Bersihkan string "null" hasil optString Android dari null JSON value
                        val cleanText = if (text == "null") "" else text.trim()
                        val cleanGambar = if (gambar == "null") "" else gambar.trim()
                        
                        if (id.isNotEmpty() && (cleanText.isNotEmpty() || cleanGambar.isNotEmpty())) {
                            rawOptions.add(Triple(id, cleanText, if (cleanGambar.isEmpty()) null else cleanGambar))
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Jika belum masuk (lama/tidak ada options JSON), buat list statis sebagai fallback
        if (rawOptions.isEmpty()) {
            val fallbackOpts = listOf(
                Triple("A", soal.opsi_a, soal.gambar_a),
                Triple("B", soal.opsi_b, soal.gambar_b),
                Triple("C", soal.opsi_c, soal.gambar_c),
                Triple("D", soal.opsi_d, soal.gambar_d)
            ).filter { 
                val text = it.second
                val img = it.third
                (!text.isNullOrEmpty() && text != "null" && text.trim().isNotEmpty()) || 
                (!img.isNullOrEmpty() && img != "null" && img.trim().isNotEmpty())
            } // Hapus opsi kosong
            rawOptions.addAll(fallbackOpts)
        }

        val shuffled = rawOptions.shuffled()

        // Simpan agar konsisten
        _randomizedOptionsMap[soal.soal_id] = shuffled
        return shuffled
    }

    fun saveJawaban(soalId: Int, jawaban: Any) {
        val currentMap = _jawabanMap.value.toMutableMap()

        // Konversi jawaban ke String standar agar sesuai API
        val stringJawaban = when (jawaban) {
            is String -> jawaban // PG / Benar Salah ("A")
            is List<*> -> jawaban.joinToString(",") // Checkbox ("A,C")
            is Map<*, *> -> com.google.gson.Gson().toJson(jawaban) // Matching JSON
            else -> ""
        }

        currentMap[soalId] = JawabanSiswa(soalId, stringJawaban)
        _jawabanMap.value = currentMap
    }

    // Fungsi Helper untuk Parsing Jawaban Matching (JSON -> Map)
    fun getJawabanMatching(soalId: Int): Map<String, String> {
        val json = _jawabanMap.value[soalId]?.jawabanPilihan ?: return emptyMap()
        return try {
            val type = object : com.google.gson.reflect.TypeToken<Map<String, String>>() {}.type
            com.google.gson.Gson().fromJson(json, type)
        } catch (e: Exception) {
            emptyMap()
        }
    }

    // Fungsi Helper untuk Checkbox (String "A,B" -> List ["A", "B"])
    fun getJawabanCheckbox(soalId: Int): List<String> {
        val raw = _jawabanMap.value[soalId]?.jawabanPilihan ?: return emptyList()
        return if (raw.isNotEmpty()) raw.split(",") else emptyList()
    }

    fun showNextSoal() {
        if (_currentSoalIndex.value < _daftarSoal.value.size - 1) {
            _currentSoalIndex.value += 1
        }
    }

    fun showPreviousSoal() {
        if (_currentSoalIndex.value > 0) {
            _currentSoalIndex.value -= 1
        }
    }

    fun getJawabanForSoal(soalId: Int): String? {
        return _jawabanMap.value[soalId]?.jawabanPilihan
    }

    fun setCurrentSoalIndex(index: Int) {
        if (index >= 0 && index < _daftarSoal.value.size) {
            _currentSoalIndex.value = index
        }
    }
}