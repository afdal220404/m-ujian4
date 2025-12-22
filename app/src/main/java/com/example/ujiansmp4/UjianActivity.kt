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
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat

import androidx.gridlayout.widget.GridLayout
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.JawabanSiswa
import com.example.ujiansmp4.model.Soal
import com.example.ujiansmp4.model.SubmitUjianBody
import com.example.ujiansmp4.viewmodel.SoalUjianViewModel // Perlu dibuat
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.Duration

class UjianActivity : AppCompatActivity() {

    private var hasilUjianId: Int = 0

    private var waktuMulaiStr: String? = null // Waktu mulai sesungguhnya
    private var waktuSelesaiStr: String? = null // Waktu selesai ujian
    private lateinit var viewModel: SoalUjianViewModel
    private var ujianId: Int = 0
    private var durasiMenit: Int = 0
    private var countDownTimer: CountDownTimer? = null
    private var siswaId: Int = 0

    // UI Components
    private lateinit var gridNomorSoal: GridLayout
    private lateinit var textSisaWaktu: TextView
    private lateinit var textPertanyaan: TextView

    private lateinit var imageSoal: ImageView
    private lateinit var radioGroupJawaban: RadioGroup
    private lateinit var buttonSebelumnya: Button
    private lateinit var buttonSelanjutnya: Button
    private lateinit var buttonKumpulkan: Button

