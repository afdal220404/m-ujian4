package com.example.ujiansmp4

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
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
import android.widget.ImageView
import com.example.ujiansmp4.utils.ViewUtils

class HomeFragment : Fragment() {

    private var siswa: Siswa? = null
    private lateinit var viewModel: UjianViewModel

    // UI Components
    private lateinit var emptyStateUpcoming: LinearLayout
    private lateinit var containerActive: LinearLayout
    private lateinit var containerUpcoming: LinearLayout
    private lateinit var containerHistory: LinearLayout
    private lateinit var btnBankSoal: CardView
    private lateinit var tvName: TextView
    private lateinit var tvKelas: TextView

    private var activeTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ambil data siswa
        arguments?.let {
            val siswaJson = it.getString("ARG_SISWA_JSON")
            if (siswaJson != null) {
                siswa = Gson().fromJson(siswaJson, Siswa::class.java)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        containerActive = view.findViewById(R.id.container_active_exam_fragment)
        containerUpcoming = view.findViewById(R.id.container_upcoming_fragment)
        containerHistory = view.findViewById(R.id.container_history_fragment)
        btnBankSoal = view.findViewById(R.id.btn_bank_soal)
        tvName = view.findViewById(R.id.tv_greeting_name)
        tvKelas = view.findViewById(R.id.tv_greeting_kelas)

        emptyStateUpcoming = view.findViewById(R.id.empty_state_upcoming)

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        siswa?.let { currentSiswa ->
            tvName.text = "Halo, ${currentSiswa.nama_lengkap}"
            tvKelas.text = "Kelas ${getNamaKelas(currentSiswa.kelas_id)}"

            // Inisialisasi ViewModel
            viewModel = ViewModelProvider(this).get(UjianViewModel::class.java)

            // Panggil Load Data
            viewModel.loadUjian(currentSiswa.kelas_id)

            // Observe Data
            observeUjianData()
        }

        btnBankSoal.setOnClickListener {
            Toast.makeText(context, "Fitur Bank Soal Segera Hadir", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeUjianData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.daftarUjian.collectLatest { ujianList ->
                // Bersihkan tampilan lama agar tidak duplikat
                containerActive.removeAllViews()
                containerUpcoming.removeAllViews()
                containerHistory.removeAllViews()

                // Filter Data
                val activeUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Sedang Aktif" }
                val upcomingUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Akan Datang" }
                val historyUjian = ujianList.filter { getUjianStatus(it.waktu_mulai, it.waktu_selesai).first == "Telah Berlalu" }
                    .sortedByDescending { it.waktu_selesai }
                    .take(5)

                // 1. Render Active
                if (activeUjian.isNotEmpty()) {
                    renderActiveExamCard(activeUjian.first())
                } else {
                    // Opsional: Tampilkan card kosong juga untuk active jika mau,
                    // tapi biasanya active dibiarkan kosong agar bersih.
                }

                // 2. Render Upcoming (DIPERBARUI)
                // Kita selalu tampilkan containerUpcoming agar layout tidak naik turun
                containerUpcoming.visibility = View.VISIBLE

                // Sembunyikan emptyState bawaan layout (jika masih ada di XML)
                emptyStateUpcoming.visibility = View.GONE

                if (upcomingUjian.isNotEmpty()) {
                    renderUpcomingExams(upcomingUjian)
                } else {
                    // JIKA KOSONG: Render kartu "Item Empty State" yang baru kita buat
                    val emptyView = layoutInflater.inflate(R.layout.item_empty_state, containerUpcoming, false)
                    containerUpcoming.addView(emptyView)
                }

                // 3. Render History
                if (historyUjian.isNotEmpty()) {
                    renderHistoryExams(historyUjian)
                } else {
                    addEmptyMessage(containerHistory, "Belum ada riwayat ujian.")
                }
            }
        }
    }

    private fun getUjianStatus(mulaiStr: String, selesaiStr: String): Pair<String, Int> {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val now = LocalDateTime.now()

        try {
            val mulai = LocalDateTime.parse(mulaiStr, formatter)
            val selesai = LocalDateTime.parse(selesaiStr, formatter)

            return when {
                now.isBefore(mulai) -> Pair("Akan Datang", android.R.color.holo_blue_dark)
                now.isAfter(selesai) -> Pair("Telah Berlalu", android.R.color.holo_red_dark)
                else -> Pair("Sedang Aktif", android.R.color.holo_green_dark)
            }
        } catch (e: Exception) {
            return Pair("Data Invalid", android.R.color.black)
        }
    }

    private fun renderActiveExamCard(ujian: Ujian) {
        val cardView = layoutInflater.inflate(R.layout.card_active_exam, containerActive, false)

        // Pastikan ID ini ada di card_active_exam.xml Anda
        cardView.findViewById<TextView>(R.id.text_mapel_active).text = ujian.nama_mapel
        cardView.findViewById<TextView>(R.id.text_nama_ujian_active).text = ujian.nama_ujian
        val tvJenisActive = cardView.findViewById<TextView>(R.id.text_jenis_active)
        ViewUtils.setJenisUjianStyle(tvJenisActive, ujian.jenis_ujian)

        // Parse tanggal agar rapi (ambil bagian tanggal saja)
        cardView.findViewById<TextView>(R.id.text_tanggal_active).text = ujian.waktu_mulai.split(" ")[0]
        cardView.findViewById<TextView>(R.id.text_jam_mulai_active).text = ujian.waktu_mulai.split(" ")[1]
        cardView.findViewById<TextView>(R.id.text_jam_selesai_active).text = ujian.waktu_selesai.split(" ")[1]

        val btnMulai = cardView.findViewById<Button>(R.id.button_mulai_active)
        val tvTimer = cardView.findViewById<TextView>(R.id.text_sisa_waktu_realtime)

        btnMulai.setOnClickListener {
            val intent = Intent(requireContext(), PreUjianActivity::class.java).apply {
                putExtra("UJIAN_DATA", Gson().toJson(ujian))
                putExtra("SISWA_ID", siswa?.id ?: 0)
            }
            startActivity(intent)
        }

        startTimer(ujian, tvTimer)
        containerActive.addView(cardView)
    }

    private fun renderUpcomingExams(list: List<Ujian>) {
        list.forEach { ujian ->
            val itemView = layoutInflater.inflate(R.layout.item_ujian_detail, containerUpcoming, false)

            // Set Warna Indikator Biru (Akan Datang)
            itemView.findViewById<View>(R.id.view_indicator).setBackgroundResource(R.color.colorPrimary)

            // Bind Data
            bindItemData(itemView, ujian)

            containerUpcoming.addView(itemView)
        }
    }

    private fun renderHistoryExams(list: List<Ujian>) {
        list.forEach { ujian ->
            val itemView = layoutInflater.inflate(R.layout.item_ujian_detail, containerHistory, false)

            // Set Warna Indikator Merah/Abu (Selesai)
            itemView.findViewById<View>(R.id.view_indicator).setBackgroundColor(0xFF9E9E9E.toInt())

            // Bind Data
            bindItemData(itemView, ujian)

            // Efek transparan sedikit
            itemView.alpha = 0.7f

            containerHistory.addView(itemView)
        }
    }

    private fun bindItemData(view: View, ujian: Ujian) {
        view.findViewById<TextView>(R.id.text_mapel_item).text = ujian.nama_mapel
        view.findViewById<TextView>(R.id.text_nama_ujian_item).text = ujian.nama_ujian
        // Gunakan ViewUtils agar berwarna
        val tvJenisItem = view.findViewById<TextView>(R.id.text_jenis_item)
        ViewUtils.setJenisUjianStyle(tvJenisItem, ujian.jenis_ujian)

        // Format Tanggal Simpel
        try {
            view.findViewById<TextView>(R.id.text_tanggal_item).text = ujian.waktu_mulai.split(" ")[0]
            view.findViewById<TextView>(R.id.text_jam_mulai_item).text = ujian.waktu_mulai.split(" ")[1]
            view.findViewById<TextView>(R.id.text_jam_selesai_item).text = ujian.waktu_selesai.split(" ")[1]
        } catch (e: Exception) {
            view.findViewById<TextView>(R.id.text_tanggal_item).text = ujian.waktu_mulai
        }
    }

    private fun startTimer(ujian: Ujian, textView: TextView) {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        try {
            val endTime = LocalDateTime.parse(ujian.waktu_selesai, formatter)
            val now = LocalDateTime.now()
            val duration = java.time.Duration.between(now, endTime).toMillis()

            activeTimer?.cancel()
            if (duration > 0) {
                activeTimer = object : CountDownTimer(duration, 1000) {
                    override fun onTick(millis: Long) {
                        val secs = millis / 1000
                        textView.text = String.format("%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                    }
                    override fun onFinish() {
                        textView.text = "Waktu Habis"
                    }
                }.start()
            } else {
                textView.text = "Waktu Habis"
            }
        } catch (e: Exception) {
            textView.text = "--:--:--"
        }
    }

    private fun addEmptyMessage(container: LinearLayout, message: String) {
        val tv = TextView(requireContext()).apply {
            text = message
            textSize = 14f
            setPadding(0, 16, 0, 16)
            setTextColor(0xFF9E9E9E.toInt())
        }
        container.addView(tv)
    }

    private fun getNamaKelas(id: Int): String {
        return when(id) {
            1 -> "VII"
            2 -> "VIII"
            3 -> "IX"
            else -> id.toString()
        }
    }

    companion object {
        fun newInstance(siswa: Siswa): HomeFragment {
            val fragment = HomeFragment()
            val args = Bundle()
            args.putString("ARG_SISWA_JSON", Gson().toJson(siswa))
            fragment.arguments = args
            return fragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        activeTimer?.cancel()
    }
}