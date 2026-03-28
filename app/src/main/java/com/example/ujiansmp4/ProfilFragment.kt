package com.example.ujiansmp4.fragment

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ujiansmp4.R
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.NilaiMapel
import com.example.ujiansmp4.utils.CustomToast
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ProfilFragment : Fragment() {

    private lateinit var tableNilai: TableLayout
    private lateinit var llFilterKelas: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvProfNama: TextView
    private lateinit var tvProfKelas: TextView
    private lateinit var tvProfNisn: TextView
    private lateinit var btnGantiPassword: MaterialButton
    private lateinit var btnLogout: MaterialButton

    // Overlay ganti password
    private lateinit var overlayGantiPassword: FrameLayout
    private lateinit var etOldPassword: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnBatalPassword: Button
    private lateinit var btnSimpanPassword: Button

    private var siswaId: Int = 0
    private var kelasId: Int = 0
    private var allDataNilai: List<NilaiMapel> = emptyList()
    private var currentFilter: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profil, container, false)

        tableNilai = view.findViewById(R.id.table_nilai_profil)
        llFilterKelas = view.findViewById(R.id.ll_filter_kelas_profil)
        progressBar = view.findViewById(R.id.progress_bar_profil)
        tvProfNama = view.findViewById(R.id.tv_prof_nama)
        tvProfKelas = view.findViewById(R.id.tv_prof_kelas)
        tvProfNisn = view.findViewById(R.id.tv_prof_nisn)
        btnGantiPassword = view.findViewById(R.id.btn_ganti_password)
        btnLogout = view.findViewById(R.id.btn_logout)

        // Bind overlay ganti password
        overlayGantiPassword = view.findViewById(R.id.overlay_ganti_password)
        etOldPassword = view.findViewById(R.id.et_old_password)
        etNewPassword = view.findViewById(R.id.et_new_password)
        etConfirmPassword = view.findViewById(R.id.et_confirm_password)
        btnBatalPassword = view.findViewById(R.id.btn_batal_password)
        btnSimpanPassword = view.findViewById(R.id.btn_simpan_password)

        btnBatalPassword.setOnClickListener { hideOverlayGantiPassword() }
        overlayGantiPassword.setOnClickListener { hideOverlayGantiPassword() }

        try {
            // Ambil dari Intent Activity (data login asli dari server)
            val jsonStrFromIntent = requireActivity().intent.getStringExtra("SISWA_DATA")
            // Ambil dari Arguments Fragment (data yang dikirim HomeActivity)
            val jsonStrFromArgs = arguments?.getString("SISWA_DATA")

            val jsonStr = if (!jsonStrFromArgs.isNullOrEmpty()) jsonStrFromArgs else jsonStrFromIntent

            if (!jsonStr.isNullOrEmpty()) {
                val jsonObj = JSONObject(jsonStr)
                siswaId = jsonObj.optInt("id", 0)
                if (siswaId == 0) siswaId = jsonObj.optInt("siswa_id", 0)
                
                kelasId = jsonObj.optInt("kelas_id", 0)

                tvProfNama.text = jsonObj.optString("nama_lengkap", "Nama Siswa")
                tvProfNisn.text = jsonObj.optString("nisn", "-")

                // Coba baca dari nama_kelas, lalu fallback ke kelas
                val namaKelas = jsonObj.optString("nama_kelas", "")
                    .ifEmpty { jsonObj.optString("kelas", "") }
                if (namaKelas.isNotEmpty() && namaKelas != "null") {
                    val formattedKelas = if (namaKelas.lowercase().startsWith("kelas")) namaKelas else "Kelas $namaKelas"
                    tvProfKelas.text = formattedKelas
                    if (currentFilter.isEmpty()) currentFilter = formattedKelas // Set default filter
                } else {
                    tvProfKelas.text = "Kelas -"
                    if (currentFilter.isEmpty()) currentFilter = "Kelas VII"
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (siswaId == 0) siswaId = arguments?.getInt("SISWA_ID", 0) ?: 0

        btnLogout.setOnClickListener {
            val prefNames = listOf("LoginPrefs", "MyAppPrefs", "UserSession", "MyPrefs", requireActivity().packageName + "_preferences")
            for (prefName in prefNames) {
                requireActivity().getSharedPreferences(prefName, android.content.Context.MODE_PRIVATE).edit().clear().apply()
            }
            Toast.makeText(context, "Berhasil Logout", Toast.LENGTH_SHORT).show()
            try {
                val intent = android.content.Intent(requireContext(), Class.forName("${requireActivity().packageName}.LoginActivity"))
                intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            } catch (e: Exception) {
                requireActivity().finish()
            }
        }

        btnGantiPassword.setOnClickListener {
            showOverlayGantiPassword()
        }

        if (siswaId != 0) loadDataNilai()

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Daftarkan listener utama HANYA sekali saat view sudah jadi
        btnSimpanPassword.post {
            setupPasswordListener()
        }
    }

    private fun setupPasswordListener() {
        btnSimpanPassword.setOnClickListener {
            // JANGAN gunakan .trim() untuk password lama agar jika ada spasi di DB tetap cocok
            val oldPass = etOldPassword.text.toString() 
            val newPass = etNewPassword.text.toString().trim()
            val confirmPass = etConfirmPassword.text.toString().trim()

            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(requireContext(), "Semua kolom password harus diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPass.length < 6) {
                Toast.makeText(requireContext(), "Password baru harus memiliki minimal 6 karakter!", Toast.LENGTH_SHORT).show()
                etNewPassword.requestFocus()
                return@setOnClickListener
            }
            if (!newPass.any { it.isLetter() } || !newPass.any { it.isDigit() }) {
                Toast.makeText(requireContext(), "wajib menggunakan kombinasi huruf dan angka!", Toast.LENGTH_SHORT).show()
                etNewPassword.requestFocus()
                return@setOnClickListener
            }
            if (newPass != confirmPass) {
                Toast.makeText(requireContext(), "Konfirmasi password tidak sesuai!", Toast.LENGTH_SHORT).show()
                etConfirmPassword.requestFocus()
                return@setOnClickListener
            }

            btnSimpanPassword.text = "Memproses..."
            btnSimpanPassword.isEnabled = false

            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.instance.changePassword(siswaId, oldPass, newPass)
                    if (response.isSuccessful) {
                        val responseBody = response.body()?.string() ?: "{}"
                        val jsonResponse = org.json.JSONObject(responseBody)
                        val status = jsonResponse.optString("status", "error")
                        val message = jsonResponse.optString("message", "Gagal memproses")

                        if (status == "success") {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(requireContext(), "Password akun Anda telah berhasil diperbarui!", Toast.LENGTH_LONG).show()
                                hideOverlayGantiPassword()
                            }
                        } else {
                            val displayMessage = if (message.contains("Password salah")) {
                                "Password lama salah. Silakan coba lagi."
                            } else {
                                message
                            }
                            withContext(Dispatchers.Main) {
                                Toast.makeText(requireContext(), displayMessage, Toast.LENGTH_LONG).show()
                                etOldPassword.setText("")
                                etOldPassword.requestFocus()
                                btnSimpanPassword.text = "Simpan"
                                btnSimpanPassword.isEnabled = true
                            }
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(requireContext(), "Gagal menghubungi server.", Toast.LENGTH_SHORT).show()
                            btnSimpanPassword.text = "Simpan"
                            btnSimpanPassword.isEnabled = true
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Terjadi kesalahan: ${e.message}", Toast.LENGTH_LONG).show()
                        btnSimpanPassword.text = "Simpan"
                        btnSimpanPassword.isEnabled = true
                    }
                }
            }
        }
    }

    // =========================================================
    // OVERLAY GANTI PASSWORD (pendekatan sama seperti UjianActivity)
    // =========================================================
    private fun showOverlayGantiPassword() {
        if (siswaId == 0) {
            Toast.makeText(context, "Data siswa belum dimuat sempurna. Silakan tarik layar untuk refresh.", Toast.LENGTH_LONG).show()
            loadDataNilai()
            return
        }

        // Reset field
        etOldPassword.setText("")
        etNewPassword.setText("")
        etConfirmPassword.setText("")
        etOldPassword.error = null
        etNewPassword.error = null
        etConfirmPassword.error = null
        btnSimpanPassword.text = "Simpan"
        btnSimpanPassword.isEnabled = true

        overlayGantiPassword.visibility = View.VISIBLE
    }

    private fun hideOverlayGantiPassword() {
        overlayGantiPassword.visibility = View.GONE
    }

    // =========================================================
    // FUNGSI RENDER TABEL (TIDAK ADA PERUBAHAN)
    // =========================================================
    private fun loadDataNilai() {
        progressBar.visibility = View.VISIBLE
        tableNilai.removeAllViews()
        llFilterKelas.removeAllViews()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getNilaiSiswa(siswaId, kelasId)
                progressBar.visibility = View.GONE

                if (response.isSuccessful && response.body()?.status == "success") {
                    val rawData = response.body()?.data
                    if (!rawData.isNullOrEmpty()) {
                        allDataNilai = rawData

                        if (currentFilter.isEmpty()) currentFilter = "Kelas VII" // Fallback fallback

                        setupFilterButtons()
                        renderTable(currentFilter)
                    } else {
                        renderEmptyTable()
                    }
                } else {
                    renderEmptyTable()
                }
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                Toast.makeText(context, "Error mengambil data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getNamaKelasDariObjek(mapel: NilaiMapel): String {
        val namaKelas = mapel.nama_kelas ?: "Lainnya"
        return if (namaKelas.lowercase().startsWith("kelas")) namaKelas else "Kelas $namaKelas"
    }

    private fun setupFilterButtons() {
        llFilterKelas.removeAllViews()
        
        // Ambil semua kelas yang ada di allDataNilai
        val dataKelasAda = allDataNilai.map { getNamaKelasDariObjek(it) }.distinct()

        val daftarKelasTetap = listOf("Kelas VII", "Kelas VIII", "Kelas IX")

        for (kelas in daftarKelasTetap) {
            val adaData = dataKelasAda.contains(kelas)
            tambahTombolFilter(kelas, adaData)
        }
    }

    private fun tambahTombolFilter(label: String, isEnabledLabel: Boolean = true) {
        val tv = TextView(context).apply {
            text = label
            textSize = 14f
            setPadding(48, 20, 48, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 24, 0) }

            val drawable = GradientDrawable().apply { cornerRadius = 50f }
            
            if (!isEnabledLabel) {
                // Tombol disable (tidak ada data nilai)
                drawable.setColor(Color.parseColor("#F5F5F5"))
                setTextColor(Color.parseColor("#BDBDBD")) // Abu-abu pudar
                isEnabled = false
            } else if (label == currentFilter) {
                // Tombol aktif dan sedang dipilih
                drawable.setColor(Color.parseColor("#1E88E5"))
                setTextColor(Color.WHITE)
                isEnabled = true
            } else {
                // Tombol aktif tapi tidak dipilih
                drawable.setColor(Color.parseColor("#EEEEEE"))
                setTextColor(Color.parseColor("#757575"))
                isEnabled = true
            }
            
            background = drawable

            if (isEnabledLabel) {
                setOnClickListener {
                    currentFilter = label
                    setupFilterButtons()
                    renderTable(label)
                }
            }
        }
        llFilterKelas.addView(tv)
    }

    private fun renderTable(filterKelas: String) {
        tableNilai.removeAllViews()

        val filteredData = allDataNilai.filter { getNamaKelasDariObjek(it) == filterKelas }

        if (filteredData.isEmpty()) {
            renderEmptyTable()
            return
        }

        var maxK = 0; var maxU = 0; var maxA = 0

        val dataToRender = filteredData.map { mapel ->
            val kuisList = mutableListOf<Double>()
            val utsList = mutableListOf<Double>()
            val uasList = mutableListOf<Double>()

            mapel.riwayat_ujian?.forEach { ujian ->
                val jenisUjian = (ujian.jenis_ujian ?: "").trim().uppercase()
                val namaUjian = (ujian.nama_ujian ?: "").trim().uppercase()
                val nilai = ujian.nilai ?: 0.0

                val isUTS = jenisUjian == "UTS" || jenisUjian.contains("TENGAH") || namaUjian.contains("UTS") || namaUjian.contains("TENGAH") || namaUjian.contains("PTS")
                val isUAS = jenisUjian == "UAS" || jenisUjian.contains("AKHIR") || namaUjian.contains("UAS") || namaUjian.contains("AKHIR") || namaUjian.contains("PAS") || namaUjian.contains("PAT")

                if (isUTS) utsList.add(nilai)
                else if (isUAS) uasList.add(nilai)
                else kuisList.add(nilai)
            }

            if (kuisList.size > maxK) maxK = kuisList.size
            if (utsList.size > maxU) maxU = utsList.size
            if (uasList.size > maxA) maxA = uasList.size

            val semuaNilai = kuisList + utsList + uasList
            val rataRata = if (semuaNilai.isNotEmpty()) semuaNilai.average() else 0.0

            mapOf(
                "nama_mapel" to (mapel.nama_mapel ?: "-"),
                "nama_guru" to (mapel.nama_guru ?: "-"),
                "kuis" to kuisList,
                "uts" to utsList,
                "uas" to uasList
            )
        }

        val headerRow1 = TableRow(context).apply { setBackgroundColor(Color.parseColor("#00415a")) }
        headerRow1.addView(createCell("No", isBold = true, textColor = Color.WHITE, span = 1))
        headerRow1.addView(createCell("Mata Pelajaran", isBold = true, textColor = Color.WHITE, span = 1, alignLeft = true))

        if (maxK > 0) headerRow1.addView(createCell("Kuis", isBold = true, textColor = Color.WHITE, span = maxK, bgColor = "#1565C0"))
        if (maxU > 0) headerRow1.addView(createCell("UTS", isBold = true, textColor = Color.WHITE, span = maxU, bgColor = "#6A1B9A"))
        if (maxA > 0) headerRow1.addView(createCell("UAS", isBold = true, textColor = Color.WHITE, span = maxA, bgColor = "#E65100"))

        tableNilai.addView(headerRow1)

        if (maxK > 0 || maxU > 0 || maxA > 0) {
            val headerRow2 = TableRow(context).apply { setBackgroundColor(Color.parseColor("#005a7d")) }
            headerRow2.addView(createCell("", false, Color.TRANSPARENT))
            headerRow2.addView(createCell("", false, Color.TRANSPARENT))

            for (i in 1..maxK) headerRow2.addView(createCell("K$i", false, Color.WHITE, bgColor = "#1976D2"))
            for (i in 1..maxU) headerRow2.addView(createCell("UTS$i", true, Color.WHITE, bgColor = "#7B1FA2"))
            for (i in 1..maxA) headerRow2.addView(createCell("UAS$i", true, Color.WHITE, bgColor = "#EF6C00"))

            tableNilai.addView(headerRow2)
        }

        dataToRender.forEachIndexed { index, mapelData ->
            val row = TableRow(context).apply {
                setBackgroundColor(if (index % 2 == 0) Color.WHITE else Color.parseColor("#F5F6FA"))
            }

            row.addView(createCell((index + 1).toString(), false, Color.DKGRAY))

            val textMapelGuru = "${mapelData["nama_mapel"]}\n(${mapelData["nama_guru"]})"
            row.addView(createCell(textMapelGuru, true, Color.parseColor("#1A237E"), alignLeft = true))

            val kList = mapelData["kuis"] as List<Double>
            for (i in 0 until maxK) {
                val nilai = kList.getOrNull(i)
                row.addView(createCell(nilai?.toString() ?: "-", false, getTextColorForNilai(nilai)))
            }

            val uList = mapelData["uts"] as List<Double>
            for (i in 0 until maxU) {
                val nilai = uList.getOrNull(i)
                row.addView(createCell(nilai?.toString() ?: "-", false, getTextColorForNilai(nilai)))
            }

            val aList = mapelData["uas"] as List<Double>
            for (i in 0 until maxA) {
                val nilai = aList.getOrNull(i)
                row.addView(createCell(nilai?.toString() ?: "-", false, getTextColorForNilai(nilai)))
            }

            tableNilai.addView(row)
        }
    }

    private fun renderEmptyTable() {
        tableNilai.removeAllViews()
        val emptyRow = TableRow(context)
        emptyRow.addView(createCell("Belum ada riwayat ujian untuk ditampilkan.", false, Color.GRAY))
        tableNilai.addView(emptyRow)
    }

    private fun createCell(textStr: String, isBold: Boolean, textColor: Int, span: Int = 1, bgColor: String? = null, alignLeft: Boolean = false): TextView {
        return TextView(context).apply {
            text = textStr
            textSize = 12f
            setPadding(32, 24, 32, 24)
            setTextColor(textColor)
            gravity = if (alignLeft) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER
            if (isBold) setTypeface(null, Typeface.BOLD)

            if (bgColor != null) setBackgroundColor(Color.parseColor(bgColor))

            if (span > 1) {
                val params = TableRow.LayoutParams()
                params.span = span
                layoutParams = params
            }
        }
    }

    private fun createBadge(label: String, colorHex: String): LinearLayout {
        val container = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 16)
        }
        val badge = TextView(context).apply {
            text = label
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(colorHex))
            setPadding(16, 6, 16, 6)
            background = GradientDrawable().apply {
                cornerRadius = 12f
                setColor(Color.parseColor(colorHex.replace("#", "#1A")))
                setStroke(2, Color.parseColor(colorHex))
            }
        }
        container.addView(badge)
        return container
    }

    private fun getTextColorForNilai(nilai: Double?): Int {
        if (nilai == null || nilai == 0.0) return Color.parseColor("#BDBDBD")
        if (nilai >= 85) return Color.parseColor("#2E7D32")
        if (nilai >= 75) return Color.parseColor("#1565C0")
        if (nilai >= 70) return Color.parseColor("#F57F17")
        return Color.parseColor("#C62828")
    }

    private fun getPredikatData(nilai: Double): Pair<String, String> {
        if (nilai >= 85) return Pair("Sangat Baik", "#2E7D32")
        if (nilai >= 75) return Pair("Baik", "#1565C0")
        if (nilai >= 70) return Pair("Cukup", "#F57F17")
        if (nilai > 0) return Pair("Kurang", "#C62828")
        return Pair("-", "#9E9E9E")
    }
}