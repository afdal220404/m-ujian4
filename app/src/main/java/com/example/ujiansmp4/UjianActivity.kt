package com.example.ujiansmp4

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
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
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import org.json.JSONObject

class UjianActivity : AppCompatActivity() {

    private lateinit var tvTipeSoalLabel: TextView
    private lateinit var tvInstruksiSoal: TextView

    private var selectedLeftView: LinearLayout? = null

    private var selectedLeftKey: String? = null
    private val matchColors = listOf(
        Color.parseColor("#F44336"), // Merah
        Color.parseColor("#2196F3"), // Biru
        Color.parseColor("#4CAF50"), // Hijau
        Color.parseColor("#FF9800"), // Oranye
        Color.parseColor("#9C27B0")  // Ungu
    )
    private lateinit var overlayDialog: android.widget.FrameLayout
    private lateinit var overlayContent: View

    private lateinit var containerJawaban: android.widget.FrameLayout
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
    private lateinit var buttonSebelumnya: Button
    private lateinit var buttonSelanjutnya: Button
    private lateinit var buttonKumpulkan: Button

    // Flag status ujian
    private var isUjianSelesai = false
    private var isPollingActive = true
    private var jenisUjian: String = ""
    private var namaUjian: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ujian)

        // Blokir Tombol Back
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
        jenisUjian = intent.getStringExtra("JENIS_UJIAN") ?: ""
        namaUjian  = intent.getStringExtra("NAMA_UJIAN")  ?: ""

        if (ujianId == 0 || siswaId == 0) {
            Toast.makeText(this, "Error: Data Ujian atau Siswa tidak lengkap.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        overlayDialog = findViewById(R.id.layout_overlay_dialog)
        overlayContent = findViewById(R.id.content_dialog)

        // 2. Binding Views
        tvTipeSoalLabel = findViewById(R.id.tv_tipe_soal_label)
        tvInstruksiSoal = findViewById(R.id.tv_instruksi_soal)
        gridNomorSoal = findViewById(R.id.grid_nomor_soal)
        textSisaWaktu = findViewById(R.id.text_sisa_waktu_ujian)
        textPertanyaan = findViewById(R.id.text_pertanyaan)
        imageViewSoalGambar = findViewById(R.id.image_soal)
        buttonSebelumnya = findViewById(R.id.button_sebelumnya)
        buttonSelanjutnya = findViewById(R.id.button_selanjutnya)
        buttonKumpulkan = findViewById(R.id.button_kumpulkan)
        containerJawaban = findViewById(R.id.container_jawaban_dinamis)
        val btnToggleGrid = findViewById<ImageView>(R.id.btn_toggle_grid)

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

        // Setup Listeners
        buttonSebelumnya.setOnClickListener { viewModel.showPreviousSoal() }
        buttonSelanjutnya.setOnClickListener { viewModel.showNextSoal() }
        buttonKumpulkan.setOnClickListener { validasiDanKumpulkan() }
    }

    private fun validasiDanKumpulkan() {
        val daftarSoal = viewModel.daftarSoal.value
        val jawabanMap = viewModel.jawabanMap.value

        val belumDijawab = ArrayList<Int>()
        daftarSoal.forEachIndexed { index, soal ->
            val jawaban = jawabanMap[soal.soal_id]?.jawabanPilihan
            if (jawaban.isNullOrEmpty()) {
                belumDijawab.add(index + 1)
            }
        }

        if (belumDijawab.isNotEmpty()) {
            val pesan = "Anda tidak dapat mengumpulkan ujian karena masih ada soal yang kosong.\n\n" +
                    "Nomor: " + belumDijawab.joinToString(", ") +
                    ".\n\nSilakan lengkapi terlebih dahulu."

            showCustomDialog(
                tipe = "warning",
                judul = "Jawaban Belum Lengkap",
                pesan = pesan,
                teksTombolYa = "OK, Lengkapi",
                aksiYa = { viewModel.setCurrentSoalIndex(belumDijawab.first() - 1) },
                teksTombolBatal = "",
                aksiBatal = {}
            )
        } else {
            showCustomDialog(
                tipe = "confirm",
                judul = "Kumpulkan Ujian?",
                pesan = "Apakah Anda yakin ingin mengakhiri ujian ini? Jawaban tidak dapat diubah setelah dikumpulkan.",
                teksTombolYa = "Kumpulkan",
                aksiYa = { submitUjian(manualSubmit = true) },
                teksTombolBatal = "Batal",
                aksiBatal = {}
            )
        }
    }

    private fun showCustomDialog(tipe: String, judul: String, pesan: String, teksTombolYa: String, aksiYa: () -> Unit, teksTombolBatal: String, aksiBatal: () -> Unit) {
        val imgIcon = overlayContent.findViewById<ImageView>(R.id.img_dialog_icon)
        val tvTitle = overlayContent.findViewById<TextView>(R.id.tv_dialog_title)
        val tvMessage = overlayContent.findViewById<TextView>(R.id.tv_dialog_message)
        val btnYa = overlayContent.findViewById<Button>(R.id.btn_dialog_ya)
        val btnBatal = overlayContent.findViewById<Button>(R.id.btn_dialog_batal)

        tvTitle.text = judul
        tvMessage.text = pesan
        btnYa.text = teksTombolYa

        if (teksTombolBatal.isEmpty()) {
            btnBatal.visibility = View.GONE
        } else {
            btnBatal.visibility = View.VISIBLE
            btnBatal.text = teksTombolBatal
        }

        if (tipe == "warning") {
            imgIcon.setImageResource(R.drawable.ic_error)
            imgIcon.setColorFilter(android.graphics.Color.parseColor("#FF9800"))
            btnYa.setBackgroundColor(android.graphics.Color.parseColor("#FF9800"))
        } else {
            imgIcon.setImageResource(R.drawable.ic_done)
            imgIcon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary))
            btnYa.setBackgroundColor(ContextCompat.getColor(this, R.color.colorPrimary))
        }

        overlayDialog.visibility = View.VISIBLE

        btnYa.setOnClickListener {
            overlayDialog.visibility = View.GONE
            aksiYa()
        }
        btnBatal.setOnClickListener {
            overlayDialog.visibility = View.GONE
            aksiBatal()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        try { startLockTask() } catch (e: Exception) {}
    }

    /**
     * Dipanggil ketika aplikasi kehilangan fokus (misalnya panel Recents muncul
     * akibat kombinasi tombol Back + Recents).
     * Segera tutup panel sistem dan kembalikan aplikasi ke layar penuh.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // Pastikan UI tetap fullscreen saat fokus kembali
            hideSystemUI()
        } else if (!isUjianSelesai) {
            // Tutup panel Recents / notifikasi yang muncul
            val closeDialogs = Intent("android.intent.action.CLOSE_SYSTEM_DIALOGS")
            @Suppress("DEPRECATION")
            sendBroadcast(closeDialogs)

            // Langsung kembalikan aplikasi ke foreground
            val bringBack = Intent(this, UjianActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(bringBack)
        }
    }

    /**
     * Lapis kedua: dipicu jika app berhasil berpindah ke background.
     * Langsung kembalikan ke foreground.
     */
    override fun onStop() {
        super.onStop()
        if (!isUjianSelesai) {
            val bringBack = Intent(this, UjianActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(bringBack)
        }
    }

    /**
     * Lapis ketiga: dipanggil saat tombol Home atau kombinasi tertentu ditekan.
     * Tidak submit otomatis, hanya kembalikan ke foreground.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isUjianSelesai) {
            val bringBack = Intent(this, UjianActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(bringBack)
        }
    }

    private fun hideSystemUI() {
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
                            startDurationPolling()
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
        updateInfoSoal(soal.tipe)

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
        containerJawaban.removeAllViews()
        when (soal.tipe) {
            "pilihan_ganda" -> renderTipePG(soal)
            "benar_salah" -> renderTipeBenarSalah(soal)
            "jawaban_ganda" -> renderTipeCheckbox(soal)
            "menjodohkan" -> renderTipeMatching(soal)
            else -> renderTipePG(soal)
        }
    }

    // ==========================================
    // RENDER PILIHAN GANDA (1 Jawaban)
    // ==========================================
    private fun renderTipePG(soal: Soal) {
        val view = layoutInflater.inflate(R.layout.layout_soal_pg, containerJawaban, false)
        val container = view.findViewById<LinearLayout>(R.id.ll_pilihan_ganda)
        container.removeAllViews()

        val jawabanTersimpan = viewModel.getJawabanForSoal(soal.soal_id)
        val opsiData = viewModel.getShuffledOptions(soal)

        val optionViews = mutableListOf<LinearLayout>()

        opsiData.forEach { (key, text, imageUrl) ->
            val itemView = createOptionView(key, text, imageUrl, key == jawabanTersimpan, false) { selector ->
                // Reset radio lain
                optionViews.forEach { (it.getChildAt(0) as RadioButton).isChecked = false }
                selector.isChecked = true
                viewModel.saveJawaban(soal.soal_id, key)
                updateNomorSoalStyles(viewModel.currentSoalIndex.value)
            }
            optionViews.add(itemView)
            container.addView(itemView)
        }
        containerJawaban.addView(view)
    }

    // ==========================================
    // RENDER BENAR / SALAH KOMPLEKS
    // ==========================================
    private fun renderTipeBenarSalah(soal: Soal) {
        val view = layoutInflater.inflate(R.layout.layout_soal_checkbox, containerJawaban, false)
        val linearLayout = view.findViewById<LinearLayout>(R.id.ll_checkbox_container)

        val dataSoalStr = soal.data_soal?.trim()
        if (!dataSoalStr.isNullOrEmpty() && dataSoalStr != "null" && dataSoalStr.startsWith("{")) {
            try {
                val jsonObject = JSONObject(dataSoalStr)
                val pernyataanArray = jsonObject.optJSONArray("pernyataan")
                val savedMap = viewModel.getJawabanMatching(soal.soal_id).toMutableMap()

                if (pernyataanArray != null) {
                    for (i in 0 until pernyataanArray.length()) {
                        val item = pernyataanArray.getJSONObject(i)
                        val textPernyataan = item.optString("text", "")
                        val imagePernyataan = item.optString("gambar", "")

                        val cleanText = if (textPernyataan == "null") "" else textPernyataan.trim()
                        val cleanGambar = if (imagePernyataan == "null") "" else imagePernyataan.trim()

                        if (cleanText.isEmpty() && cleanGambar.isEmpty()) continue

                        val indexStr = i.toString()

                        val rowContainer = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 32) }
                            background = ContextCompat.getDrawable(context, R.drawable.bg_option_selector)
                            setPadding(24, 24, 24, 24)
                        }

                        // Menampilkan Gambar Pernyataan
                        if (cleanGambar.isNotEmpty()) {
                            val iv = ImageView(this).apply {
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16) }
                                scaleType = ImageView.ScaleType.FIT_START
                                adjustViewBounds = true
                            }
                            Glide.with(this).load(cleanGambar).into(iv)
                            rowContainer.addView(iv)
                        }

                        // Menampilkan Teks Pernyataan
                        if (cleanText.isNotEmpty()) {
                            val tvText = TextView(this).apply {
                                text = cleanText
                                textSize = 16f
                                setTextColor(Color.BLACK)
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16) }
                            }
                            rowContainer.addView(tvText)
                        }

                        // Tombol Toggle
                        val toggleGroup = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 2f }
                        val btnBenar = createToggleButton("BENAR")
                        val btnSalah = createToggleButton("SALAH")

                        fun updateUI(pilihan: String?) {
                            if (pilihan == "TRUE") {
                                styleActive(btnBenar, Color.parseColor("#4CAF50")); styleInactive(btnSalah)
                            } else if (pilihan == "FALSE") {
                                styleActive(btnSalah, Color.parseColor("#F44336")); styleInactive(btnBenar)
                            } else {
                                styleInactive(btnBenar); styleInactive(btnSalah)
                            }
                        }

                        btnBenar.setOnClickListener { savedMap[indexStr] = "TRUE"; viewModel.saveJawaban(soal.soal_id, savedMap); updateUI("TRUE") }
                        btnSalah.setOnClickListener { savedMap[indexStr] = "FALSE"; viewModel.saveJawaban(soal.soal_id, savedMap); updateUI("FALSE") }
                        updateUI(savedMap[indexStr])

                        toggleGroup.addView(btnBenar)
                        toggleGroup.addView(btnSalah)
                        rowContainer.addView(toggleGroup)
                        linearLayout.addView(rowContainer)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        containerJawaban.addView(view)
    }

    private fun createToggleButton(label: String): Button {
        return Button(this).apply {
            text = label
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 8, 0)
            }
            background = ContextCompat.getDrawable(context, R.drawable.bg_option_selector)
            setTextColor(Color.DKGRAY)
        }
    }

    private fun styleActive(btn: Button, color: Int) {
        btn.setBackgroundColor(color)
        btn.setTextColor(Color.WHITE)
    }

    private fun styleInactive(btn: Button) {
        btn.setBackgroundColor(Color.parseColor("#E0E0E0"))
        btn.setTextColor(Color.parseColor("#757575"))
    }

    // ==========================================
    // RENDER JAWABAN GANDA (CHECKBOX)
    // ==========================================
    private fun renderTipeCheckbox(soal: Soal) {
        val view = layoutInflater.inflate(R.layout.layout_soal_checkbox, containerJawaban, false)
        val container = view.findViewById<LinearLayout>(R.id.ll_checkbox_container)

        val currentSelection = viewModel.getJawabanCheckbox(soal.soal_id).toMutableList()
        val opsiData = viewModel.getShuffledOptions(soal)

        opsiData.forEach { (key, text, imageUrl) ->
            val itemView = createOptionView(key, text, imageUrl, currentSelection.contains(key), true) { selector ->
                val isChecked = !selector.isChecked
                selector.isChecked = isChecked
                if (isChecked && !currentSelection.contains(key)) currentSelection.add(key)
                else if (!isChecked) currentSelection.remove(key)

                viewModel.saveJawaban(soal.soal_id, currentSelection)
                updateNomorSoalStyles(viewModel.currentSoalIndex.value)
            }
            container.addView(itemView)
        }
        containerJawaban.addView(view)
    }

    // ==========================================
    // RENDER MENJODOHKAN (ID Based)
    // ==========================================
    // Deklarasi global di bagian atas class: private var selectedLeftView: LinearLayout? = null
    private fun renderTipeMatching(soal: Soal) {
        val view = layoutInflater.inflate(R.layout.layout_soal_matching, containerJawaban, false)
        val leftContainer = view.findViewById<LinearLayout>(R.id.ll_matching_left)
        val rightContainer = view.findViewById<LinearLayout>(R.id.ll_matching_right)
        val lineView = view.findViewById<com.example.ujiansmp4.utils.MatchLineView>(R.id.match_line_view)

        // Ubah Tipe Variabel Global jika sebelumnya TextView
        selectedLeftView = null
        selectedLeftKey = null
        lineView.clear()

        val dataSoalStr = soal.data_soal?.trim()
        if (!dataSoalStr.isNullOrEmpty() && dataSoalStr != "null" && dataSoalStr.startsWith("{")) {
            try {
                val jsonObject = JSONObject(dataSoalStr)
                val matchesArray = jsonObject.optJSONArray("matches")
                if (matchesArray != null && matchesArray.length() > 0) {
                    val savedMap = viewModel.getJawabanMatching(soal.soal_id).toMutableMap()

                    // Map menjadi Triple(ID Unik, Text, Gambar)
                    val leftItems = mutableListOf<Triple<String, String, String>>()
                    val rightItems = mutableListOf<Triple<String, String, String>>()

                    for (i in 0 until matchesArray.length()) {
                        val item = matchesArray.getJSONObject(i)
                        val leftText = item.optString("left", "")
                        val leftGambar = item.optString("gambar_left", "")
                        val rightText = item.optString("right", "")
                        val rightGambar = item.optString("gambar_right", "")

                        val cleanLeftText = if (leftText == "null") "" else leftText.trim()
                        val cleanLeftGambar = if (leftGambar == "null") "" else leftGambar.trim()
                        val cleanRightText = if (rightText == "null") "" else rightText.trim()
                        val cleanRightGambar = if (rightGambar == "null") "" else rightGambar.trim()

                        leftItems.add(Triple("L$i", cleanLeftText, cleanLeftGambar))
                        rightItems.add(Triple("R$i", cleanRightText, cleanRightGambar))
                    }
                    rightItems.shuffle()

                    val leftViewsMap = mutableMapOf<String, LinearLayout>()
                    val rightViewsMap = mutableMapOf<String, LinearLayout>()

                    // Render KIRI
                    leftItems.forEach { (id, text, img) ->
                        val viewLeft = createMatchingItemView(text, img)
                        viewLeft.setOnClickListener {
                            leftViewsMap.forEach { (k, v) ->
                                if (!savedMap.containsKey(k)) {
                                    v.background.setTintList(null)
                                    v.background = ContextCompat.getDrawable(this@UjianActivity, R.drawable.bg_option_selector)
                                }
                            }
                            viewLeft.background.setTint(Color.parseColor("#FFD54F"))
                            selectedLeftView = viewLeft
                            selectedLeftKey = id
                        }
                        leftContainer.addView(viewLeft)
                        leftViewsMap[id] = viewLeft
                    }

                    // Render KANAN
                    rightItems.forEach { (id, text, img) ->
                        val viewRight = createMatchingItemView(text, img)
                        viewRight.setOnClickListener {
                            if (selectedLeftKey != null && selectedLeftView != null) {
                                val currentKey = selectedLeftKey!!
                                savedMap[currentKey] = id // Simpan menggunakan ID (L0 = R1)
                                viewModel.saveJawaban(soal.soal_id, savedMap)

                                val color = matchColors[savedMap.keys.indexOf(currentKey) % matchColors.size]

                                selectedLeftView?.background?.setTint(color)
                                selectedLeftView?.let { setTextColorForLayout(it, Color.WHITE) }
                                viewRight.background?.setTint(color)
                                setTextColorForLayout(viewRight, Color.WHITE)

                                redrawLines(lineView, savedMap, leftViewsMap, rightViewsMap)
                                selectedLeftView = null
                                selectedLeftKey = null
                            } else {
                                Toast.makeText(this@UjianActivity, "Pilih opsi di sebelah KIRI terlebih dahulu!", Toast.LENGTH_SHORT).show()
                            }
                        }
                        rightContainer.addView(viewRight)
                        rightViewsMap[id] = viewRight
                    }

                    view.post { redrawLines(lineView, savedMap, leftViewsMap, rightViewsMap) }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        containerJawaban.addView(view)
    }

    private fun redrawLines(
        lineView: com.example.ujiansmp4.utils.MatchLineView,
        savedMap: Map<String, String>,
        leftViews: Map<String, LinearLayout>,
        rightViews: Map<String, LinearLayout>
    ) {
        lineView.clear()
        var index = 0
        for ((leftKey, rightVal) in savedMap) {
            val viewLeft = leftViews[leftKey]
            val viewRight = rightViews[rightVal]

            if (viewLeft != null && viewRight != null) {
                val color = matchColors[index % matchColors.size]
                viewLeft.background.setTint(color)
                setTextColorForLayout(viewLeft, Color.WHITE)
                viewRight.background.setTint(color)
                setTextColorForLayout(viewRight, Color.WHITE)

                val startX = viewLeft.x + viewLeft.width
                val startY = viewLeft.y + (viewLeft.height / 2)
                val parentRight = viewRight.parent as View
                val rightX = parentRight.x + viewRight.x
                val rightY = parentRight.y + viewRight.y + (viewRight.height / 2)

                lineView.addConnection(android.graphics.PointF(startX, startY), android.graphics.PointF(rightX, rightY), color)
            }
            index++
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
        gridNomorSoal.columnCount = 5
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

    private fun submitUjian(manualSubmit: Boolean) {
        if (isUjianSelesai) return
        isUjianSelesai = true
        countDownTimer?.cancel()
        try { stopLockTask() } catch (e: Exception) {}

        val jawabanSiswaList = viewModel.jawabanMap.value.map { entry ->
            JawabanSiswa(
                soalId = entry.key,
                jawabanPilihan = entry.value.jawabanPilihan ?: ""
            )
        }

        val submitBody = SubmitUjianBody(hasil_ujian_id = hasilUjianId, jawaban_siswa = jawabanSiswaList)

        lifecycleScope.launch {
            try {
                if (manualSubmit) Toast.makeText(this@UjianActivity, "Mengumpulkan jawaban...", Toast.LENGTH_SHORT).show()
                val response = RetrofitClient.instance.submitUjian(submitBody)
                if (response.isSuccessful && response.body()?.status == "success") {
                    val result = response.body()?.data
                    if (result == null) {
                        isUjianSelesai = false
                        Toast.makeText(this@UjianActivity, "Gagal: Data hasil tidak diterima.", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val intent = Intent(this@UjianActivity, PostUjianActivity::class.java).apply {
                        putExtra("NILAI_AKHIR",   result.nilai_akhir.toString())
                        putExtra("TOTAL_SOAL",    result.total_soal.toString())
                        putExtra("JUMLAH_BENAR",  result.jumlah_benar.toString())
                        putExtra("HASIL_UJIAN_ID", hasilUjianId)
                        putExtra("SISWA_ID",      siswaId)
                        putExtra("JENIS_UJIAN",   jenisUjian)
                        putExtra("NAMA_UJIAN",    namaUjian)
                    }
                    startActivity(intent)
                    finish()
                } else {
                    if (!manualSubmit) finish()
                    else {
                        isUjianSelesai = false
                        Toast.makeText(this@UjianActivity, "Gagal Mengumpulkan: ${response.message()}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                if (!manualSubmit) finish()
                else {
                    isUjianSelesai = false
                    Toast.makeText(this@UjianActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startDurationPolling() {
        lifecycleScope.launch {
            while (isPollingActive && !isUjianSelesai) {
                delay(30_000) // Polling every 30 seconds
                try {
                    val response = RetrofitClient.instance.getWaktuUjian(ujianId)
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val newEndTime = response.body()?.data?.waktu_selesai
                        if (newEndTime != null && newEndTime != waktuSelesaiStr) {
                            waktuSelesaiStr = newEndTime
                            startTimer(waktuSelesaiStr!!)
                            Toast.makeText(this@UjianActivity, "Durasi ujian diperbarui dari server.", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    // Ignore silently
                }
            }
        }
    }

    private fun updateInfoSoal(tipe: String) {
        when (tipe) {
            "pilihan_ganda" -> {
                tvTipeSoalLabel.text = "Pilihan Ganda"
                tvInstruksiSoal.text = "Pilih satu jawaban yang menurut Anda paling benar."
            }
            "benar_salah" -> {
                tvTipeSoalLabel.text = "Benar / Salah"
                tvInstruksiSoal.text = "Tentukan apakah pernyataan di bawah ini Benar atau Salah."
            }
            "jawaban_ganda" -> {
                tvTipeSoalLabel.text = "Pilihan Ganda Kompleks"
                tvInstruksiSoal.text = "Pilih LEBIH DARI SATU jawaban yang benar (Kotak Centang)."
            }
            "menjodohkan" -> {
                tvTipeSoalLabel.text = "Mencocokkan"
                tvInstruksiSoal.text = "Ketuk butir di KIRI, lalu ketuk pasangannya di KANAN untuk menghubungkan garis."
            }
            else -> {
                tvTipeSoalLabel.text = "Soal Ujian"
                tvInstruksiSoal.text = "Kerjakan soal ini dengan teliti."
            }
        }
    }

    private fun createOptionView(key: String, text: String?, imageUrl: String?, isSelected: Boolean, isCheckbox: Boolean, onClick: (android.widget.CompoundButton) -> Unit): LinearLayout {
        val itemLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24) }
            setPadding(32, 32, 32, 32)
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = ContextCompat.getDrawable(context, R.drawable.bg_option_selector)
        }

        // Indikator (Radio / Checkbox)
        val selectorView = if (isCheckbox) CheckBox(this) else RadioButton(this)
        selectorView.apply {
            isClickable = false // Supaya klik ditangani oleh parent layout
            isChecked = isSelected
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 24, 0) }
        }

        // Wadah Konten (Teks + Gambar)
        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        if (!text.isNullOrEmpty() && text != "-") {
            val tvText = TextView(this).apply {
                this.text = text
                textSize = 16f
                setTextColor(Color.BLACK)
            }
            contentLayout.addView(tvText)
        }

        if (!imageUrl.isNullOrEmpty()) {
            val iv = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 0) }
                scaleType = ImageView.ScaleType.FIT_START
                adjustViewBounds = true
            }
            Glide.with(this@UjianActivity).load(imageUrl).placeholder(R.drawable.ic_loading).into(iv)
            contentLayout.addView(iv)
        }

        itemLayout.addView(selectorView)
        itemLayout.addView(contentLayout)

        itemLayout.setOnClickListener { onClick(selectorView) }
        return itemLayout
    }

    private fun createMatchingItemView(text: String, imageUrl: String?): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 32) }
            gravity = android.view.Gravity.CENTER
            setPadding(24, 24, 24, 24)
            background = ContextCompat.getDrawable(context, R.drawable.bg_option_selector)

            if (!imageUrl.isNullOrEmpty()) {
                val iv = ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(250, 250).apply { setMargins(0, 0, 0, 16) }
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    adjustViewBounds = true
                }
                Glide.with(context).load(imageUrl).into(iv)
                addView(iv)
            }
            if (text.isNotEmpty() && text != "-") {
                val tv = TextView(context).apply {
                    this.text = text
                    textSize = 14f
                    gravity = android.view.Gravity.CENTER
                    setTextColor(Color.BLACK)
                }
                addView(tv)
            }
        }
    }

    private fun setTextColorForLayout(layout: LinearLayout, colorRes: Int) {
        for (i in 0 until layout.childCount) {
            val child = layout.getChildAt(i)
            if (child is TextView) child.setTextColor(colorRes)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isPollingActive = false
        countDownTimer?.cancel()
        try { stopLockTask() } catch (e: Exception) {}
    }
}