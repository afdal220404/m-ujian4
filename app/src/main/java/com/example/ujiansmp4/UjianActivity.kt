package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.gridlayout.widget.GridLayout
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.JawabanSiswa
import com.example.ujiansmp4.model.Soal
import com.example.ujiansmp4.model.SubmitUjianBody
import com.example.ujiansmp4.viewmodel.SoalUjianViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// Import untuk Java Time API (Wajib)
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.Duration
import java.lang.Exception // Sudah ada di kode Anda

class UjianActivity : AppCompatActivity() {

    // --- PROPERTI KRITIS ---
    private var hasilUjianId: Int = 0 // ID sesi dari API Start Ujian
    private var siswaId: Int = 0 // <-- WAJIB DITERIMA DARI INTENT
    private var ujianId: Int = 0
    private var countDownTimer: CountDownTimer? = null

    // Data Waktu
    private var waktuSelesaiStr: String? = null

    // UI Components
    private lateinit var viewModel: SoalUjianViewModel
    private lateinit var gridNomorSoal: GridLayout
    private lateinit var textSisaWaktu: TextView
    private lateinit var textPertanyaan: TextView
    private lateinit var imageSoal: ImageView
    private lateinit var radioGroupJawaban: RadioGroup
    private lateinit var buttonSebelumnya: Button
    private lateinit var buttonSelanjutnya: Button
    private lateinit var buttonKumpulkan: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ujian)

        // 1. Ambil Intent Data
        ujianId = intent.getIntExtra("UJIAN_ID", 0)
        siswaId = intent.getIntExtra("SISWA_ID", 0) // <-- AMBIL SISWA ID
        waktuSelesaiStr = intent.getStringExtra("WAKTU_SELESAI_STR")

        if (ujianId == 0 || siswaId == 0) {
            Toast.makeText(this, "Error: Data Ujian atau Siswa tidak lengkap.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // 2. Binding Views
        gridNomorSoal = findViewById(R.id.grid_nomor_soal)
        textSisaWaktu = findViewById(R.id.text_sisa_waktu_ujian)
        textPertanyaan = findViewById(R.id.text_pertanyaan)
        imageSoal = findViewById(R.id.image_soal) // <-- PASTIKAN BINDING INI BENAR
        radioGroupJawaban = findViewById(R.id.radio_group_jawaban)
        buttonSebelumnya = findViewById(R.id.button_sebelumnya)
        buttonSelanjutnya = findViewById(R.id.button_selanjutnya)
        buttonKumpulkan = findViewById(R.id.button_kumpulkan)

        // 3. Inisialisasi ViewModel
        viewModel = ViewModelProvider(this).get(SoalUjianViewModel::class.java)

        // 4. Muat Data & START UJIAN
        startUjianSession()

        // 5. Observe Soal & Jawaban
        observeSoalData()

        // 6. Setup Listeners
        buttonSebelumnya.setOnClickListener { viewModel.showPreviousSoal() }
        buttonSelanjutnya.setOnClickListener { viewModel.showNextSoal() }
        buttonKumpulkan.setOnClickListener { submitUjian() }
        radioGroupJawaban.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId != -1) {
                // Logic menyimpan jawaban
                val radioButton = findViewById<RadioButton>(checkedId)
                val pilihan = radioButton.tag as String // Ambil tag (A/B/C/D/E)
                val currentSoal = viewModel.daftarSoal.value.getOrNull(viewModel.currentSoalIndex.value)
                if (currentSoal != null) {
                    viewModel.saveJawaban(currentSoal.soal_id, pilihan)
                }
            }
        }
    }

    // --- FUNGSI START UJIAN (BARU) ---
    private fun startUjianSession() {
        lifecycleScope.launch {
            try {
                val startResponse = RetrofitClient.instance.startUjian(ujianId, siswaId)

                if (startResponse.isSuccessful && startResponse.body()?.status == "success") {
                    hasilUjianId = startResponse.body()?.data?.hasil_ujian_id ?: 0

                    if (hasilUjianId != 0) {
                        // Muat soal hanya setelah ID hasil ujian didapat
                        viewModel.loadSoal(ujianId)

                        // Setup Timer hanya jika waktu selesai valid
                        if (!waktuSelesaiStr.isNullOrEmpty()) {
                            startTimer(waktuSelesaiStr!!)
                        }
                    } else {
                        Toast.makeText(this@UjianActivity, "Gagal memulai sesi (ID 0).", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(this@UjianActivity, "API Start Ujian gagal: ${startResponse.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@UjianActivity, "Error koneksi saat memulai ujian: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- FUNGSI TIMER (Sudah Dikoreksi) ---
    private fun startTimer(waktuSelesaiStr: String) {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val now = LocalDateTime.now()

        val waktuSelesai: LocalDateTime? = try {
            LocalDateTime.parse(waktuSelesaiStr.trim(), formatter)
        } catch (e: Exception) {
            null
        }

        if (waktuSelesai == null) {
            textSisaWaktu.text = "Error Waktu: Format Salah"
            return
        }

        val durationMillis = Duration.between(now, waktuSelesai).toMillis()
        countDownTimer?.cancel()

        if (durationMillis <= 0) {
            textSisaWaktu.text = "Waktu Habis"
            submitUjian()
            return
        }

        countDownTimer = object : CountDownTimer(durationMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val hours = totalSeconds / 3600
                val minutes = (totalSeconds % 3600) / 60
                val seconds = totalSeconds % 60

                val timeString = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                textSisaWaktu.text = "⏳ Sisa Waktu: $timeString"
            }

            override fun onFinish() {
                textSisaWaktu.text = "Waktu Habis"
                submitUjian()
            }
        }.start()
    }

    // --- FUNGSI DISPLAY & RENDERING (Dikoreksi) ---
    private fun displaySoal(soal: Soal) {
        textPertanyaan.text = soal.pertanyaan

        // 1. Logic Menampilkan Gambar Soal (Sudah Dikoreksi)
        if (!soal.gambar.isNullOrEmpty()) {
            imageSoal.visibility = View.VISIBLE
            Glide.with(this)
                .load(soal.gambar)
                .placeholder(R.drawable.ic_loading)
                .error(R.drawable.ic_error)        // Jika terjadi 404
                .into(imageSoal)
        } else {
            imageSoal.visibility = View.GONE
        }

        renderPilihanJawaban(soal)
    }

    private fun observeSoalData() {
        lifecycleScope.launch {
            // Observe Soal (list of all questions)
            viewModel.daftarSoal.collectLatest { soalList ->
                if (soalList.isNotEmpty()) {
                    // Hanya perlu me-render tombol navigasi dan nomor soal sekali
                    renderNomorSoalGrid(soalList.size)
                }
            }
        }

        lifecycleScope.launch {
            // Observe Index Soal Saat Ini
            viewModel.currentSoalIndex.collectLatest { index ->
                val soalList = viewModel.daftarSoal.value
                if (index >= 0 && index < soalList.size) {
                    displaySoal(soalList[index])
                    updateNavigationButtons(index, soalList.size)

                    // Panggil fungsi style update di sini
                    if (gridNomorSoal.childCount > 0) {
                        updateNomorSoalStyles(index)
                    }
                }
            }
        }
        lifecycleScope.launch {
            viewModel.jawabanMap.collectLatest {
                // Update grid style setiap kali ada jawaban yang disimpan
                if (gridNomorSoal.childCount > 0) {
                    updateNomorSoalStyles(viewModel.currentSoalIndex.value)
                }
            }
        }
    }
    private fun renderPilihanJawaban(soal: Soal) {
        radioGroupJawaban.removeAllViews()
        val jawabanTersimpan = viewModel.getJawabanForSoal(soal.soal_id)

        val opsiList = listOf(
            Pair("A", soal.opsi_a),
            Pair("B", soal.opsi_b),
            Pair("C", soal.opsi_c),
            Pair("D", soal.opsi_d),
            Pair("E", soal.opsi_e)
        )

        opsiList.forEach { (pilihan, teks) ->
            val radioButton = RadioButton(this).apply {
                id = View.generateViewId()
                tag = pilihan // <-- SIMPAN PILIHAN JAWABAN DI TAG
                text = "$pilihan. $teks"
                // ... (Style LayoutParams) ...

                isChecked = pilihan == jawabanTersimpan
            }
            radioGroupJawaban.addView(radioButton)
        }

        // Hapus OnCheckedChangeListener di RadioButton, pindahkan ke RadioGroup (Dilakukan di onCreate)

        // Untuk memastikan RadioButton terpilih saat navigasi:
        if (jawabanTersimpan != null) {
            opsiList.forEach { (pilihan, _) ->
                if (pilihan == jawabanTersimpan) {
                    val rbToSelect = radioGroupJawaban.findViewWithTag<RadioButton>(pilihan)
                    rbToSelect?.isChecked = true
                }
            }
        }
    }

    private fun renderNomorSoalGrid(totalSoal: Int) {
        gridNomorSoal.removeAllViews()

        // Tetapkan jumlah kolom (misalnya 5 kolom, sesuai wireframe)
        val COLUMN_COUNT = 10
        gridNomorSoal.columnCount = COLUMN_COUNT

        for (i in 0 until totalSoal) {
            val nomor = i + 1

            // Atur GridLayout.LayoutParams
            val params = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL, 1f), // Row Spec
                GridLayout.spec(i % COLUMN_COUNT, 1f)                      // Column Spec dengan weight 1f
            ).apply {
                width = 0 // Penting: Menggunakan width 0dp saat menggunakan weight
                height = GridLayout.LayoutParams.WRAP_CONTENT
                setMargins(4, 4, 4, 4) // Margin kecil antar tombol
            }

            val nomorButton = TextView(this).apply {
                text = nomor.toString()
                gravity = android.view.Gravity.CENTER
                textSize = 14f
                setPadding(8, 8, 8, 8)
                // Menggunakan ContextCompat.getDrawable untuk kompatibilitas
                background = ContextCompat.getDrawable(context, R.drawable.nomor_soal_default)

                setOnClickListener {
                    viewModel.setCurrentSoalIndex(i)
                }
            }
            // Tambahkan TextView dengan LayoutParams yang sudah diatur
            gridNomorSoal.addView(nomorButton, params)
        }

        updateNomorSoalStyles(viewModel.currentSoalIndex.value)
    }


    private fun updateNomorSoalStyles(currentIndex: Int) {

        // Ambil Jawaban Siswa saat ini dari ViewModel
        val jawabanMap = viewModel.jawabanMap.value
        val soalList = viewModel.daftarSoal.value

        for (i in 0 until gridNomorSoal.childCount) {
            val textView = gridNomorSoal.getChildAt(i) as TextView
            val soalId = soalList.getOrNull(i)?.soal_id ?: 0

            val isCurrent = i == currentIndex
            val isAnswered = jawabanMap[soalId]?.jawabanPilihan != null

            val drawableResId = when {
                isCurrent -> R.drawable.nomor_soal_active // Sedang Dilihat (Ungu/Biru)
                isAnswered -> R.drawable.nomor_soal_answered // Sudah Dijawab (Hijau)
                else -> R.drawable.nomor_soal_default // Belum Dijawab (Abu-abu/Putih)
            }

            // Atur background
            textView.background = ContextCompat.getDrawable(this, drawableResId)

            // Atur warna teks (agar terbaca jelas)
            val textColor = if (isCurrent || isAnswered) android.R.color.white else android.R.color.black
            textView.setTextColor(ContextCompat.getColor(this, textColor))
        }
    }

    private fun updateNavigationButtons(currentIndex: Int, totalSoal: Int) {
        buttonSebelumnya.isEnabled = currentIndex > 0
        buttonSelanjutnya.isEnabled = currentIndex < totalSoal - 1
    }


    // --- FUNGSI SUBMIT UJIAN (Dikoreksi) ---
    private fun submitUjian() {
        countDownTimer?.cancel() // Hentikan timer

        // 1. Cek Sesi ID (Menggunakan toast yang Anda buat)
        if (hasilUjianId == 0) {
            Toast.makeText(this, "ERROR: ID Sesi Ujian (hasilUjianId) = 0. Tidak bisa submit.", Toast.LENGTH_LONG).show()
            return
        }

        val jawabanSiswaList = viewModel.jawabanMap.value.map { entry ->
            JawabanSiswa(
                soalId = entry.key,
                jawabanPilihan = entry.value.jawabanPilihan ?: ""
            )
        }

        val submitBody = SubmitUjianBody(
            hasil_ujian_id = hasilUjianId,
            jawaban_siswa = jawabanSiswaList
        )

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.submitUjian(submitBody)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val result = response.body()?.data

                    // Pindah ke PostUjianActivity dengan nilai dari backend
                    val intent = Intent(this@UjianActivity, PostUjianActivity::class.java).apply {
                        putExtra("NILAI_AKHIR", result?.nilai_akhir?.toString() ?: "0.0")
                    }
                    startActivity(intent)
                    finish()
                } else {
                    // Jika gagal, tampilkan Code HTTP dan pesan (jika ada)
                    Toast.makeText(this@UjianActivity,
                        "Gagal mengumpulkan: Code ${response.code()}, Pesan: ${response.body()?.message}",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                // Error koneksi (timeout, jaringan putus)
                Toast.makeText(this@UjianActivity, "Error koneksi saat submit: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}