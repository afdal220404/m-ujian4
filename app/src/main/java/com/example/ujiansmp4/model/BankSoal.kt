package com.example.ujiansmp4.model

data class BankSoal(
    val id: Int,
    val judul_materi: String,
    val nama_mapel: String,
    val nama_guru: String?,
    val file_path: String,
    val created_at: String
)