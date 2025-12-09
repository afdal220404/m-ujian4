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
    private val apiService = RetrofitClient.instance

    // --- UBAH DARI COMPOSE STATE KE KOTLIN STATEFLOW ---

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

    fun loadUjian(kelasId: Int) {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val response = apiService.getDaftarUjian(kelasId)

                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success" && apiResponse.data != null) {
                        _daftarUjian.value = apiResponse.data // Update StateFlow
                    } else {
                        _errorMessage.value = apiResponse?.message ?: "Gagal memuat data ujian."
                    }
                } else {
                    _errorMessage.value = "Error Jaringan: Kode ${response.code()}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Terjadi kesalahan koneksi: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}