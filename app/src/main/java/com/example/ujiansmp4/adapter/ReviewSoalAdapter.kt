package com.example.ujiansmp4.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide // Pastikan Anda punya library Glide untuk gambar
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.ReviewSoal

class ReviewSoalAdapter(private val listSoal: List<ReviewSoal>) :
    RecyclerView.Adapter<ReviewSoalAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNomor: TextView = view.findViewById(R.id.tv_nomor_soal)
        val tvPertanyaan: TextView = view.findViewById(R.id.tv_pertanyaan_review)
        val imgSoal: ImageView = view.findViewById(R.id.img_soal_review)

        // Map untuk akses mudah ke TextView opsi
        val opsiViews = mapOf(
            "A" to view.findViewById<TextView>(R.id.tv_opsi_a),
            "B" to view.findViewById<TextView>(R.id.tv_opsi_b),
            "C" to view.findViewById<TextView>(R.id.tv_opsi_c),
            "D" to view.findViewById<TextView>(R.id.tv_opsi_d),
            "E" to view.findViewById<TextView>(R.id.tv_opsi_e)
        )
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_soal_review, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val soal = listSoal[position]

        holder.tvNomor.text = "Soal Nomor ${position + 1}"
        holder.tvPertanyaan.text = soal.pertanyaan

        // Load Gambar (Jika ada)
        if (!soal.gambar.isNullOrEmpty()) {
            holder.imgSoal.visibility = View.VISIBLE
            // Ganti URL ini dengan base URL server Anda
            val imageUrl = "http://10.0.2.2/proyek_ujian_php/storage/${soal.gambar}"
            Glide.with(holder.itemView.context).load(imageUrl).into(holder.imgSoal)
        } else {
            holder.imgSoal.visibility = View.GONE
        }

        // Set Teks Opsi
        holder.opsiViews["A"]?.text = "A. ${soal.opsi_a}"
        holder.opsiViews["B"]?.text = "B. ${soal.opsi_b}"
        holder.opsiViews["C"]?.text = "C. ${soal.opsi_c}"
        holder.opsiViews["D"]?.text = "D. ${soal.opsi_d}"
        holder.opsiViews["E"]?.text = "E. ${soal.opsi_e}"

        // --- LOGIKA PEWARNAAN ---
        // Reset semua ke default dulu
        holder.opsiViews.forEach { (_, view) ->
            view.setBackgroundResource(R.drawable.bg_opsi_default)
        }

        val jawabanSiswa = soal.jawaban_dipilih
        val kunci = soal.kunci_jawaban

        // 1. Tandai KUNCI JAWABAN (Border Hijau atau Block Hijau)
        // Jika siswa menjawab SALAH, kunci jawaban asli diberi border hijau agar siswa tahu yg benar
        if (jawabanSiswa != kunci) {
            holder.opsiViews[kunci]?.setBackgroundResource(R.drawable.bg_opsi_kunci)
        }

        // 2. Tandai JAWABAN SISWA
        if (jawabanSiswa != null && holder.opsiViews.containsKey(jawabanSiswa)) {
            if (jawabanSiswa == kunci) {
                // Jika BENAR: Background Hijau
                holder.opsiViews[jawabanSiswa]?.setBackgroundResource(R.drawable.bg_opsi_benar)
            } else {
                // Jika SALAH: Background Merah
                holder.opsiViews[jawabanSiswa]?.setBackgroundResource(R.drawable.bg_opsi_salah)
            }
        }
    }

    override fun getItemCount() = listSoal.size
}