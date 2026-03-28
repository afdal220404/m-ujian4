package com.example.ujiansmp4.model

// Model untuk data siswa yang dikembalikan saat Login berhasil
data class Siswa(
    val id: Int,
    val nama_lengkap: String,
    val kelas_id: Int,
    val nisn: String,
    val nama_kelas: String? = null
)

// Model respons umum dari API
data class ApiResponse<T>(
    val status: String,
    val message: String,
    val data: T? // T akan digantikan oleh Siswa untuk kasus login
)

data class ErrorResponse(
    val status: String,
    val message: String
)