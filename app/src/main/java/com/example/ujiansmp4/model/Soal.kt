package com.example.ujiansmp4.model

import com.google.gson.annotations.SerializedName

data class Soal(
    @SerializedName("soal_id")
    val soal_id: Int,

    @SerializedName("tipe")
    val tipe: String,

    @SerializedName("pertanyaan")
    val pertanyaan: String,

    @SerializedName("gambar")
    val gambar: String?,

    @SerializedName("opsi_a")
    val opsi_a: String?, // Bisa null (tipe menjodohkan)

    @SerializedName("opsi_b")
    val opsi_b: String?, // Bisa null

    @SerializedName("opsi_c")
    val opsi_c: String?, // Bisa null (tipe benar_salah)

    @SerializedName("opsi_d")
    val opsi_d: String?, // Bisa null (tipe benar_salah)

    @SerializedName("gambar_a")
    val gambar_a: String?,

    @SerializedName("gambar_b")
    val gambar_b: String?,

    @SerializedName("gambar_c")
    val gambar_c: String?,

    @SerializedName("gambar_d")
    val gambar_d: String?,

    @SerializedName("data_soal")
    val data_soal: String? // String JSON (Bisa null untuk PG/Checkbox)
)

// Data class untuk menyimpan jawaban siswa di klien (local state)
data class JawabanSiswa(
    @SerializedName("soal_id") // <--- WAJIB ADA AGAR MATCH DENGAN PHP
    val soalId: Int,

    @SerializedName("jawaban_dipilih") // Sesuaikan dengan kolom database 'jawaban_dipilih'
    var jawabanPilihan: String? = null
)

data class HasilUjianId(
    val hasil_ujian_id: Int
)

// 2. Hasil Akhir setelah submit
data class SubmitResult(
    val nilai_akhir: Double,
    val jumlah_benar: Int,
    val total_soal: Int
)

// 3. Body yang dikirim saat submit
data class SubmitUjianBody(
    val hasil_ujian_id: Int,
    val jawaban_siswa: List<JawabanSiswa>
)