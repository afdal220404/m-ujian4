package com.example.ujiansmp4.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ujiansmp4.api.RetrofitClient
import kotlinx.coroutines.launch
import com.example.ujiansmp4.model.Siswa
import com.example.ujiansmp4.model.ApiResponse
import androidx.lifecycle.viewModelScope


// --- ViewModel untuk menangani Logika Login ---
class LoginViewModel : ViewModel() {
    private val apiService = RetrofitClient.instance

    // State untuk input
    var username by mutableStateOf("")
    var password by mutableStateOf("")

    // State untuk UI
    var isLoading by mutableStateOf(false)
    var loginMessage by mutableStateOf<String?>(null)

    fun performLogin(onSuccess: (Siswa) -> Unit) {
        isLoading = true
        loginMessage = null

        viewModelScope.launch {
            try {
                val response = apiService.loginSiswa(username, password)

                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success" && apiResponse.data != null) {
                        loginMessage = "Login berhasil!"
                        onSuccess(apiResponse.data)
                    } else {
                        loginMessage = apiResponse?.message ?: "Login gagal. Periksa username/password."
                    }
                } else {
                    loginMessage = "Error jaringan: ${response.code()}"
                }
            } catch (e: Exception) {
                loginMessage = "Terjadi kesalahan: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }
}

// --- Composable UI Login ---
@Composable
fun LoginScreen(onLoginSuccess: (Siswa) -> Unit) {
    val viewModel: LoginViewModel = viewModel()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("APLIKASI UJIAN SMP", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = viewModel.username,
            onValueChange = { viewModel.username = it },
            label = { Text("Username Siswa (NISN)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = viewModel.password,
            onValueChange = { viewModel.password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.performLogin(onLoginSuccess) },
            enabled = !viewModel.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text("LOGIN")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        viewModel.loginMessage?.let { message ->
            Text(
                text = message,
                color = if (message.contains("gagal") || message.contains("Error")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}