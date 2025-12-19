package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.ujiansmp4.model.Ujian
import com.google.gson.Gson
class PreUjianActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pre_ujian)

        // 1. Ambil Data Ujian dari Intent
        val ujianJson = intent.getStringExtra("UJIAN_DATA")
        val siswaId = intent.getIntExtra("SISWA_ID", 0)

        if (ujianJson == null || siswaId == 0 ) {
            finish()
            return
        }
        val ujian = Gson().fromJson(ujianJson, Ujian::class.java)

        // 2. Binding Views
        val buttonMulai = findViewById<Button>(R.id.button_mulai_ujian)
        val buttonKembali = findViewById<Button>(R.id.button_kembali)

        // 3. Tampilkan Detail Ujian (Binding data ke TextViews)
        findViewById<TextView>(R.id.text_nama_ujian_pre).text = ujian.nama_ujian
        // Detail lainnya (Guru, Jam, Durasi) - Asumsi data ini sudah di-pass/disederhanakan
        findViewById<TextView>(R.id.text_guru_pre).text = "N/A"
        findViewById<TextView>(R.id.text_mapel_pre).text = ujian.nama_mapel
        findViewById<TextView>(R.id.text_jenis_pre).text = ujian.jenis_ujian
        findViewById<TextView>(R.id.text_jam_pre).text = "${ujian.waktu_mulai.substringAfter(' ')} - ${ujian.waktu_selesai.substringAfter(' ')}"
        findViewById<TextView>(R.id.text_durasi_pre).text = "${ujian.durasi_menit} Menit"

        // 4. Navigasi
        buttonKembali.setOnClickListener { finish() }

        buttonMulai.setOnClickListener {
            // Pindah ke UjianActivity, kirim ID Ujian, Durasi, dan Waktu Selesai
            val intent = Intent(this, UjianActivity::class.java).apply {
                putExtra("SISWA_ID", siswaId)
                putExtra("UJIAN_ID", ujian.ujian_id)
                putExtra("DURASI_MENIT", ujian.durasi_menit)

                // PASTIKAN ANDA MENGIRIM WAKTU SELESAI
                putExtra("WAKTU_SELESAI_STR", ujian.waktu_selesai)
            }
            startActivity(intent)
            finish()
        }
    }
}