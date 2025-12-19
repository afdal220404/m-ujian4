package com.example.ujiansmp4.model

data class ReviewInfo(
    val nilai: Double,
    val jumlah_benar: Int,
    val total_soal: Int,        // Baru
    val nama_ujian: String,     // Baru
    val jenis_ujian: String,    // Baru
    val tanggal_ujian: String,  // Baru
    val jadwal_mulai: String,   // Baru
    val jadwal_selesai: String, // Baru
    val mhs_mulai: String,      // Baru
    val mhs_selesai: String?    // Baru (Bisa null jika belum selesai, tapi disini asumsi sudah submit)
)

data class ReviewSoal(
    val pertanyaan: String,
    val gambar: String?,
    val kunci_jawaban: String,
    val jawaban_dipilih: String?, // Bisa null jika tidak dijawab
    val is_correct: Int, // 1 = Benar, 0 = Salah
    // Opsi jawaban untuk ditampilkan (opsional, jika ingin menampilkan teks opsi)
    val opsi_a: String,
    val opsi_b: String,
    val opsi_c: String,
    val opsi_d: String,
    val opsi_e: String
)

data class ReviewResponseData(
    val info: ReviewInfo,
    val detail: List<ReviewSoal>
)