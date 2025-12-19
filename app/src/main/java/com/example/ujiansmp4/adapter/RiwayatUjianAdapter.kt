package com.example.ujiansmp4.adapter

import android.content.Intent // Import Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.DetailUjianActivity
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.RiwayatUjian

class RiwayatUjianAdapter(private val listUjian: List<RiwayatUjian>) :
    RecyclerView.Adapter<RiwayatUjianAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama: TextView = view.findViewById(R.id.text_nama_ujian_riwayat)
        val tvTanggal: TextView = view.findViewById(R.id.text_tanggal_riwayat)
        val tvNilai: TextView = view.findViewById(R.id.text_nilai_angka)
        // Pastikan Anda membungkus item_riwayat_ujian.xml dengan LinearLayout/ConstraintLayout
        // yang clickable atau gunakan itemView langsung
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

        // Format Nilai
        val nilaiString = if (ujian.nilai % 1.0 == 0.0) {
            ujian.nilai.toInt().toString()
        } else {
            ujian.nilai.toString()
        }
        holder.tvNilai.text = nilaiString

        // Warna Nilai
        val colorRes = when (ujian.nilai) {
            in 80.0..100.0 -> android.R.color.holo_green_dark
            in 70.0..79.9 -> android.R.color.holo_orange_dark
            else -> android.R.color.holo_red_dark
        }
        holder.tvNilai.setTextColor(ContextCompat.getColor(holder.itemView.context, colorRes))

        // --- TAMBAHAN: FUNGSI KLIK ---
        holder.itemView.setOnClickListener {
            // Context diambil dari itemView
            val context = holder.itemView.context

            // Buat Intent ke DetailUjianActivity
            val intent = Intent(context, DetailUjianActivity::class.java)

            // Kirim ID Hasil Ujian
            intent.putExtra("HASIL_UJIAN_ID", ujian.hasil_ujian_id)

            // Mulai Activity
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = listUjian.size
}