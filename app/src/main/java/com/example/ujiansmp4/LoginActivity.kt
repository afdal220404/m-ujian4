package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.ujiansmp4.viewmodel.LoginViewModel
import com.google.gson.Gson
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var viewModel: LoginViewModel
    private lateinit var inputUsername: EditText
    private lateinit var inputPassword: EditText
    private lateinit var buttonLogin: Button
    private lateinit var textStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // 1. Inisialisasi ViewModel
        viewModel = ViewModelProvider(this).get(LoginViewModel::class.java)

        // 2. Binding View dari XML ke Kode
        inputUsername = findViewById(R.id.input_username)
        inputPassword = findViewById(R.id.input_password)
        buttonLogin = findViewById(R.id.button_login)
        textStatus = findViewById(R.id.text_status)

        // 3. Menangani Aksi Tombol Login
        buttonLogin.setOnClickListener {
            // Set data input ke ViewModel
            viewModel.username = inputUsername.text.toString()
            viewModel.password = inputPassword.text.toString()

            // Panggil performLogin tanpa onSuccess (navigasi di-observe)
            viewModel.performLogin()
        }

        // 4. Mengamati (Observe) Status dari ViewModel
        observeViewModelStatus()
    }

    private fun observeViewModelStatus() {
        // Mengamati status Loading & Login Sukses (Navigasi)
        lifecycleScope.launch {
            // Observer Navigasi setelah Login Sukses
            viewModel.loginSuccess.collectLatest { siswa ->
                if (siswa != null) {
                    val siswaJson = Gson().toJson(siswa)
                    val intent = Intent(this@LoginActivity, HomeActivity::class.java).apply {
                        putExtra("SISWA_DATA", siswaJson)
                    }
                    startActivity(intent)
                    finish()
                }
            }
        }

        // Mengamati status Loading (di luar scope loginSuccess agar berjalan terus)
        lifecycleScope.launch {
            viewModel.isLoading.collectLatest { isLoading ->
                buttonLogin.isEnabled = !isLoading
                if (isLoading) {
                    textStatus.text = "Memproses..."
                    textStatus.visibility = View.VISIBLE
                } else if (textStatus.text == "Memproses...") {
                    textStatus.visibility = View.GONE
                }
            }
        }

        // Mengamati Pesan Status/Error
        lifecycleScope.launch {
            viewModel.loginMessage.collectLatest { message ->
                if (message != null) {
                    textStatus.text = message
                    textStatus.visibility = View.VISIBLE

                    val colorSuccess = resources.getColor(android.R.color.holo_green_dark, theme)
                    val colorError = resources.getColor(android.R.color.holo_red_dark, theme)

                    if (message.contains("sukses") || message.contains("berhasil")) {
                        textStatus.setTextColor(colorSuccess)
                    } else {
                        textStatus.setTextColor(colorError)
                    }
                } else {
                    textStatus.visibility = View.GONE
                }
            }
        }
    }
}