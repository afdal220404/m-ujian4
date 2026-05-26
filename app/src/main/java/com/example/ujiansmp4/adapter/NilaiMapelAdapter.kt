package com.example.ujiansmp4.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.NilaiMapel
// PASTIKAN IMPORT DI ATAS SESUAI DENGAN MODEL ANDA

class NilaiMapelAdapter(
    private val listMapel: List<NilaiMapel>,
    private val onUjianClick: (Int) -> Unit // Mengirim hasil_ujian_id saat baris diklik
) : RecyclerView.Adapter<NilaiMapelAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNamaMapel: TextView = view.findViewById(R.id.tv_nama_mapel)
        val tvNamaGuru: TextView = view.findViewById(R.id.tv_nama_guru)


        // Wadah untuk baris-baris tabel riwayat
        val llRiwayatContainer: LinearLayout = view.findViewById(R.id.ll_riwayat_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_nilai_mapel, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val mapel = listMapel[position]
        val context = holder.itemView.context

        // 1. Set Info Header
        holder.tvNamaMapel.text = mapel.nama_mapel
        holder.tvNamaGuru.text = mapel.nama_guru ?: "Guru tidak diketahui"

        // 3. Render Tabel Riwayat Ujian (Bersihkan wadah dulu agar tidak duplikat saat di-scroll)
        holder.llRiwayatContainer.removeAllViews()

        mapel.riwayat_ujian.forEach { riwayat ->
            // Check if UTS or UAS
            val jenisUpper = riwayat.jenis_ujian.uppercase()
            val isUtsUas   = jenisUpper.contains("UTS") || jenisUpper.contains("UAS")

            // Inflate layout card riwayat
            val rowView = LayoutInflater.from(context).inflate(R.layout.item_riwayat_row, holder.llRiwayatContainer, false)

            val tvNamaUjian = rowView.findViewById<TextView>(R.id.tv_row_nama_ujian)
            val tvTanggal   = rowView.findViewById<TextView>(R.id.tv_row_tanggal)
            val tvJenisUjian = rowView.findViewById<TextView>(R.id.tv_jenis_ujian)
            val tvNilai     = rowView.findViewById<TextView>(R.id.tv_row_nilai)

            tvNamaUjian.text = riwayat.nama_ujian

            val tanggalPendek = if (riwayat.tanggal.length >= 10) riwayat.tanggal.substring(0, 10) else riwayat.tanggal
            tvTanggal.text = tanggalPendek

            val jenis = riwayat.jenis_ujian.uppercase()
            tvJenisUjian.text = jenis

            when {
                jenis.contains("UTS") || jenis.contains("TENGAH") || jenis.contains("PTS") -> {
                    tvJenisUjian.setBackgroundResource(R.drawable.bg_badge_uts)
                    tvJenisUjian.setTextColor(android.graphics.Color.parseColor("#9333EA"))
                }
                jenis.contains("UAS") || jenis.contains("AKHIR") || jenis.contains("PAS") || jenis.contains("PAT") -> {
                    tvJenisUjian.setBackgroundResource(R.drawable.bg_badge_uas)
                    tvJenisUjian.setTextColor(android.graphics.Color.parseColor("#EA580C"))
                }
                else -> {
                    tvJenisUjian.setBackgroundResource(R.drawable.bg_badge_kuis)
                    tvJenisUjian.setTextColor(android.graphics.Color.parseColor("#2563EB"))
                }
            }

            if (isUtsUas) {
                tvNilai.text = "-"
                tvNilai.setTextColor(android.graphics.Color.parseColor("#94A3B8")) // Gray color
            } else {
                tvNilai.text = riwayat.nilai.toString()
                if (riwayat.nilai == 0.0) {
                     tvNilai.setTextColor(android.graphics.Color.parseColor("#94A3B8"))
                }
            }

            rowView.setOnClickListener {
                onUjianClick(riwayat.hasil_ujian_id)
            }

            holder.llRiwayatContainer.addView(rowView)
        }
    }

    override fun getItemCount(): Int = listMapel.size
}