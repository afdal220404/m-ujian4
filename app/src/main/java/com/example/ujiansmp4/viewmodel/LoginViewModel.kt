package com.example.ujiansmp4.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.Siswa
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Tambahkan import yang diperlukan:
import com.example.ujiansmp4.model.ErrorResponse
import com.google.gson.Gson
import java.lang.Exception

class LoginViewModel : ViewModel() {

    private val apiService = RetrofitClient.instance

    // --- StateFlow untuk Observasi Activity ---
    private val _loginSuccess = MutableStateFlow<Siswa?>(null)
    val loginSuccess: StateFlow<Siswa?> = _loginSuccess

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _loginMessage = MutableStateFlow<String?>(null)
    val loginMessage: StateFlow<String?> = _loginMessage
    // ------------------------------------------

    // Properti input (tidak perlu Flow karena hanya Activity yang menulis)
    var username: String = ""
    var password: String = ""

    fun performLogin() {
        _isLoading.value = true
        _loginMessage.value = null

        viewModelScope.launch {
            try {
                val response = apiService.loginSiswa(username, password)

                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success" && apiResponse.data != null) {
                        _loginSuccess.value = apiResponse.data
                        _loginMessage.value = "Login berhasil."
                    } else {
                        _loginMessage.value = apiResponse?.message ?: "Login gagal."
                    }
                } else {
                    val errorJsonString = response.errorBody()?.string()
                    val errorResponse = Gson().fromJson(errorJsonString, ErrorResponse::class.java)
                    _loginMessage.value = errorResponse?.message ?: "Error jaringan: ${response.code()}"
                }
            } catch (e: Exception) {
                _loginMessage.value = "Terjadi kesalahan: ${e.message ?: "Koneksi terputus."}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}