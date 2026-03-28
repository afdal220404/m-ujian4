package com.example.ujiansmp4.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ujiansmp4.model.Siswa
import com.example.ujiansmp4.model.Ujian
import com.example.ujiansmp4.viewmodel.UjianViewModel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.Color // BARU DITAMBAHKAN
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
// ... (Tambahkan semua import di atas, termasuk Icons)

// --- Fungsi Helper ---

fun getNamaKelas(kelasId: Int): String {
    return when (kelasId) {
        1 -> "VII"
        2 -> "VIII"
        3 -> "IX"
        else -> kelasId.toString()
    }
}

// BARU: Fungsi helper untuk menentukan status ujian
fun getUjianStatus(mulaiStr: String, selesaiStr: String): Pair<String, Color> {
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    val now = LocalDateTime.now()

    // Safety check untuk parsing waktu
    val mulai: LocalDateTime? = try { LocalDateTime.parse(mulaiStr, formatter) } catch (e: Exception) { null }
    val selesai: LocalDateTime? = try { LocalDateTime.parse(selesaiStr, formatter) } catch (e: Exception) { null }

    if (mulai == null || selesai == null) return Pair("Data Invalid", Color.Black)

    return when {
        now.isBefore(mulai) -> Pair("Akan Datang", Color(0xFF1E88E5)) // Biru
        now.isAfter(selesai) -> Pair("Telah Berlalu", Color(0xFFE53935)) // Merah
        else -> Pair("Sedang Aktif", Color(0xFF43A047)) // Hijau
    }
}

// --- Composable Utama ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(siswa: Siswa) { // Menggantikan UjianScreen
    val viewModel: UjianViewModel = viewModel()

    LaunchedEffect(key1 = siswa.kelas_id) {
        // Memuat SEMUA ujian untuk kelas siswa
        viewModel.loadUjian(siswa.kelas_id, siswa.id)
    }

    Scaffold(
        topBar = { /* Optional Top Bar, dihilangkan karena desain menggunakan kartu info */ },
        bottomBar = { BottomNavBar() } // Tambahkan Bottom Nav Bar
    ) { paddingValues ->

        // Filter ujian di sisi Kotlin
        val daftarUjianList = viewModel.daftarUjian.value // <-- Akses nilai List saat ini

        val activeUjian = daftarUjianList.filter { ujian ->
            getUjianStatus(ujian.waktu_mulai, ujian.waktu_selesai).first == "Sedang Aktif"
        }
        val upcomingUjian = daftarUjianList.filter { ujian ->
            getUjianStatus(ujian.waktu_mulai, ujian.waktu_selesai).first == "Akan Datang"
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // --- ITEM 1: INFO SISWA & HISTORY ---
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StudentInfoCard(siswa = siswa, getNamaKelas = ::getNamaKelas, modifier = Modifier.weight(1f))
                    HistoryCard(modifier = Modifier.weight(1f))
                }
            }

            // --- ITEM 2: UJIAN SEDANG BERLANGSUNG ---
            item { ActiveExamSection(activeUjian) }

            // --- ITEM 3: UJIAN YANG AKAN DATANG ---
            item { UpcomingExamSection(upcomingUjian) }

            // --- ITEM 4: BANK SOAL ---
            item { QuestionBankCard() }
        }
    }
}

@Composable
fun BottomNavBar() {
        NavigationBar {
            // Placeholder untuk item navigasi
            NavigationBarItem(
                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                label = { Text("Dashboard") },
                selected = true, // Set true untuk halaman saat ini
                onClick = { /* Navigasi ke Dashboard */ }
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Done, contentDescription = "Nilai") },
                label = { Text("Nilai") },
                selected = false,
                onClick = { /* Navigasi ke Nilai */ }
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profil") },
                label = { Text("Profil") },
                selected = false,
                onClick = { /* Navigasi ke Profil */ }
            )
        }
    }

// --- Implementasi Section Ujian ---

@Composable
fun ActiveExamSection(activeUjian: List<Ujian>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Ujian Sedang Berlangsung", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (activeUjian.isEmpty()) {
            Text("Tidak ada ujian yang sedang berlangsung saat ini.")
        } else {
            // Tampilkan hanya kartu pertama untuk desain ringkas
            ActiveExamCard(activeUjian.first())
        }
    }
}

@Composable
fun ActiveExamCard(ujian: Ujian) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)) // Warna ringan
    ) {
        // Desain Ujian Sedang Berlangsung dari desain Anda
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Mata Pelajaran: ${ujian.nama_mapel}")
                Text("Guru: N/A") // Data guru belum tersedia di model ujian
                Text("Jam: ${ujian.waktu_mulai.substringAfter(' ')}") // Ambil jam saja
                Text("Jenis: ${ujian.jenis_ujian}")
            }
            Button(onClick = { /* TODO: Mulai Ujian */ }) {
                Text("Mulai")
            }
        }
        // Placeholder untuk sisa waktu
        Text("⏳ sisa waktu: 00:00:00", modifier = Modifier.padding(16.dp).align(Alignment.CenterHorizontally))
    }
}

@Composable
fun UpcomingExamSection(upcomingUjian: List<Ujian>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Ujian Yang akan Datang", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (upcomingUjian.isEmpty()) {
            Text("Tidak ada ujian yang akan datang.")
        } else {
            // Tampilkan daftar ujian yang akan datang
            upcomingUjian.forEach { ujian ->
                UpcomingExamRow(ujian = ujian)
                Divider() // Pembatas antar baris
            }
        }
    }
}

@Composable
fun UpcomingExamRow(ujian: Ujian) {
    // Baris minimalis untuk ujian yang akan datang
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(ujian.nama_mapel, Modifier.weight(1f))
        Text("N/A", Modifier.weight(0.5f)) // Guru
        Text(ujian.waktu_mulai.substringBefore(' '), Modifier.weight(1f)) // Tanggal
        Text(ujian.waktu_mulai.substringAfter(' '), Modifier.weight(0.5f)) // Jam
        Text(ujian.jenis_ujian, Modifier.weight(0.5f))
    }
}

@Composable
fun StudentInfoCard(siswa: Siswa, getNamaKelas: (Int) -> String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Nama Siswa
            Text("Nama Siswa", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
            Text(siswa.nama_lengkap, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            // Kelas
            Text("Kelas", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
            Text(getNamaKelas(siswa.kelas_id), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            // NISN
            Text("NISN", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
            Text(siswa.nisn, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun HistoryCard(modifier: Modifier = Modifier) {
    Card(modifier = modifier, onClick = { /* TODO: Navigasi ke History */ }) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.History, // Perlu import Icons.Default.History
                contentDescription = "History",
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("History Ujian", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun QuestionBankCard(onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.List, // Perlu import Icons.AutoMirrored.Filled.List
                contentDescription = "Bank Soal",
                modifier = Modifier.size(40.dp).padding(end = 8.dp)
            )
            Column {
                Text("Bank Soal", style = MaterialTheme.typography.titleMedium)
                Text(
                    "klik disini untuk belajar dengan soal-soal sebelumnya, atau hanya sekedar melihat gambaran soal ujian anda",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}