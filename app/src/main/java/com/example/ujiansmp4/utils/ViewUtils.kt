package com.example.ujiansmp4.utils

import android.graphics.Color
import android.widget.TextView
import com.example.ujiansmp4.R

object ViewUtils {

    fun setJenisUjianStyle(textView: TextView, jenis: String?) {
        val text = jenis?.uppercase() ?: ""
        textView.text = text

        // Default: Abu-abu
        var bgColor = "#F5F5F5" // Latar abu muda
        var textColor = "#757575" // Teks abu tua

        when {
            // UAS / PAS / PAT -> Merah/Oranye
            text.contains("UAS") || text.contains("PAS") || text.contains("PAT") || text.contains("AKHIR") -> {
                bgColor = "#FFEBEE" // Merah sangat muda
                textColor = "#D32F2F" // Merah tua
            }
            // UTS / PTS / TENGAH -> Biru
            text.contains("UTS") || text.contains("PTS") || text.contains("TENGAH") || text.contains("MID") -> {
                bgColor = "#E3F2FD" // Biru sangat muda
                textColor = "#1976D2" // Biru tua
            }
            // KUIS / UH / PH / LATIHAN -> Hijau
            text.contains("KUIS") || text.contains("UH") || text.contains("PH") || text.contains("QUIZ") || text.contains("HARIAN") -> {
                bgColor = "#E8F5E9" // Hijau sangat muda
                textColor = "#388E3C" // Hijau tua
            }
            // TRY OUT / TO -> Ungu/Kuning
            text.contains("TRY") || text.contains("TO") -> {
                bgColor = "#FFF8E1" // Kuning muda
                textColor = "#FBC02D" // Kuning emas
            }
        }

        // Terapkan Warna
        textView.setBackgroundResource(R.drawable.rounded_input_background) // Pastikan file drawable ini ada (bentuk kotak rounded)
        textView.background.setTint(Color.parseColor(bgColor))
        textView.setTextColor(Color.parseColor(textColor))
    }
}