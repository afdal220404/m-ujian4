package com.example.ujiansmp4.model

import com.google.gson.annotations.SerializedName

// Model ini digunakan jika sewaktu-waktu butuh data tambahan dari profil
data class ProfilData(
    @SerializedName("nama_lengkap") val nama_lengkap: String?,
    @SerializedName("nisn") val nisn: String?,
    @SerializedName("username") val username: String?,
    @SerializedName("kelas") val kelas: String?
)

// KARENA STATS CARD DIHAPUS:
// Response profil sekarang berisi daftar NilaiMapel untuk merender Tabel
data class ProfilResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: List<NilaiMapel>? // Meminjam model canggih dari NilaiModels.kt
)