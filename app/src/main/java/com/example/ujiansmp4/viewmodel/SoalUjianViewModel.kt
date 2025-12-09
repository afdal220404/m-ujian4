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

    fun loadSoal(ujianId: Int) {
        if (ujianId == 0) return

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = apiService.getSoalUjian(ujianId)

                if (response.isSuccessful) {
                    val soalResponse = response.body()
                    if (soalResponse?.status == "success" && soalResponse.data != null) {
                        _daftarSoal.value = soalResponse.data

                        // Inisialisasi peta jawaban berdasarkan daftar soal
                        val initialJawaban = soalResponse.data.associate { soal ->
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

    fun saveJawaban(soalId: Int, pilihan: String) {
        val currentMap = _jawabanMap.value.toMutableMap()
        currentMap[soalId]?.jawabanPilihan = pilihan
        _jawabanMap.value = currentMap // Perbarui StateFlow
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
        // Catatan: Anda mungkin juga ingin memuat jawaban siswa di sini jika perlu
    }
}