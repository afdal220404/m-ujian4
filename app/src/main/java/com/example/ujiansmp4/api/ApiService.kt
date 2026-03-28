package com.example.ujiansmp4.api

import com.example.ujiansmp4.model.ApiResponse
import com.example.ujiansmp4.model.BankSoal
import com.example.ujiansmp4.model.HasilUjianId
import com.example.ujiansmp4.model.NilaiMapel
import com.example.ujiansmp4.model.ProfilResponse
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
    @POST("api_login_siswa.php")
    suspend fun loginSiswa(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<ApiResponse<Siswa>>


    @GET("api_daftar_ujian.php")
    suspend fun getDaftarUjian(
        @Query("kelas_id") kelasId: Int,
        @Query("siswa_id") siswaId: Int
    ): Response<ApiResponse<List<Ujian>>>
    @GET("api_soal_ujian.php")
    suspend fun getSoalUjian(
        @Query("ujian_id") ujianId: Int
    ): Response<ApiResponse<List<Soal>>>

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

    // Pemanggilan API Profil Baru
    @GET("api_profil.php")
    suspend fun getProfil(@Query("siswa_id") siswaId: Int): Response<ProfilResponse>

    // Ganti Password (FormUrlEncoded)
    @FormUrlEncoded
    @POST("api_profil.php?action=change_password")
    suspend fun changePassword(
        @Field("siswa_id") siswaId: Int,
        @Field("old_password") oldPass: String,
        @Field("new_password") newPass: String
    ): retrofit2.Response<okhttp3.ResponseBody> // Menggunakan ResponseBody agar kebal error

    @GET("api_bank_soal.php")
    suspend fun getBankSoal(
        @Query("kelas_id") kelasId: Int
    ): Response<com.example.ujiansmp4.model.BankSoalResponse>

    @GET("api_cek_waktu_ujian.php")
    suspend fun getWaktuUjian(
        @Query("ujian_id") ujianId: Int
    ): Response<com.example.ujiansmp4.model.ApiResponse<com.example.ujiansmp4.model.WaktuUjianData>>

}