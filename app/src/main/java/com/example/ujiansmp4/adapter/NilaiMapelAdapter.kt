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

class NilaiMapelAdapter(private val listMapel: List<NilaiMapel>) :
    RecyclerView.Adapter<NilaiMapelAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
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

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_nilai_mapel, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val mapel = listMapel[position]

        holder.tvMapel.text = mapel.nama_mapel
        holder.tvGuru.text = mapel.nama_guru

        // --- Logic Expand/Collapse ---
        val isExpanded = mapel.isExpanded
        holder.layoutDetail.visibility = if (isExpanded) View.VISIBLE else View.GONE
        holder.divider.visibility = if (isExpanded) View.VISIBLE else View.GONE

        // Rotasi Icon Panah
        holder.imgArrow.rotation = if (isExpanded) 180f else 0f

        // Klik Listener untuk Toggle
        holder.layoutHeader.setOnClickListener {
            mapel.isExpanded = !mapel.isExpanded
            notifyItemChanged(position) // Refresh item ini saja agar animasi jalan
        }

        // --- Setup Nested RecyclerView (Isi Detail) ---
        if (isExpanded) {
            if (mapel.riwayat_ujian.isNotEmpty()) {
                holder.rvRiwayat.visibility = View.VISIBLE
                holder.tvEmpty.visibility = View.GONE

                holder.rvRiwayat.layoutManager = LinearLayoutManager(holder.itemView.context)
                holder.rvRiwayat.adapter = RiwayatUjianAdapter(mapel.riwayat_ujian)
            } else {
                holder.rvRiwayat.visibility = View.GONE
                holder.tvEmpty.visibility = View.VISIBLE
            }
        }
    }

    override fun getItemCount() = listMapel.size
}