    private lateinit var imageViewSoalGambar: ImageView



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ujian)

        // 1. Ambil Intent Data
        ujianId = intent.getIntExtra("UJIAN_ID", 0)
        siswaId = intent.getIntExtra("SISWA_ID", 0)
        durasiMenit = intent.getIntExtra("DURASI_MENIT", 0)
        waktuMulaiStr = intent.getStringExtra("WAKTU_MULAI_STR") // Ambil waktu mulai
        waktuSelesaiStr = intent.getStringExtra("WAKTU_SELESAI_STR") // Ambil waktu selesai
        if (ujianId == 0 || siswaId == 0) {
            Toast.makeText(this, "Error: Data Ujian atau Siswa tidak lengkap.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // 2. Binding Views
        gridNomorSoal = findViewById(R.id.grid_nomor_soal)
        textSisaWaktu = findViewById(R.id.text_sisa_waktu_ujian)
        textPertanyaan = findViewById(R.id.text_pertanyaan)
        imageViewSoalGambar = findViewById(R.id.image_soal)
        radioGroupJawaban = findViewById(R.id.radio_group_jawaban)
        buttonSebelumnya = findViewById(R.id.button_sebelumnya)
        buttonSelanjutnya = findViewById(R.id.button_selanjutnya)
        buttonKumpulkan = findViewById(R.id.button_kumpulkan)
        val btnToggleGrid = findViewById<ImageView>(R.id.btn_toggle_grid)
        val tvNoSoal = findViewById<TextView>(R.id.text_no_soal)

        btnToggleGrid.setOnClickListener {
            if (gridNomorSoal.visibility == View.VISIBLE) {
                gridNomorSoal.visibility = View.GONE
                btnToggleGrid.rotation = 0f // Putar panah ke posisi semula
            } else {
                // Jika tersembunyi, tampilkan
                gridNomorSoal.visibility = View.VISIBLE
                btnToggleGrid.rotation = 180f // Putar panah ke atas
            }
        }

        // 3. Inisialisasi ViewModel
        viewModel = ViewModelProvider(this).get(SoalUjianViewModel::class.java)

        startUjianSession()

        // 5. Observe Soal & Jawaban
        observeSoalData()

        // 6. Setup Listeners
        buttonSebelumnya.setOnClickListener { viewModel.showPreviousSoal() }
        buttonSelanjutnya.setOnClickListener { viewModel.showNextSoal() }
        buttonKumpulkan.setOnClickListener { submitUjian() }
        radioGroupJawaban.setOnCheckedChangeListener { group, checkedId ->
            // Logika menyimpan jawaban
            // viewModel.saveJawaban(checkedId)
        }
    }

    private fun startUjianSession() {
        lifecycleScope.launch {
            try {
                // Panggil API START UJIAN
                val startResponse = RetrofitClient.instance.startUjian(ujianId, siswaId)

                if (startResponse.isSuccessful && startResponse.body()?.status == "success") {
                    // ID Sesi berhasil didapatkan
                    hasilUjianId = startResponse.body()?.data?.hasil_ujian_id ?: 0

                    if (hasilUjianId != 0) {
                        // BERHASIL: Muat soal dan Mulai Timer
                        viewModel.loadSoal(ujianId)
                        if (!waktuSelesaiStr.isNullOrEmpty()) {
                            startTimer(waktuSelesaiStr!!)
                        }
                    } else {
                        // Server merespons success, tapi ID-nya 0 (Gagal Server)
                        Toast.makeText(this@UjianActivity, "FATAL: ID Sesi dari Server adalah 0. Ujian dibatalkan.", Toast.LENGTH_LONG).show()
                        finish()
                    }
                } else {
                    // API Start Ujian gagal karena HTTP error atau status: error
                    Toast.makeText(this@UjianActivity, "API Start Ujian gagal: Code ${startResponse.code()}", Toast.LENGTH_LONG).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(this@UjianActivity, "Error koneksi saat memulai ujian: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        }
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

    private fun displaySoal(soal: Soal) {
        textPertanyaan.text = soal.pertanyaan

        // Update Label Nomor Soal (Pastikan ID text_no_soal ada di XML baru)
        val tvNoSoal = findViewById<TextView>(R.id.text_no_soal)
        val index = viewModel.currentSoalIndex.value

        // Perbaikan sintaks kutip penutup yang hilang di kode Anda
        tvNoSoal.text = "Soal No. ${index + 1}"

        // Render Pilihan Jawaban
        renderPilihanJawaban(soal)

        // Logic Menampilkan Gambar Soal
        if (!soal.gambar.isNullOrEmpty()) {
            imageViewSoalGambar.visibility = View.VISIBLE
            Glide.with(this)
                .load(soal.gambar)
                .placeholder(R.drawable.ic_loading)
                .error(R.drawable.ic_error)
                .into(imageViewSoalGambar)
        } else {
            imageViewSoalGambar.visibility = View.GONE
        }
    }

    private fun renderPilihanJawaban(soal: Soal) {
        // 1. Bersihkan RadioGroup sebelum diisi agar tidak menumpuk
        radioGroupJawaban.removeAllViews()

        // 2. Ambil jawaban siswa yang tersimpan (jika ada)
        val jawabanTersimpan = viewModel.getJawabanForSoal(soal.soal_id)

        // 3. Definisikan opsi jawaban
        val opsiList = listOf(
            Pair("A", soal.opsi_a),
            Pair("B", soal.opsi_b),
            Pair("C", soal.opsi_c),
            Pair("D", soal.opsi_d),
            Pair("E", soal.opsi_e)
        )

        opsiList.forEach { (pilihan, teks) ->
            // Hanya tampilkan opsi jika teksnya tidak kosong/null
            if (!teks.isNullOrEmpty()) {
                val radioButton = RadioButton(this).apply {
                    id = View.generateViewId()
                    text = "$pilihan. $teks"
                    textSize = 16f

                    // --- UBAHAN DISINI: Styling agar seperti Kartu ---

                    // 1. Padding di dalam kartu (jarak teks ke pinggir kotak)
                    setPadding(32, 32, 32, 32)

                    // 2. Jarak antar kartu (Margin)
                    layoutParams = RadioGroup.LayoutParams(
                        RadioGroup.LayoutParams.MATCH_PARENT,
                        RadioGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 0, 0, 24) // Jarak bawah 24px
                    }

                    // 3. Set Background Selector yang sudah Anda buat
                    background = ContextCompat.getDrawable(context, R.drawable.bg_choice_selector)

                    // 4. Hilangkan bulatan radio default (opsional, agar terlihat full card)
                    // Jika ingin tetap ada bulatannya, hapus baris di bawah ini.
                    buttonDrawable = null

                    // --------------------------------------------------

                    // Cek apakah ini jawaban yang dipilih sebelumnya
                    isChecked = pilihan == jawabanTersimpan

                    // Simpan jawaban saat diklik
                    setOnClickListener {
                        viewModel.saveJawaban(soal.soal_id, pilihan)
                    }
                }
                radioGroupJawaban.addView(radioButton)
            }
        }
    }

    private fun updateNavigationButtons(currentIndex: Int, totalSoal: Int) {
        // Tombol "Sebelumnya" aktif jika bukan soal pertama
        buttonSebelumnya.isEnabled = currentIndex > 0

        // LOGIKA TOMBOL SUBMIT / KUMPULKAN
        if (currentIndex == totalSoal - 1) {
            // Jika ini soal TERAKHIR:
            buttonSelanjutnya.visibility = View.GONE    // Sembunyikan tombol "Selanjutnya"
            buttonKumpulkan.visibility = View.VISIBLE   // Tampilkan tombol "Kumpulkan"
        } else {
            // Jika BUKAN soal terakhir:
            buttonSelanjutnya.visibility = View.VISIBLE // Tampilkan tombol "Selanjutnya"
            buttonSelanjutnya.isEnabled = true
            buttonKumpulkan.visibility = View.GONE      // Sembunyikan tombol "Kumpulkan"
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

    /**
     * Mengupdate warna tombol nomor soal yang sedang aktif.
     */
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

    private fun startTimer(waktuSelesaiStr: String) {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val now = LocalDateTime.now()

        // 1. Parse Waktu Selesai (Menggunakan blok try-catch yang sudah Anda buat)
        val waktuSelesai: LocalDateTime? = try {
            LocalDateTime.parse(waktuSelesaiStr.trim(), formatter)
        } catch (e: Exception) {
            // Log error parsing di sini jika perlu
            null
        }

        if (waktuSelesai == null) {
            textSisaWaktu.text = "Error Waktu: Format Salah"
            return
        }

        // 2. Hitung Durasi yang Tersisa
        val durationMillis = java.time.Duration.between(now, waktuSelesai).toMillis()

        // Batalkan timer lama (jika ada) sebelum memulai yang baru
        countDownTimer?.cancel()

        if (durationMillis <= 0) {
            textSisaWaktu.text = "Waktu Habis"
            // Panggil submitUjian() jika waktu sudah habis saat Activity dimuat
            submitUjian()
            return
        }

        // 3. Inisialisasi dan Mulai CountDownTimer
        countDownTimer = object : CountDownTimer(durationMillis, 1000) {

            override fun onTick(millisUntilFinished: Long) {
                // Konversi milidetik ke format HH:MM:SS
                val totalSeconds = millisUntilFinished / 1000
                val hours = totalSeconds / 3600
                val minutes = (totalSeconds % 3600) / 60
                val seconds = totalSeconds % 60

                val timeString = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                // Update TextView
                textSisaWaktu.text = "⏳ Sisa Waktu: $timeString"
            }

            override fun onFinish() {
                textSisaWaktu.text = "Waktu Habis"
                submitUjian() // Otomatis kumpulkan saat selesai
            }
        }.start()
    }

    private fun submitUjian() {

        // 1. Buat list jawaban untuk dikirim ke backend
        val jawabanSiswaList = viewModel.jawabanMap.value.map { entry ->
            // entry.key adalah soal_id (Int), entry.value.jawabanPilihan adalah pilihan (String)
            JawabanSiswa(
                soalId = entry.key,
                jawabanPilihan = entry.value.jawabanPilihan
                    ?: "" // Kirim string kosong jika tidak dijawab
            )
        }

        // 2. Buat body request
        val submitBody = SubmitUjianBody(
            hasil_ujian_id = hasilUjianId,
            jawaban_siswa = jawabanSiswaList
        )

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.submitUjian(submitBody)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val result = response.body()!!.data

                    // --- BAGIAN YANG DIUBAH ---
                    val intent = Intent(this@UjianActivity, PostUjianActivity::class.java).apply {
                        putExtra("NILAI_AKHIR", result!!.nilai_akhir.toString())
                        putExtra("JUMLAH_BENAR", result!!.jumlah_benar.toString())

                        // TAMBAHAN: Kirim ID untuk kebutuhan Detail/Pembahasan
                        putExtra("HASIL_UJIAN_ID", hasilUjianId)
                        putExtra("SISWA_ID", siswaId)
                    }
                    startActivity(intent)
                    finish()
                    // ---------------------------

                } else {
                    Toast.makeText(this@UjianActivity, "Gagal: ${response.message()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@UjianActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}

