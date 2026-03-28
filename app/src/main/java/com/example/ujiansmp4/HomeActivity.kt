package com.example.ujiansmp4

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.ujiansmp4.fragment.NilaiFragment
import com.example.ujiansmp4.fragment.ProfilFragment
import com.example.ujiansmp4.model.Siswa
// Pastikan baris import Fragment Anda sesuai lokasi file
// Jika file ada di package root (com.example.ujiansmp4), import tidak diperlukan.
// Jika ada di folder fragment, gunakan: import com.example.ujiansmp4.fragment.NilaiFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.gson.Gson

class HomeActivity : AppCompatActivity() {

    private lateinit var currentSiswa: Siswa

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // 1. Ambil Data Siswa dari Intent Login
        val siswaJson = intent.getStringExtra("SISWA_DATA")
        currentSiswa = if (siswaJson != null) {
            Gson().fromJson(siswaJson, Siswa::class.java)
        } else {
            // Data dummy/fallback jika terjadi error
            Siswa(0, "Siswa Tamu", 0, "")
        }

        // 2. Tampilkan Fragment Home sebagai default saat pertama kali dibuka
        if (savedInstanceState == null) {
            loadFragment(HomeFragment.newInstance(currentSiswa))
        }

        // 3. Setup Bottom Navigation
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    // Muat Home Fragment
                    loadFragment(HomeFragment.newInstance(currentSiswa))
                    true
                }
                R.id.nav_nilai -> {
                    // --- PERBAIKAN: Kode ini di-uncomment dan diperbaiki ---
                    val fragment = NilaiFragment() // Pastikan nama class Fragment sesuai

                    // Kirim data siswa ke fragment Nilai
                    val bundle = Bundle()
                    bundle.putInt("SISWA_ID", currentSiswa.id)
                    bundle.putInt("KELAS_ID", currentSiswa.kelas_id)
                    fragment.arguments = bundle

                    loadFragment(fragment)
                    true
                }
                R.id.nav_profil -> {
                    try {
                        val fragment = ProfilFragment()

                        // Kirim data siswa ke fragment Profil
                        val bundle = Bundle()

                        // --- PERBAIKAN: Samakan kuncinya dengan NilaiFragment ---
                        bundle.putInt("SISWA_ID", currentSiswa.id)
                        bundle.putString("SISWA_DATA", Gson().toJson(currentSiswa)) // Boleh tetap dibiarkan untuk jaga-jaga

                        fragment.arguments = bundle

                        loadFragment(fragment)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}