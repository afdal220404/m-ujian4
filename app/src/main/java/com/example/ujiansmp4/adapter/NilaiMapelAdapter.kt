package com.example.ujiansmp4.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.NilaiMapel
import com.example.ujiansmp4.model.RiwayatUjian
import com.example.ujiansmp4.utils.ViewUtils // Pastikan Helper ini sudah dibuat

class NilaiMapelAdapter(private val listMapel: List<NilaiMapel>) :
    RecyclerView.Adapter<NilaiMapelAdapter.MapelViewHolder>() { // Ubah ViewHolder ke MapelViewHolder

    // --- 1. ViewHolder Induk (Mata Pelajaran) ---
    inner class MapelViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvMapel: TextView = view.findViewById(R.id.text_nama_mapel)
        val tvGuru: TextView = view.findViewById(R.id.text_guru_pengampu)
        val imgArrow: ImageView = view.findViewById(R.id.btn_expand_icon)
        val layoutHeader: ConstraintLayout = view.findViewById(R.id.layout_header_mapel)

        // Bagian Expandable
        val layoutDetail: LinearLayout = view.findViewById(R.id.layout_detail_nilai)
        val divider: View = view.findViewById(R.id.divider_line)
        val rvRiwayat: RecyclerView = view.findViewById(R.id.rv_riwayat_ujian)
        val tvEmpty: TextView = view.findViewById(R.id.text_empty_state)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MapelViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_nilai_mapel, parent, false)
        return MapelViewHolder(view)
    }

    override fun onBindViewHolder(holder: MapelViewHolder, position: Int) {
        val mapel = listMapel[position]

        holder.tvMapel.text = mapel.nama_mapel
        holder.tvGuru.text = mapel.nama_guru

        // --- Logic Expand/Collapse ---
        val isExpanded = mapel.isExpanded
        holder.layoutDetail.visibility = if (isExpanded) View.VISIBLE else View.GONE
        holder.divider.visibility = if (isExpanded) View.VISIBLE else View.GONE
        holder.imgArrow.rotation = if (isExpanded) 180f else 0f

        holder.layoutHeader.setOnClickListener {
            mapel.isExpanded = !mapel.isExpanded
            notifyItemChanged(position)
        }

        // --- Setup Nested RecyclerView (Daftar Riwayat Ujian) ---
        if (isExpanded) {
            if (mapel.riwayat_ujian.isNotEmpty()) {
                holder.rvRiwayat.visibility = View.VISIBLE
                holder.tvEmpty.visibility = View.GONE

                holder.rvRiwayat.layoutManager = LinearLayoutManager(holder.itemView.context)
                // Di sini kita memanggil Adapter Anak (RiwayatUjianAdapter)
                holder.rvRiwayat.adapter = RiwayatUjianAdapter(mapel.riwayat_ujian)
            } else {
                holder.rvRiwayat.visibility = View.GONE
                holder.tvEmpty.visibility = View.VISIBLE
            }
        }
    }

    override fun getItemCount() = listMapel.size


    // --- 2. Adapter Anak (Riwayat Ujian) ---
    // Kelas ini yang sebelumnya hilang di kode Anda
    inner class RiwayatUjianAdapter(private val listRiwayat: List<RiwayatUjian>) :
        RecyclerView.Adapter<RiwayatUjianAdapter.RiwayatViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RiwayatViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_riwayat_ujian, parent, false)
            return RiwayatViewHolder(view)
        }

        override fun onBindViewHolder(holder: RiwayatViewHolder, position: Int) {
            holder.bind(listRiwayat[position])
        }

        override fun getItemCount(): Int = listRiwayat.size

        // --- 3. ViewHolder Anak (Item Ujian) ---
        inner class RiwayatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvNama: TextView = itemView.findViewById(R.id.text_nama_ujian_riwayat)
            private val tvTanggal: TextView = itemView.findViewById(R.id.text_tanggal_riwayat)

            // Pastikan ID ini sesuai dengan TextView bulat di xml item_riwayat_ujian.xml
            // Biasanya ID-nya: text_mapel_riwayat atau text_jenis_riwayat
            private val tvJenis: TextView = itemView.findViewById(R.id.text_mapel_riwayat)

            private val tvNilai: TextView = itemView.findViewById(R.id.text_nilai_angka)

            // Indikator garis warna di samping kiri (Jika ada di XML)
            private val indicator: View = itemView.findViewById(R.id.view_indicator_nilai)

            fun bind(riwayat: RiwayatUjian) {
                tvNama.text = riwayat.nama_ujian
                tvTanggal.text = riwayat.tanggal

                // --- LOGIKA UBAH BADGE MENJADI JENIS UJIAN ---
                val nama = riwayat.nama_ujian.uppercase()
                var jenisLabel = "KUIS" // Default ke KUIS (untuk Latihan, Test, UH, dll)

                when {
                    // 1. Kategori UAS (Ujian Akhir)
                    nama.contains("UAS") || nama.contains("PAS") || nama.contains("AKHIR") || nama.contains("PAT") -> {
                        jenisLabel = "UAS"
                    }

                    // 2. Kategori UTS (Ujian Tengah)
                    nama.contains("UTS") || nama.contains("PTS") || nama.contains("TENGAH") || nama.contains("MID") -> {
                        jenisLabel = "UTS"
                    }

                    // 3. Sisanya (Termasuk "Test", "UH", "Quiz", "TO") tetap "KUIS"
                    else -> {
                        jenisLabel = "KUIS"
                    }
                }

                // Terapkan Label & Warna
                ViewUtils.setJenisUjianStyle(tvJenis, jenisLabel)

                // Terapkan Label & Warna menggunakan Helper ViewUtils
                ViewUtils.setJenisUjianStyle(tvJenis, jenisLabel)
                // ---------------------------------------------

                // Format Nilai (Hilangkan .0 jika bulat)
                val nilaiDouble = try { riwayat.nilai.toString().toDouble() } catch(e:Exception){ 0.0 }
                tvNilai.text = if (nilaiDouble % 1.0 == 0.0) {
                    nilaiDouble.toInt().toString()
                } else {
                    nilaiDouble.toString()
                }

                // Warna Angka Nilai & Indikator Samping
                val color = when {
                    nilaiDouble >= 85 -> 0xFF2E7D32.toInt() // Hijau Tua
                    nilaiDouble >= 75 -> 0xFF43A047.toInt() // Hijau
                    nilaiDouble >= 60 -> 0xFFFBC02D.toInt() // Kuning
                    else -> 0xFFD32F2F.toInt() // Merah
                }
                tvNilai.setTextColor(color)

                // Pastikan indicator tidak null sebelum set warna
                try { indicator.setBackgroundColor(color) } catch (e: Exception) {}
            }
        }
    }
}