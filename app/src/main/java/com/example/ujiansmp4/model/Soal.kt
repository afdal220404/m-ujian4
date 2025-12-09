package com.example.ujiansmp4.model

// Data class untuk satu soal ujian
data class Soal(
    val soal_id: Int,
    val pertanyaan: String,
    val gambar: String?, // URL gambar, bisa null
    val opsi_a: String,
    val opsi_b: String,
    val opsi_c: String,
    val opsi_d: String,
    val opsi_e: String
    // Kunci jawaban TIDAK BOLEH disertakan di sini
)

// Data class untuk menyimpan jawaban siswa di klien (local state)
data class JawabanSiswa(
    val soalId: Int,
    var jawabanPilihan: String? = null // Pilihan A, B, C, D, atau E
)

data class HasilUjianId(
    val hasil_ujian_id: Int
)

// 2. Hasil Akhir setelah submit
data class SubmitResult(
    val nilai_akhir: Double,
    val jumlah_benar: Int
)

// 3. Body yang dikirim saat submit
data class SubmitUjianBody(
    val hasil_ujian_id: Int,
    val jawaban_siswa: List<JawabanSiswa>
)