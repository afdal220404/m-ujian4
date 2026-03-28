package com.example.ujiansmp4.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.RiwayatUjian
import com.example.ujiansmp4.utils.ViewUtils

class RiwayatUjianAdapter(
    private val listUjian: List<RiwayatUjian>,
    private val onItemClick: (Int) -> Unit
) : RecyclerView.Adapter<RiwayatUjianAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama: TextView = view.findViewById(R.id.text_nama_ujian_riwayat)
        val tvTanggal: TextView = view.findViewById(R.id.text_tanggal_riwayat)

        // ID TextView bulat di xml item_riwayat_ujian (biasanya text_mapel_riwayat)
        val tvJenis: TextView = view.findViewById(R.id.text_mapel_riwayat)

        val tvNilai: TextView = view.findViewById(R.id.text_nilai_angka)

        // Indikator garis warna di samping kiri
        val indicator: View = view.findViewById(R.id.view_indicator_nilai)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_riwayat_ujian, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val ujian = listUjian[position]

        holder.tvNama.text = ujian.nama_ujian
        holder.tvTanggal.text = ujian.tanggal

        // --- 1. LOGIKA BADGE JENIS UJIAN (UTS/UAS/KUIS) ---
        val nama = ujian.nama_ujian.uppercase()
        var jenisLabel = "KUIS"

        when {
            nama.contains("UAS") || nama.contains("PAS") || nama.contains("AKHIR") || nama.contains("PAT") -> {
                jenisLabel = "UAS"
            }
            nama.contains("UTS") || nama.contains("PTS") || nama.contains("TENGAH") || nama.contains("MID") -> {
                jenisLabel = "UTS"
            }
            else -> {
                jenisLabel = "KUIS"
            }
        }

        // Pastikan Helper ViewUtils sudah ada, jika error bagian ini bisa dihapus/disesuaikan
        try {
            ViewUtils.setJenisUjianStyle(holder.tvJenis, jenisLabel)
        } catch (e: Exception) {
            // Fallback jika ViewUtils error
            holder.tvJenis.text = jenisLabel
        }

        // --- 2. FORMAT & WARNA NILAI ---
        val nilaiDouble = try { ujian.nilai.toString().toDouble() } catch(e:Exception){ 0.0 }

        // Hilangkan .0 jika bulat
        holder.tvNilai.text = if (nilaiDouble % 1.0 == 0.0) {
            nilaiDouble.toInt().toString()
        } else {
            nilaiDouble.toString()
        }

        // Tentukan Warna (Hijau/Kuning/Merah)
        val color = when {
            nilaiDouble >= 85 -> 0xFF2E7D32.toInt() // Hijau Tua
            nilaiDouble >= 75 -> 0xFF43A047.toInt() // Hijau
            nilaiDouble >= 60 -> 0xFFFBC02D.toInt() // Kuning
            else -> 0xFFD32F2F.toInt() // Merah
        }
        holder.tvNilai.setTextColor(color)

        // Set warna indikator samping
        try { holder.indicator.setBackgroundColor(color) } catch (e: Exception) {}

        // --- 3. FUNGSI KLIK (PENTING) ---
        holder.itemView.setOnClickListener {
            // Kirim ID ke Activity Detail
            onItemClick(ujian.hasil_ujian_id)
        }
    }

    override fun getItemCount() = listUjian.size
}