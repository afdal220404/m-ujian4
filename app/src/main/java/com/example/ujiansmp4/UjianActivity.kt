package com.example.ujiansmp4

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class UjianActivity : AppCompatActivity() {

    // ... (Variabel yang sudah ada sebelumnya)
    private var hasilUjianId: Int = 0
    private var waktuMulaiStr: String? = null
    private var waktuSelesaiStr: String? = null
    private lateinit var viewModel: SoalUjianViewModel
    private var ujianId: Int = 0
    private var durasiMenit: Int = 0
    private var countDownTimer: CountDownTimer? = null
    private var siswaId: Int = 0

    // UI Components
    private lateinit var gridNomorSoal: GridLayout
    private lateinit var textSisaWaktu: TextView
    private lateinit var textPertanyaan: TextView
    private lateinit var imageViewSoalGambar: ImageView
    private lateinit var radioGroupJawaban: RadioGroup
    private lateinit var buttonSebelumnya: Button
    private lateinit var buttonSelanjutnya: Button
    private lateinit var buttonKumpulkan: Button

    // --- FITUR KEAMANAN: Flag status ujian ---
    private var isUjianSelesai = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ujian)

        // --- FITUR KEAMANAN 1: Blokir Tombol Back ---
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                Toast.makeText(this@UjianActivity, "Anda sedang dalam mode ujian. Tidak bisa kembali.", Toast.LENGTH_SHORT).show()
            }
        })

        // 1. Ambil Intent Data
        ujianId = intent.getIntExtra("UJIAN_ID", 0)
        siswaId = intent.getIntExtra("SISWA_ID", 0)
        durasiMenit = intent.getIntExtra("DURASI_MENIT", 0)
        waktuMulaiStr = intent.getStringExtra("WAKTU_MULAI_STR")
        waktuSelesaiStr = intent.getStringExtra("WAKTU_SELESAI_STR")

        if (ujianId == 0 || siswaId == 0) {
            Toast.makeText(this, "Error: Data Ujian atau Siswa tidak lengkap.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // 2. Binding Views (Kode asli Anda)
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
                btnToggleGrid.rotation = 0f
            } else {
                gridNomorSoal.visibility = View.VISIBLE
                btnToggleGrid.rotation = 180f
            }
        }

        // 3. Inisialisasi ViewModel
        viewModel = ViewModelProvider(this).get(SoalUjianViewModel::class.java)

        startUjianSession()
        observeSoalData()

        // 6. Setup Listeners
        buttonSebelumnya.setOnClickListener { viewModel.showPreviousSoal() }
        buttonSelanjutnya.setOnClickListener { viewModel.showNextSoal() }

        // PENTING: Gunakan flag manualSubmit = true saat tombol ditekan
        buttonKumpulkan.setOnClickListener { submitUjian(manualSubmit = true) }
    }

    // --- FITUR KEAMANAN 2: Fullscreen & Lock Task saat Resume ---
    override fun onResume() {
        super.onResume()
        hideSystemUI()
        try {
            // Mengunci aplikasi (Screen Pinning)
            // Siswa harus menahan tombol Back+Overview untuk keluar (itu pun akan trigger auto-submit)
            startLockTask()
        } catch (e: Exception) {
            // Handle jika device tidak support
        }
    }

    // --- FITUR KEAMANAN 3: Deteksi Keluar Aplikasi (Auto Submit) ---
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Jika user menekan tombol Home atau Recent Apps saat ujian belum selesai
        if (!isUjianSelesai) {
            Toast.makeText(this, "Terdeteksi keluar aplikasi! Ujian otomatis dikumpulkan.", Toast.LENGTH_LONG).show()
            submitUjian(manualSubmit = false)
        }
    }

    // --- FITUR KEAMANAN 4: Deteksi Kehilangan Fokus (Opsional, lebih agresif) ---
    // Uncomment jika ingin auto-submit saat notifikasi ditarik ke bawah
    /*
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && !isUjianSelesai) {
            // submitUjian(manualSubmit = false)
        }
        if (hasFocus) {
            hideSystemUI() // Kembalikan fullscreen jika fokus kembali
        }
    }
    */

    private fun hideSystemUI() {
        // Menyembunyikan Status Bar dan Navigation Bar (Immersive Sticky)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_FULLSCREEN
                    )
        }
    }

    private fun startUjianSession() {
        lifecycleScope.launch {
            try {
                val startResponse = RetrofitClient.instance.startUjian(ujianId, siswaId)
                if (startResponse.isSuccessful && startResponse.body()?.status == "success") {
                    hasilUjianId = startResponse.body()?.data?.hasil_ujian_id ?: 0
                    if (hasilUjianId != 0) {
                        viewModel.loadSoal(ujianId)
                        if (!waktuSelesaiStr.isNullOrEmpty()) {
                            startTimer(waktuSelesaiStr!!)
                        }
                    } else {
                        Toast.makeText(this@UjianActivity, "FATAL: ID Sesi 0.", Toast.LENGTH_LONG).show()
                        finish()
                    }
                } else {
                    Toast.makeText(this@UjianActivity, "Gagal Mulai: ${startResponse.code()}", Toast.LENGTH_LONG).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(this@UjianActivity, "Error koneksi: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    private fun observeSoalData() {
        lifecycleScope.launch {
            viewModel.daftarSoal.collectLatest { soalList ->
                if (soalList.isNotEmpty()) {
                    renderNomorSoalGrid(soalList.size)
                    val currentIndex = viewModel.currentSoalIndex.value
                    if (currentIndex >= 0 && currentIndex < soalList.size) {
                        displaySoal(soalList[currentIndex])
                        updateNavigationButtons(currentIndex, soalList.size)
                        updateNomorSoalStyles(currentIndex)
                    }
                }
            }
        }
        lifecycleScope.launch {
            viewModel.currentSoalIndex.collectLatest { index ->
                val soalList = viewModel.daftarSoal.value
                if (soalList.isNotEmpty() && index >= 0 && index < soalList.size) {
                    displaySoal(soalList[index])
                    updateNavigationButtons(index, soalList.size)
                    updateNomorSoalStyles(index)
                }
            }
        }
        lifecycleScope.launch {
            viewModel.jawabanMap.collectLatest {
                if (gridNomorSoal.childCount > 0) {
                    updateNomorSoalStyles(viewModel.currentSoalIndex.value)
                }
            }
        }
    }

    private fun displaySoal(soal: Soal) {
        textPertanyaan.text = soal.pertanyaan
        val tvNoSoal = findViewById<TextView>(R.id.text_no_soal)
        val index = viewModel.currentSoalIndex.value
        tvNoSoal.text = "Soal No. ${index + 1}"
        renderPilihanJawaban(soal)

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
            if (!teks.isNullOrEmpty()) {
                val radioButton = RadioButton(this).apply {
                    id = View.generateViewId()
                    text = "$pilihan. $teks"
                    textSize = 16f
                    setPadding(32, 32, 32, 32)
                    layoutParams = RadioGroup.LayoutParams(
                        RadioGroup.LayoutParams.MATCH_PARENT,
                        RadioGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 0, 0, 24)
                    }
                    background = ContextCompat.getDrawable(context, R.drawable.bg_choice_selector)
                    buttonDrawable = null
                    isChecked = pilihan == jawabanTersimpan
                    setOnClickListener {
                        viewModel.saveJawaban(soal.soal_id, pilihan)
                    }
                }
                radioGroupJawaban.addView(radioButton)
            }
        }
    }

    private fun updateNavigationButtons(currentIndex: Int, totalSoal: Int) {
        buttonSebelumnya.isEnabled = currentIndex > 0
        if (currentIndex == totalSoal - 1) {
            buttonSelanjutnya.visibility = View.GONE
            buttonKumpulkan.visibility = View.VISIBLE
        } else {
            buttonSelanjutnya.visibility = View.VISIBLE
            buttonSelanjutnya.isEnabled = true
            buttonKumpulkan.visibility = View.GONE
        }
    }

    private fun renderNomorSoalGrid(totalSoal: Int) {
        gridNomorSoal.removeAllViews()
        val COLUMN_COUNT = 5 // Kembali ke 5 agar tombol terlihat wajar di layar HP
        gridNomorSoal.columnCount = COLUMN_COUNT

        for (i in 0 until totalSoal) {
            val nomor = i + 1
            val params = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                setMargins(8, 8, 8, 8)
            }

            val nomorButton = TextView(this).apply {
                text = nomor.toString()
                gravity = android.view.Gravity.CENTER
                textSize = 14f
                setPadding(16, 16, 16, 16)
                background = ContextCompat.getDrawable(context, R.drawable.nomor_soal_default)
                setOnClickListener { viewModel.setCurrentSoalIndex(i) }
            }
            gridNomorSoal.addView(nomorButton, params)
        }
        updateNomorSoalStyles(viewModel.currentSoalIndex.value)
    }

    private fun updateNomorSoalStyles(currentIndex: Int) {
        val jawabanMap = viewModel.jawabanMap.value
        val soalList = viewModel.daftarSoal.value

        for (i in 0 until gridNomorSoal.childCount) {
            val textView = gridNomorSoal.getChildAt(i) as TextView
            val soalId = soalList.getOrNull(i)?.soal_id ?: 0
            val isCurrent = i == currentIndex
            val isAnswered = jawabanMap[soalId]?.jawabanPilihan != null

            val drawableResId = when {
                isCurrent -> R.drawable.nomor_soal_active
                isAnswered -> R.drawable.nomor_soal_answered
                else -> R.drawable.nomor_soal_default
            }
            textView.background = ContextCompat.getDrawable(this, drawableResId)
            val textColor = if (isCurrent || isAnswered) android.R.color.white else android.R.color.black
            textView.setTextColor(ContextCompat.getColor(this, textColor))
        }
    }

    private fun startTimer(waktuSelesaiStr: String) {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val now = LocalDateTime.now()
        val waktuSelesai: LocalDateTime? = try {
            LocalDateTime.parse(waktuSelesaiStr.trim(), formatter)
        } catch (e: Exception) { null }

        if (waktuSelesai == null) {
            textSisaWaktu.text = "Error Waktu"
            return
        }

        val durationMillis = java.time.Duration.between(now, waktuSelesai).toMillis()
        countDownTimer?.cancel()

        if (durationMillis <= 0) {
            textSisaWaktu.text = "Waktu Habis"
            submitUjian(manualSubmit = false)
            return
        }

        countDownTimer = object : CountDownTimer(durationMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val h = totalSeconds / 3600
                val m = (totalSeconds % 3600) / 60
                val s = totalSeconds % 60
                textSisaWaktu.text = String.format("⏳ Sisa Waktu: %02d:%02d:%02d", h, m, s)
            }
            override fun onFinish() {
                textSisaWaktu.text = "Waktu Habis"
                submitUjian(manualSubmit = false)
            }
        }.start()
    }

    // --- MODIFIKASI SUBMIT UJIAN ---
    private fun submitUjian(manualSubmit: Boolean) {
        // Cegah submit ganda
        if (isUjianSelesai) return
        isUjianSelesai = true // Set flag selesai

        // Stop timer
        countDownTimer?.cancel()

        // Hentikan Screen Pinning
        try {
            stopLockTask()
        } catch (e: Exception) {}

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
                // Tampilkan loading jika manual, jika auto-submit (karena keluar app) proses di background
                if (manualSubmit) {
                    Toast.makeText(this@UjianActivity, "Mengumpulkan jawaban...", Toast.LENGTH_SHORT).show()
                }

                val response = RetrofitClient.instance.submitUjian(submitBody)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val result = response.body()!!.data
                    val intent = Intent(this@UjianActivity, PostUjianActivity::class.java).apply {
                        putExtra("NILAI_AKHIR", result!!.nilai_akhir.toString())
                        putExtra("JUMLAH_BENAR", result.jumlah_benar.toString())
                        putExtra("HASIL_UJIAN_ID", hasilUjianId)
                        putExtra("SISWA_ID", siswaId)
                    }
                    startActivity(intent)
                    finish()
                } else {
                    // Jika gagal submit saat auto-exit, kita tetap finish agar siswa tidak bisa lanjut
                    if (!manualSubmit) {
                        finish()
                    } else {
                        isUjianSelesai = false // Reset flag jika gagal karena koneksi (agar bisa coba lagi)
                        Toast.makeText(this@UjianActivity, "Gagal Mengumpulkan: ${response.message()}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                if (!manualSubmit) {
                    finish()
                } else {
                    isUjianSelesai = false
                    Toast.makeText(this@UjianActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        // Pastikan Lock Task berhenti saat activity hancur
        try { stopLockTask() } catch (e: Exception) {}
    }
}
