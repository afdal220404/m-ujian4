package com.example.ujiansmp4.model

data class ProfilData(
    val nama_lengkap: String,
    val nisn: String,
    val username: String,
    val kelas: String
)

data class StatsData(
    val rata_total: String,
    val total_ujian: Int,
    val mapel_terkuat: String
)

data class ProfilResponseData(
    val profil: ProfilData,
    val stats: StatsData
)

// Response umum (untuk ganti password) sudah pakai APIResponse biasa