package com.example.ujiansmp4.adapter

import android.content.Context
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.BankSoal
import java.io.File

// Tambahkan parameter Context agar bisa akses penyimpanan
class BankSoalAdapter(
    private val context: Context,
    private var listData: List<BankSoal>,
    private val onItemClick: (BankSoal) -> Unit
) : RecyclerView.Adapter<BankSoalAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvJudul: TextView = view.findViewById(R.id.tv_judul_materi)
        val tvInfo: TextView = view.findViewById(R.id.tv_mapel_guru)
        val ivStatus: ImageView = view.findViewById(R.id.iv_action_status) // ID yang baru kita tambah
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_bank_soal, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listData[position]
        holder.tvJudul.text = item.judul_materi
        holder.tvInfo.text = "${item.nama_mapel} • ${item.nama_guru ?: "Guru"}"

        // --- LOGIKA CEK FILE ---
        val fileName = "Materi_${item.id}.pdf"
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

        if (file.exists()) {
            // Jika file sudah didownload -> Icon MATA (Warna Hijau/Biru)
            holder.ivStatus.setImageResource(R.drawable.ic_visibility) // Pastikan punya ic_visibility
            holder.ivStatus.setColorFilter(context.resources.getColor(R.color.colorPrimary, null))
        } else {
            // Jika belum -> Icon DOWNLOAD (Warna Abu)
            holder.ivStatus.setImageResource(android.R.drawable.stat_sys_download) // Atau R.drawable.ic_download
            holder.ivStatus.setColorFilter(android.graphics.Color.parseColor("#BDBDBD"))
        }

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount() = listData.size

    fun updateData(newData: List<BankSoal>) {
        listData = newData
        notifyDataSetChanged()
    }
}