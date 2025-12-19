package com.example.ujiansmp4.api

import com.example.ujiansmp4.model.ApiResponse
import com.example.ujiansmp4.model.HasilUjianId
import com.example.ujiansmp4.model.NilaiMapel
import com.example.ujiansmp4.model.ProfilResponseData
import com.example.ujiansmp4.model.ReviewResponseData
import com.example.ujiansmp4.model.Siswa
import com.example.ujiansmp4.model.Soal
import com.example.ujiansmp4.model.SubmitResult
import com.example.ujiansmp4.model.SubmitUjianBody
import com.example.ujiansmp4.model.Ujian
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Query

interface ApiService {

    // Endpoint untuk Login Siswa
    @FormUrlEncoded
    @POST("api_login_siswa.php") // Pastikan nama file PHP sesuai
    suspend fun loginSiswa(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<ApiResponse<Siswa>>

    // Endpoint untuk mendapatkan Daftar Ujian sesuai kelas
    @GET("api_daftar_ujian.php")
    suspend fun getDaftarUjian(
        @Query("kelas_id") kelasId: Int
    ): Response<ApiResponse<List<Ujian>>>
    @GET("api_soal_ujian.php")
    suspend fun getSoalUjian(
        @Query("ujian_id") ujianId: Int
    ): Response<ApiResponse<List<Soal>>>
    // API Baru: Memulai Ujian (POST)
    @FormUrlEncoded
    @POST("api_start_ujian.php")
    suspend fun startUjian(
        @Field("ujian_id") ujianId: Int,
        @Field("siswa_id") siswaId: Int
    ): Response<ApiResponse<HasilUjianId>> // HasilUjianId perlu dibuat modelnya

    // API Baru: Submit Jawaban (POST dengan JSON Body)
    @POST("api_submit_ujian.php")
    suspend fun submitUjian(@Body submitBody: SubmitUjianBody): Response<ApiResponse<SubmitResult>>

    @GET("api_nilai_siswa.php")
    suspend fun getNilaiSiswa(
        @Query("siswa_id") siswaId: Int,
        @Query("kelas_id") kelasId: Int
    ): Response<ApiResponse<List<NilaiMapel>>>

    @GET("api_detail_hasil.php")
    suspend fun getDetailHasil(
        @Query("hasil_ujian_id") hasilUjianId: Int
    ): Response<ApiResponse<ReviewResponseData>>

    @GET("api_profil.php?action=get_profil")
    suspend fun getProfilSiswa(
        @Query("siswa_id") siswaId: Int
    ): Response<ApiResponse<ProfilResponseData>>

    // Ganti Password (FormUrlEncoded)
    @FormUrlEncoded
    @POST("api_profil.php?action=change_password")
    suspend fun changePassword(
        @Field("siswa_id") siswaId: Int,
        @Field("old_password") oldPass: String,
        @Field("new_password") newPass: String
    ): Response<ApiResponse<Any>> // Any karena data kosong/null
}