    package com.example.ujiansmp4

    import android.content.Context
    import android.graphics.Typeface
    import android.os.Bundle
    import android.view.LayoutInflater
    import android.view.View
    import android.widget.Button
    import android.widget.LinearLayout
    import android.widget.TextView
    import androidx.appcompat.app.AppCompatActivity
    import androidx.cardview.widget.CardView
    import androidx.core.content.ContextCompat
    import androidx.lifecycle.ViewModelProvider
    import androidx.lifecycle.lifecycleScope
    import com.example.ujiansmp4.model.Siswa
    import com.example.ujiansmp4.model.Ujian
    import com.example.ujiansmp4.viewmodel.UjianViewModel
    import com.google.gson.Gson
    import kotlinx.coroutines.flow.collectLatest
    import kotlinx.coroutines.launch
    import java.time.LocalDateTime
    import java.time.format.DateTimeFormatter
    import java.lang.Exception
    import android.os.CountDownTimer
    import android.content.Intent

    class HomeActivity : AppCompatActivity() {

        private lateinit var viewModel: UjianViewModel
        private lateinit var siswa: Siswa

        private var hasilUjianId: Int = 0

        // View Containers
        private lateinit var cardStudentInfo: CardView
        private lateinit var containerActiveExam: LinearLayout
        private lateinit var containerUpcomingList: LinearLayout // BARU: Container daftar item Upcoming
        private lateinit var containerPreviousList: LinearLayout // BARU: Container daftar item Previous
        private lateinit var cardBankSoal: CardView

        // TextViews for Student Info (Binding langsung ke elemen di dalam CardView)
        private lateinit var textNamaSiswa: TextView
        private lateinit var textKelasSiswa: TextView
        private lateinit var textNisnSiswa: TextView

        private var activeTimer: CountDownTimer? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContentView(R.layout.activity_home)

            // 1. Ambil Data Siswa
            val siswaJson = intent.getStringExtra("SISWA_DATA")
            if (siswaJson == null) {
                finish()
                return
            }
            siswa = Gson().fromJson(siswaJson, Siswa::class.java)

            // 2. Inisialisasi ViewModel dan Views
            viewModel = ViewModelProvider(this).get(UjianViewModel::class.java)

            // Binding Card Containers
            cardStudentInfo = findViewById(R.id.card_student_info)
            containerActiveExam = findViewById(R.id.container_active_exam)

            // Binding Container Lists
            containerUpcomingList = findViewById(R.id.container_upcoming_list)
            containerPreviousList = findViewById(R.id.container_previous_list)
            cardBankSoal = findViewById(R.id.card_bank_soal_placeholder)

            // 3. Setup Info Siswa (Inflate Layout dan Binding TextViews)
            val studentInfoLayout = LayoutInflater.from(this).inflate(R.layout.card_student_info_content, cardStudentInfo, false)
            cardStudentInfo.addView(studentInfoLayout)

            textNamaSiswa = studentInfoLayout.findViewById(R.id.text_nama_siswa)
            textKelasSiswa = studentInfoLayout.findViewById(R.id.text_kelas_siswa)
            textNisnSiswa = studentInfoLayout.findViewById(R.id.text_nisn_siswa)

            // Tampilkan data Siswa
            displayStudentInfo(siswa)

            // 4. Muat Data Ujian
            viewModel.loadUjian(siswa.kelas_id)

            // 5. Observe Data Ujian
            setupBottomNavigation()
            observeUjianData()
        }


        // --- HELPER FUNCTIONS ---
        private fun getNamaKelas(kelasId: Int): String {
            return when (kelasId) {
                1 -> "VII"
                2 -> "VIII"
                3 -> "IX"
                else -> kelasId.toString()
            }
        }

        private fun getUjianStatus(mulaiStr: String, selesaiStr: String): Pair<String, Int> {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val now = LocalDateTime.now()
            val mulai: LocalDateTime? = try { LocalDateTime.parse(mulaiStr, formatter) } catch (e: Exception) { null }
            val selesai: LocalDateTime? = try { LocalDateTime.parse(selesaiStr, formatter) } catch (e: Exception) { null }

            if (mulai == null || selesai == null) return Pair("Data Invalid", android.R.color.black)

            return when {
                now.isBefore(mulai) -> Pair("Akan Datang", android.R.color.holo_blue_dark)
                now.isAfter(selesai) -> Pair("Telah Berlalu", android.R.color.holo_red_dark)
                else -> Pair("Sedang Aktif", android.R.color.holo_green_dark)
            }
        }

        // --- RENDERING SISWA INFO ---
        private fun displayStudentInfo(siswa: Siswa) {
            textNamaSiswa.text = siswa.nama_lengkap
            textKelasSiswa.text = getNamaKelas(siswa.kelas_id)
            textNisnSiswa.text = siswa.nisn
        }


        // --- RENDERING DATA UJIAN ---

        private fun observeUjianData() {
            lifecycleScope.launch {
                viewModel.daftarUjian.collectLatest { ujianList ->
                    // Bersihkan container sebelum mengisi ulang
                    containerActiveExam.removeAllViews()
                    containerUpcomingList.removeAllViews()
                    containerPreviousList.removeAllViews()

                    // Filter data
                    val activeUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Sedang Aktif" }
                    val upcomingUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Akan Datang" }
                    val previousUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Telah Berlalu" }

                    // 1. Render Ujian Aktif
                    if (activeUjian.isNotEmpty()) {
                        renderActiveExamCard(activeUjian.first())
                    } else {
                        val textView = TextView(this@HomeActivity).apply {
                            text = "Tidak ada ujian yang sedang berlangsung saat ini."
                            setPadding(16, 16, 16, 16)
                        }
                        containerActiveExam.addView(textView)
                    }

                    // 2. Render Ujian Akan Datang
                    if (upcomingUjian.isNotEmpty()) {
                        renderUpcomingExams(upcomingUjian)
                    } else {
                        val textView = TextView(this@HomeActivity).apply {
                            text = "Tidak ada ujian yang akan datang."
                            setPadding(16, 16, 16, 16)
                        }
                        containerUpcomingList.addView(textView)
                    }

                    // 3. Render Ujian Sebelumnya
                    if (previousUjian.isNotEmpty()) {
                        renderPreviousExams(previousUjian)
                    } else {
                        val textView = TextView(this@HomeActivity).apply {
                            text = "Tidak ada riwayat ujian."
                            setPadding(16, 16, 16, 16)
                        }
                        containerPreviousList.addView(textView)
                    }
                }
                viewModel.daftarUjian.collectLatest { ujianList ->
                    // Bersihkan container sebelum mengisi ulang
                    containerActiveExam.removeAllViews()
                    containerUpcomingList.removeAllViews()
                    containerPreviousList.removeAllViews()

                    try {
                        // Filter data
                        val activeUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Sedang Aktif" }
                        val upcomingUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Akan Datang" }
                        val previousUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Telah Berlalu" }

                        // 1. Render Ujian Aktif
                        if (activeUjian.isNotEmpty()) {
                            renderActiveExamCard(activeUjian.first())
                        } else {
                            // ... (Tampilkan pesan "Tidak ada ujian yang sedang berlangsung") ...
                        }

                        // ... (Logika rendering Upcoming dan Previous) ...

                    } catch (e: Exception) {
                        // Tampilkan pesan error di layar atau logcat
                        val textViewError = TextView(this@HomeActivity).apply {
                            text = "Error Data Ujian: ${e.message}"
                            setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
                            setPadding(16, 16, 16, 16)
                        }
                        containerActiveExam.addView(textViewError)
                        // Log the full stack trace for debugging
                        e.printStackTrace()
                    }
                }
            }
        }

        private fun renderActiveExamCard(ujian: Ujian) {
            val inflater = LayoutInflater.from(this)
            // Memuat card_active_exam.xml (yang sudah Anda desain)
            val cardView = inflater.inflate(R.layout.card_active_exam, containerActiveExam, false) as CardView
            val textViewTimer = cardView.findViewById<TextView>(R.id.text_sisa_waktu_realtime)
            val buttonMulai = cardView.findViewById<Button>(R.id.button_mulai_active)

            // BINDING KE ID BARU dari card_active_exam.xml
            cardView.findViewById<TextView>(R.id.text_mapel_active).text = ujian.nama_mapel
            cardView.findViewById<TextView>(R.id.text_nama_ujian_active).text = ujian.nama_ujian

            cardView.findViewById<TextView>(R.id.text_tanggal_active).text = ujian.waktu_mulai.substringBefore(' ')
            cardView.findViewById<TextView>(R.id.text_jam_mulai_active).text = ujian.waktu_mulai.substringAfter(' ')
            cardView.findViewById<TextView>(R.id.text_jam_selesai_active).text = ujian.waktu_selesai.substringAfter(' ')

            cardView.findViewById<TextView>(R.id.text_jenis_active).text = ujian.jenis_ujian

            cardView.findViewById<Button>(R.id.button_mulai_active).setOnClickListener {
                buttonMulai.setOnClickListener {
                    // 1. Ambil ID Siswa yang sudah ada di properti kelas HomeActivity
                    // Asumsi: model Siswa memiliki properti 'id' (Int)
                    val siswaId = siswa.id // ATAU siswa.siswa_id, tergantung model Anda. Kita asumsikan 'id'.
                    val ujianJson = Gson().toJson(ujian)

                    val intent = Intent(this, PreUjianActivity::class.java).apply {
                        putExtra("UJIAN_DATA", ujianJson)
                        putExtra("SISWA_ID", siswaId) // <-- KIRIMKAN SISWA ID DI SINI
                    }
                    startActivity(intent)
                }

            }

            // Catatan: Logic timer (text_sisa_waktu) harus diimplementasikan secara terpisah.
            startTimer(ujian, textViewTimer)
            containerActiveExam.addView(cardView)
        }

        private fun renderUpcomingExams(upcomingUjian: List<Ujian>) {
            val inflater = LayoutInflater.from(this)

            upcomingUjian.forEach { ujian ->
                // Menggunakan layout item_ujian_detail (Layout daftar ujian)
                val cardUjian = inflater.inflate(R.layout.item_ujian_detail, containerUpcomingList, false) as CardView

                // BINDING KE ID BARU dari item_ujian_detail.xml
                cardUjian.findViewById<TextView>(R.id.text_mapel_item).text = ujian.nama_mapel
                cardUjian.findViewById<TextView>(R.id.text_nama_ujian_item).text = ujian.nama_ujian
                cardUjian.findViewById<TextView>(R.id.text_tanggal_item).text = ujian.waktu_mulai.substringBefore(' ')
                cardUjian.findViewById<TextView>(R.id.text_jam_mulai_item).text = ujian.waktu_mulai.substringAfter(' ')
                cardUjian.findViewById<TextView>(R.id.text_jam_selesai_item).text = ujian.waktu_selesai.substringAfter(' ')
                cardUjian.findViewById<TextView>(R.id.text_jenis_item).text = ujian.jenis_ujian

                containerUpcomingList.addView(cardUjian)
            }
        }

        private fun renderPreviousExams(previousUjian: List<Ujian>) {
            val inflater = LayoutInflater.from(this)

            previousUjian.forEach { ujian ->
                // Menggunakan layout item_ujian_detail (Layout daftar ujian)
                val cardUjian = inflater.inflate(R.layout.item_ujian_detail, containerPreviousList, false) as CardView

                // BINDING KE ID BARU dari item_ujian_detail.xml
                cardUjian.findViewById<TextView>(R.id.text_mapel_item).text = ujian.nama_mapel
                cardUjian.findViewById<TextView>(R.id.text_nama_ujian_item).text = ujian.nama_ujian
                cardUjian.findViewById<TextView>(R.id.text_tanggal_item).text = ujian.waktu_selesai.substringBefore(' ')
                cardUjian.findViewById<TextView>(R.id.text_jam_mulai_item).text = ujian.waktu_mulai.substringAfter(' ')
                cardUjian.findViewById<TextView>(R.id.text_jam_selesai_item).text = ujian.waktu_selesai.substringAfter(' ')
                cardUjian.findViewById<TextView>(R.id.text_jenis_item).text = ujian.jenis_ujian

                // Marker untuk ujian yang sudah selesai (Tampilan redup)
                cardUjian.alpha = 0.6f

                containerPreviousList.addView(cardUjian)
            }
        }

        private fun startTimer(ujian: Ujian, textViewTimer: TextView) {
            // 1. Definisikan format tanggal/waktu
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val now = LocalDateTime.now()

            // 2. Parse waktu selesai ujian
            val waktuSelesai: LocalDateTime? = try {
                LocalDateTime.parse("${ujian.waktu_selesai.substringBefore(' ')} ${ujian.waktu_selesai.substringAfter(' ')}", formatter)
            } catch (e: Exception) {
                null
            }

            if (waktuSelesai == null) {
                textViewTimer.text = "Error Waktu"
                return
            }

            // 3. Hitung selisih waktu dalam milidetik
            val durationMillis = java.time.Duration.between(now, waktuSelesai).toMillis()

            // Jika durasi negatif (ujian sudah lewat), jangan mulai timer
            if (durationMillis <= 0) {
                textViewTimer.text = "Waktu Habis"
                return
            }

            // 4. Inisialisasi CountDownTimer
            activeTimer?.cancel() // Batalkan timer yang sedang berjalan jika ada
            activeTimer = object : CountDownTimer(durationMillis, 1000) {

                override fun onTick(millisUntilFinished: Long) {
                    // Konversi milidetik ke format HH:MM:SS
                    val totalSeconds = millisUntilFinished / 1000
                    val hours = totalSeconds / 3600
                    val minutes = (totalSeconds % 3600) / 60
                    val seconds = totalSeconds % 60

                    // Format output
                    val timeString = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                    textViewTimer.text = "sisa waktu: $timeString"
                }

                override fun onFinish() {
                    textViewTimer.text = "Waktu Habis"
                    // TODO: Logika otomatis submit/tutup ujian di sini
                }
            }.start()
        }

        private fun setupBottomNavigation() {
            // Referensi ke View yang ada di XML
            val scrollViewDashboard = findViewById<View>(R.id.scroll_view_dashboard)
            val fragmentContainer = findViewById<View>(R.id.fragment_container)
            val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)

            bottomNav.setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.nav_dashboard -> {
                        // JIKA KLIK DASHBOARD:
                        // Tampilkan ScrollView, Sembunyikan Fragment Container
                        scrollViewDashboard.visibility = View.VISIBLE
                        fragmentContainer.visibility = View.GONE
                        true
                    }
                    R.id.nav_nilai -> {
                        // JIKA KLIK NILAI:
                        // Sembunyikan ScrollView, Tampilkan Fragment Container
                        scrollViewDashboard.visibility = View.GONE
                        fragmentContainer.visibility = View.VISIBLE

                        // Muat Fragment Nilai
                        val fragment = com.example.ujiansmp4.fragment.NilaiFragment()

                        // PENTING: Kita harus kirim ID Siswa & Kelas ke Fragment agar bisa load data
                        val bundle = Bundle()
                        bundle.putInt("SISWA_ID", siswa.id)
                        bundle.putInt("KELAS_ID", siswa.kelas_id)
                        fragment.arguments = bundle

                        // Masukkan fragment ke dalam container
                        supportFragmentManager.beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .commit()
                        true
                    }
                    R.id.nav_profil -> {
                        // --- BAGIAN INI YANG KITA UPDATE ---

                        // 1. Atur Visibilitas (Sama seperti Nilai)
                        scrollViewDashboard.visibility = View.GONE
                        fragmentContainer.visibility = View.VISIBLE

                        // 2. Muat ProfilFragment
                        val fragment = com.example.ujiansmp4.fragment.ProfilFragment()

                        // 3. Kirim Data ID Siswa
                        val bundle = Bundle()
                        bundle.putInt("SISWA_ID", siswa.id)
                        fragment.arguments = bundle

                        // 4. Tampilkan Fragment
                        supportFragmentManager.beginTransaction()
                            .replace(R.id.fragment_container, fragment)
                            .commit()

                        true
                    }
                    else -> false
                }
            }
        }
    }