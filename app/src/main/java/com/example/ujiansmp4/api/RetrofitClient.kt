package com.example.ujiansmp4.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // Sesuaikan IP Laptop Anda
    private const val BASE_URL = "https://ujian.smpn4tilkam.cloud/"

    val instance: ApiService by lazy {
        // 1. Buat Interceptor untuk melihat log request/response
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // 2. Masukkan ke OkHttpClient
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        // 3. Pasang di Retrofit
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client) // <--- PENTING
            .build()

        retrofit.create(ApiService::class.java)
    }
}