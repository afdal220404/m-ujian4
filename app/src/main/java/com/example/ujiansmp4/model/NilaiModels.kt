package com.example.ujiansmp4.model

data class RiwayatUjian(
    val nama_ujian: String,
    val hasil_ujian_id: Int,
    val tanggal: String,
    val nilai: Double
)

data class NilaiMapel(
    val mapel_id: Int,
    val nama_mapel: String,
    val nama_guru: String,
    val riwayat_ujian: List<RiwayatUjian>,
    var isExpanded: Boolean = false // Helper untuk UI Expand/Collapse
)