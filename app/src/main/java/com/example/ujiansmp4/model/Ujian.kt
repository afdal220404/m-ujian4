package com.example.ujiansmp4.model

data class Ujian(
    val ujian_id: Int,
    val nama_ujian: String,
    val jenis_ujian: String,
    val durasi_menit: Int,
    val nama_mapel: String,
    val kelas: String,
    val waktu_mulai: String,
    val waktu_selesai: String,
    val status_pengerjaan: Int = 0
)
