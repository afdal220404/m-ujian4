package com.example.ujiansmp4

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.adapter.BankSoalAdapter
import com.example.ujiansmp4.api.RetrofitClient
import com.example.ujiansmp4.model.BankSoal
import com.example.ujiansmp4.utils.CustomToast // Pastikan Import Ini Ada
import kotlinx.coroutines.launch
import java.io.File
import java.util.*

class BankSoalActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingMain: ProgressBar

    // UI Download Progress
    private lateinit var cardProgress: View
    private lateinit var progressBarHorizontal: ProgressBar
    private lateinit var tvProgressText: TextView

    // Search & Filter
    private lateinit var searchView: SearchView
    private lateinit var tvMapelFilter: TextView
    private var selectedMapel: String = "Semua Mapel"

    private var originalList: List<BankSoal> = listOf()
    private var filteredList: MutableList<BankSoal> = mutableListOf()
    private var bankSoalAdapter: BankSoalAdapter? = null



    private var kelasId: Int = 0
    private var downloadId: Long = -1
    private var progressTimer: Timer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bank_soal)

        // 1. SETUP TOMBOL BACK (Pastikan ID di XML adalah @id/btn_back)
        val btnBack = findViewById<ImageView>(R.id.btn_back)
        btnBack.setOnClickListener {
            finish() // Menutup Activity dan kembali ke halaman sebelumnya
        }

        // Init UI Lainnya
        recyclerView = findViewById(R.id.rv_bank_soal)
        emptyState = findViewById(R.id.layout_empty_state)
        loadingMain = findViewById(R.id.progress_bar_main)

        // Progress UI
        cardProgress = findViewById(R.id.card_download_progress)
        progressBarHorizontal = findViewById(R.id.progress_bar_horizontal)
        tvProgressText = findViewById(R.id.tv_progress_text)

        // Search & Filter UI
        searchView = findViewById(R.id.search_view)
        tvMapelFilter = findViewById(R.id.tv_mapel_filter)

        recyclerView.layoutManager = LinearLayoutManager(this)

        kelasId = intent.getIntExtra("KELAS_ID", 0)
        if (kelasId != 0) {
            loadBankSoal()
        }

        setupSearchAndFilter()

        // Register Receiver (Support Android 13/14+)
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(onDownloadComplete, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(onDownloadComplete, filter)
        }
    }

    private fun loadBankSoal() {
        loadingMain.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
        recyclerView.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getBankSoal(kelasId)
                loadingMain.visibility = View.GONE

                if (response.isSuccessful && response.body()?.status == "success") {
                    val body = response.body()
                    originalList = body?.data ?: emptyList()
                    val mapels = body?.mapels ?: emptyList()

                    if (originalList.isNotEmpty()) {
                        bankSoalAdapter = BankSoalAdapter(this@BankSoalActivity, originalList) { soal ->
                            cekDanBukaFile(soal)
                        }
                        recyclerView.adapter = bankSoalAdapter
                    }
                    applyFilter()
                } else {
                    emptyState.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                    Toast.makeText(this@BankSoalActivity, "Gagal memuat data dari API", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                loadingMain.visibility = View.GONE
                emptyState.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
                Toast.makeText(this@BankSoalActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- LOGIKA FILTER & SEARCH ---

    private fun setupSearchAndFilter() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                applyFilter()
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                applyFilter()
                return true
            }
        })

        tvMapelFilter.post {
            tvMapelFilter.setOnClickListener {
                showMapelDropdown()
            }
        }
    }

    private fun showMapelDropdown() {
        if (originalList.isEmpty()) {
            CustomToast.error(this, "Data materi belum tersedia.")
            return
        }

        val mapelList = mutableListOf("Semua Mapel")
        val mapelFromApi = originalList.mapNotNull { it.nama_mapel }.distinct()
        mapelList.addAll(mapelFromApi)

        val mapelArray = mapelList.toTypedArray()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Pilih Mata Pelajaran")
            .setItems(mapelArray) { _, which ->
                selectedMapel = mapelArray[which]
                tvMapelFilter.text = selectedMapel
                applyFilter()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun applyFilter() {
        val query = searchView.query.toString().lowercase().trim()

        filteredList = originalList.filter { soal ->
            val judulMateri = soal.judul_materi ?: ""
            val matchesSearch = judulMateri.lowercase().contains(query)
            
            val matchesMapel = if (selectedMapel == "Semua Mapel") {
                true
            } else {
                soal.nama_mapel == selectedMapel
            }

            matchesSearch && matchesMapel
        }.toMutableList()

        if (filteredList.isNotEmpty()) {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE

            bankSoalAdapter?.updateData(filteredList)
        } else {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        }
    }

    // --- LOGIKA FILE & DOWNLOAD ---

    private fun cekDanBukaFile(soal: BankSoal) {
        val fileName = "Materi_${soal.id}.pdf"
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

        if (file.exists()) {
            bukaPdfInternal(file)
        } else {
            downloadFile(soal.file_path, fileName)
        }
    }

    private fun downloadFile(serverPath: String, fileName: String) {
        // Tampilkan UI Progress
        cardProgress.visibility = View.VISIBLE
        progressBarHorizontal.progress = 0
        tvProgressText.text = "Memulai download..."

        // Info User (Optional)
        // CustomToast.success(this, "Mendownload materi...")

        try {
            // Gunakan domain server Anda
            val downloadUrl = "https://ujian.smpn4tilkam.cloud/storage/$serverPath"

            val request = DownloadManager.Request(Uri.parse(downloadUrl))
                .setTitle(fileName)
                .setDescription("Mendownload materi...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOCUMENTS, fileName)

            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = downloadManager.enqueue(request)

            startProgressTracker()

        } catch (e: Exception) {
            cardProgress.visibility = View.GONE
            // GANTI TOAST -> CUSTOM TOAST ERROR
            CustomToast.error(this, "Gagal download: ${e.message}")
        }
    }

    private fun startProgressTracker() {
        progressTimer?.cancel()
        progressTimer = Timer()
        progressTimer?.schedule(object : TimerTask() {
            override fun run() {
                checkDownloadProgress()
            }
        }, 0, 500)
    }

    private fun checkDownloadProgress() {
        val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = downloadManager.query(query)

        if (cursor.moveToFirst()) {
            val bytesDownloaded = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val bytesTotal = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))

            if (bytesTotal > 0) {
                val progress = (bytesDownloaded * 100L / bytesTotal).toInt()
                Handler(Looper.getMainLooper()).post {
                    progressBarHorizontal.progress = progress
                    tvProgressText.text = "Mendownload: $progress%"
                }
            }
        }
        cursor.close()
    }

    private val onDownloadComplete = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (downloadId == id) {
                progressTimer?.cancel()
                cardProgress.visibility = View.GONE

                // GANTI TOAST -> CUSTOM TOAST SUKSES
                CustomToast.success(context, "Download Selesai!")

                // Refresh Adapter agar Icon berubah jadi Mata
                recyclerView.adapter?.notifyDataSetChanged()
            }
        }
    }

    private fun bukaPdfInternal(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${applicationContext.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(uri, "application/pdf")
            intent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NO_HISTORY
            val chooser = Intent.createChooser(intent, "Buka Materi Dengan")
            startActivity(chooser)
        } catch (e: Exception) {
            // GANTI TOAST -> CUSTOM TOAST ERROR
            CustomToast.error(this, "Tidak ada aplikasi pembuka PDF.")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        progressTimer?.cancel()
        try { unregisterReceiver(onDownloadComplete) } catch (e: Exception) {}
    }
}