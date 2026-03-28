package com.example.ujiansmp4.model

data class ReviewInfo(
    val nilai: Double,
    val jumlah_benar: Int,
    val total_soal: Int,
    val nama_ujian: String,
    val jenis_ujian: String,
    val tanggal_ujian: String,
    val jadwal_mulai: String,
    val jadwal_selesai: String,
    val mhs_mulai: String,
    val mhs_selesai: String?
)
data class ReviewSoal(
    val soal_id: Int,
    val pertanyaan: String,
    val gambar: String?,
    val tipe: String,       // Wajib ada
    val data_soal: String?, // Wajib ada
    val kunci_jawaban: String?,
    val jawaban_siswa: String?, // Harus 'jawaban_siswa', bukan 'jawaban_dipilih'
    val is_correct: Int,
    val opsi_a: String?,    // Harus nullable (?)
    val opsi_b: String?,
    val opsi_c: String?,
    val opsi_d: String?,
    val gambar_a: String?,
    val gambar_b: String?,
    val gambar_c: String?,
    val gambar_d: String?
) {
    // Helper agar adapter lama yang pakai 'jawaban_dipilih' tidak error
    val jawaban_dipilih: String? get() = jawaban_siswa
}

data class ReviewResponseData(
    val info: ReviewInfo,
    val detail: List<ReviewSoal>
)