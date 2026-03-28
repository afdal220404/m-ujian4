package com.example.ujiansmp4.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.Ujian
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.lang.Exception

class UjianViewModel : ViewModel() {
    // Ini inisialisasi service API Anda
    private val apiService = RetrofitClient.instance

    // --- STATE FLOW ---

    // Daftar Ujian
    private val _daftarUjian = MutableStateFlow<List<Ujian>>(emptyList())
    val daftarUjian: StateFlow<List<Ujian>> = _daftarUjian

    // Status Loading
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Pesan Error
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    // ---------------------------------------------------

    fun loadUjian(kelasId: Int, siswaId: Int) {
        _isLoading.value = true
        _errorMessage.value = null // Reset error sebelum loading

        viewModelScope.launch {
            try {
                // PERBAIKAN DI SINI:
                // Gunakan 'apiService', bukan 'repository' (karena variabel repository tidak ada di class ini)
                val response = apiService.getDaftarUjian(kelasId, siswaId)

                if (response.isSuccessful) {
                    val apiResponse = response.body()

                    // Cek apakah status success
                    if (apiResponse != null && apiResponse.status == "success") {
                        // Masukkan data ke StateFlow (handle jika data null pake emptyList)
                        _daftarUjian.value = apiResponse.data ?: emptyList()
                    } else {
                        // Ambil pesan error dari API jika ada
                        _errorMessage.value = apiResponse?.message ?: "Gagal memuat data ujian."
                    }
                } else {
                    _errorMessage.value = "Gagal memuat. Kode: ${response.code()}"
                }
            } catch (e: Exception) {
                // Tangkap error koneksi/parsing
                _errorMessage.value = "Terjadi kesalahan koneksi: ${e.localizedMessage}"
                e.printStackTrace() // Log error ke Logcat untuk debugging
            } finally {
                // Stop loading apapun hasilnya
                _isLoading.value = false
            }
        }
    }
}