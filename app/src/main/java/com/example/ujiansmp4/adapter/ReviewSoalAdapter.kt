package com.example.ujiansmp4.adapter

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ujiansmp4.R
import com.example.ujiansmp4.model.ReviewSoal
import org.json.JSONObject

class ReviewSoalAdapter(private val listSoal: List<ReviewSoal>) :
    RecyclerView.Adapter<ReviewSoalAdapter.ReviewViewHolder>() {

    // Menyimpan status Expand/Collapse agar tidak berantakan saat di-scroll
    private val expandedSoalPositions = mutableSetOf<Int>()
    private val collapsedJawabanPositions = mutableSetOf<Int>()

    class ReviewViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val viewStatus: View = itemView.findViewById(R.id.view_status_indicator)
        val tvNomor: TextView = itemView.findViewById(R.id.tv_nomor_soal)
        val tvBadge: TextView = itemView.findViewById(R.id.tv_badge_status)

        // Accordion Soal
        val layoutHeaderSoal: LinearLayout = itemView.findViewById(R.id.layout_header_soal)
        val layoutContentSoal: LinearLayout = itemView.findViewById(R.id.layout_content_soal)
        val iconExpandSoal: ImageView = itemView.findViewById(R.id.icon_expand_soal)
        val tvPertanyaan: TextView = itemView.findViewById(R.id.tv_pertanyaan)
        val imgSoal: ImageView = itemView.findViewById(R.id.img_soal)

        // Accordion Jawaban
        val layoutHeaderJawaban: LinearLayout = itemView.findViewById(R.id.layout_header_jawaban)
        val layoutContentJawaban: LinearLayout = itemView.findViewById(R.id.layout_content_jawaban)
        val iconExpandJawaban: ImageView = itemView.findViewById(R.id.icon_expand_jawaban)

        val llOptionsList: LinearLayout = itemView.findViewById(R.id.ll_options_list)
        val llTextSummary: LinearLayout = itemView.findViewById(R.id.ll_text_summary_container)
        val layoutJawabanSiswa: LinearLayout = itemView.findViewById(R.id.layout_jawaban_siswa)
        val tvJawabanSiswa: TextView = itemView.findViewById(R.id.tv_jawaban_siswa)
        val layoutKunci: LinearLayout = itemView.findViewById(R.id.layout_kunci_jawaban)
        val tvKunci: TextView = itemView.findViewById(R.id.tv_kunci_jawaban)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_review_soal, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val data = listSoal[position]
        val context = holder.itemView.context

        // 1. Set Nomor, Pertanyaan & Gambar
        holder.tvNomor.text = "Soal No. ${position + 1}"
        holder.tvPertanyaan.text = data.pertanyaan

        if (!data.gambar.isNullOrEmpty()) {
            holder.imgSoal.visibility = View.VISIBLE
            val finalUrl = if (data.gambar.startsWith("http")) data.gambar else "https://ujian.smpn4tilkam.cloud/storage/" + data.gambar
            Glide.with(context).load(finalUrl).override(500, 200).fitCenter().into(holder.imgSoal)
        } else {
            holder.imgSoal.visibility = View.GONE
        }

        // 2. Set Status Badge (BENAR/SALAH) - FIXED NPE
        val isCorrect = data.is_correct == 1
        val badgeDrawable = android.graphics.drawable.GradientDrawable()
        badgeDrawable.cornerRadius = 16f // Membuat sudut membulat agar cantik

        if (isCorrect) {
            holder.viewStatus.setBackgroundColor(Color.parseColor("#4CAF50"))
            holder.tvBadge.text = "BENAR"
            holder.tvBadge.setTextColor(Color.parseColor("#4CAF50"))
            badgeDrawable.setColor(Color.parseColor("#E8F5E9")) // Latar hijau pudar
        } else {
            holder.viewStatus.setBackgroundColor(Color.parseColor("#F44336"))
            holder.tvBadge.text = "SALAH"
            holder.tvBadge.setTextColor(Color.parseColor("#F44336"))
            badgeDrawable.setColor(Color.parseColor("#FFEBEE")) // Latar merah pudar
        }

        // Terapkan background yang sudah dibuat ke text view
        holder.tvBadge.background = badgeDrawable

        // ==========================================
        // 3. LOGIKA ACCORDION (ANTI-BUG SCROLL)
        // ==========================================

        // Tab Soal
        val isSoalExpanded = expandedSoalPositions.contains(position)
        holder.layoutContentSoal.visibility = if (isSoalExpanded) View.VISIBLE else View.GONE
        holder.iconExpandSoal.rotation = if (isSoalExpanded) 180f else 0f

        holder.layoutHeaderSoal.setOnClickListener {
            if (expandedSoalPositions.contains(position)) {
                expandedSoalPositions.remove(position)
                holder.layoutContentSoal.visibility = View.GONE
                holder.iconExpandSoal.animate().rotation(0f).setDuration(200).start()
            } else {
                expandedSoalPositions.add(position)
                holder.layoutContentSoal.visibility = View.VISIBLE
                holder.iconExpandSoal.animate().rotation(180f).setDuration(200).start()
            }
        }

        // Tab Jawaban
        val isJawabanExpanded = !collapsedJawabanPositions.contains(position)
        holder.layoutContentJawaban.visibility = if (isJawabanExpanded) View.VISIBLE else View.GONE
        holder.iconExpandJawaban.rotation = if (isJawabanExpanded) 180f else 0f

        holder.layoutHeaderJawaban.setOnClickListener {
            if (!collapsedJawabanPositions.contains(position)) {
                collapsedJawabanPositions.add(position)
                holder.layoutContentJawaban.visibility = View.GONE
                holder.iconExpandJawaban.animate().rotation(0f).setDuration(200).start()
            } else {
                collapsedJawabanPositions.remove(position)
                holder.layoutContentJawaban.visibility = View.VISIBLE
                holder.iconExpandJawaban.animate().rotation(180f).setDuration(200).start()
            }
        }

        // ==========================================
        // 4. RENDER ISI TAB JAWABAN
        // ==========================================

        if (data.tipe == "pilihan_ganda" || data.tipe == "jawaban_ganda") {
            holder.llOptionsList.visibility = View.VISIBLE
            holder.llTextSummary.visibility = View.GONE
            renderOptionsList(holder.llOptionsList, data)
        } else {
            holder.llOptionsList.visibility = View.GONE
            holder.llTextSummary.visibility = View.VISIBLE

            if (isCorrect) {
                holder.layoutJawabanSiswa.setBackgroundColor(Color.parseColor("#E8F5E9"))
                holder.layoutKunci.visibility = View.GONE
            } else {
                holder.layoutJawabanSiswa.setBackgroundColor(Color.parseColor("#FFEBEE"))
                holder.layoutKunci.visibility = View.VISIBLE
            }

            val studentViews = mutableListOf<View>()
            val keyViews = mutableListOf<View>()

            try {
                // Aman dari Crash jika jawaban JSON kosong
                val safeJawabanSiswa = if (data.jawaban_siswa.isNullOrEmpty() || data.jawaban_siswa == "null") "{}" else data.jawaban_siswa.trim()
                val dataSoalStr = data.data_soal?.trim()
                val isDataSoalValid = !dataSoalStr.isNullOrEmpty() && dataSoalStr != "null" && dataSoalStr.startsWith("{")

                val userJson = if (safeJawabanSiswa.startsWith("{")) JSONObject(safeJawabanSiswa) else JSONObject()
                val dbJson = if (isDataSoalValid) JSONObject(dataSoalStr!!) else JSONObject()

                if (data.tipe == "benar_salah") {
                    val arr = dbJson.optJSONArray("pernyataan")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val text = item.optString("text", "")
                            val gambar = item.optString("gambar", "")

                            val cleanText = if (text == "null") "" else text.trim()
                            val cleanGambar = if (gambar == "null") "" else gambar.trim()

                            if (cleanText.isEmpty() && cleanGambar.isEmpty()) continue

                            val kunci = item.optString("correct", "")
                            val ans = userJson.optString(i.toString(), "-")

                            studentViews.add(buildBenarSalahView(context, cleanText, cleanGambar, ans))
                            if (!isCorrect) keyViews.add(buildBenarSalahView(context, cleanText, cleanGambar, kunci))
                        }
                    }
                } else if (data.tipe == "menjodohkan") {
                    val arr = dbJson.optJSONArray("matches")
                    val rightMap = mutableMapOf<String, Pair<String, String>>()

                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val rightText = item.optString("right", "")
                            val rightGambar = item.optString("gambar_right", "")

                            val cleanRightText = if (rightText == "null") "" else rightText.trim()
                            val cleanRightGambar = if (rightGambar == "null") "" else rightGambar.trim()

                            rightMap["R$i"] = Pair(cleanRightText, cleanRightGambar)
                        }

                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val leftText = item.optString("left", "")
                            val leftGambar = item.optString("gambar_left", "")

                            val cleanLeftText = if (leftText == "null") "" else leftText.trim()
                            val cleanLeftGambar = if (leftGambar == "null") "" else leftGambar.trim()

                            val studentAnsId = userJson.optString("L$i", "")
                            val studentRight = rightMap[studentAnsId] ?: Pair("Belum dijawab", "")
                            studentViews.add(buildMenjodohkanView(context, cleanLeftText, cleanLeftGambar, studentRight.first, studentRight.second))

                            if (!isCorrect) {
                                val keyRight = rightMap["R$i"] ?: Pair("-", "")
                                keyViews.add(buildMenjodohkanView(context, cleanLeftText, cleanLeftGambar, keyRight.first, keyRight.second))
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            populateDynamicViews(holder.layoutJawabanSiswa, holder.tvJawabanSiswa, studentViews)
            if (!isCorrect) {
                populateDynamicViews(holder.layoutKunci, holder.tvKunci, keyViews)
            }
        }
    }

    override fun getItemCount(): Int = listSoal.size

    private fun populateDynamicViews(container: LinearLayout, originalTextView: TextView, views: List<View>) {
        originalTextView.visibility = View.GONE
        while (container.childCount > 2) {
            container.removeViewAt(2)
        }
        views.forEach { container.addView(it) }
    }

    // ==========================================
    // BAGIAN BENAR SALAH (Sudah Rata Kiri)
    // ==========================================
    private fun buildBenarSalahView(context: Context, text: String, gambar: String, status: String): View {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24) }
        }

        if (gambar.isNotEmpty() && gambar != "null") {
            val iv = ImageView(context).apply {
                // PERBAIKAN: WRAP_CONTENT dan FIT_START (Rata Kiri)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 120.dpToPx(context)).apply { setMargins(0, 0, 0, 8) }
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_START
            }
            val finalUrl = if (gambar.startsWith("http")) gambar else "https://ujian.smpn4tilkam.cloud/storage/" + gambar

            Glide.with(context)
                .load(finalUrl)
                .override(400, 120)
                .into(iv)
            layout.addView(iv)
        }

        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val tv = TextView(context).apply {
            this.text = if (text.isNotEmpty() && text != "null") "• $text" else ""
            textSize = 14f
            setTextColor(Color.parseColor("#424242"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val badge = TextView(context).apply {
            this.text = if (status == "TRUE") "BENAR" else if (status == "FALSE") "SALAH" else "-"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            val colorStr = if (status == "TRUE") "#4CAF50" else if (status == "FALSE") "#F44336" else "#9E9E9E"
            setTextColor(Color.parseColor(colorStr))
            setPadding(16, 0, 0, 0)
        }

        row.addView(tv)
        row.addView(badge)
        layout.addView(row)

        return layout
    }

    // ==========================================
    // BAGIAN MENJODOHKAN
    // ==========================================
    private fun buildMenjodohkanView(context: Context, leftText: String, leftGambar: String, rightText: String, rightGambar: String): View {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24) }
        }

        val leftLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        if (leftGambar.isNotEmpty() && leftGambar != "null") {
            val iv = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(60.dpToPx(context), 60.dpToPx(context))
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
            }
            val finalUrl = if (leftGambar.startsWith("http")) leftGambar else "https://ujian.smpn4tilkam.cloud/storage/" + leftGambar
            Glide.with(context).load(finalUrl).override(60, 60).centerInside().into(iv)
            leftLayout.addView(iv)
        }
        if (leftText.isNotEmpty() && leftText != "null" && leftText != "-") {
            leftLayout.addView(TextView(context).apply {
                text = leftText; textSize = 12f; gravity = android.view.Gravity.CENTER; setTextColor(Color.parseColor("#424242")); setPadding(0, 8, 0, 0)
            })
        }

        val arrow = TextView(context).apply { text = " ➞ "; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#757575")) }

        val rightLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        if (rightGambar.isNotEmpty() && rightGambar != "null") {
            val iv = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(60.dpToPx(context), 60.dpToPx(context))
                scaleType = ImageView.ScaleType.FIT_CENTER; adjustViewBounds = true
            }
            val finalUrl = if (rightGambar.startsWith("http")) rightGambar else "https://ujian.smpn4tilkam.cloud/storage/" + rightGambar
            Glide.with(context).load(finalUrl).override(60, 60).centerInside().into(iv)
            rightLayout.addView(iv)
        }
        if (rightText.isNotEmpty() && rightText != "null" && rightText != "-") {
            rightLayout.addView(TextView(context).apply {
                text = rightText; textSize = 12f; gravity = android.view.Gravity.CENTER; setTextColor(Color.parseColor("#424242")); setPadding(0, 8, 0, 0)
            })
        }

        layout.addView(leftLayout); layout.addView(arrow); layout.addView(rightLayout)
        return layout
    }

    // ==========================================
    // BAGIAN PILIHAN GANDA
    // ==========================================
    private fun renderOptionsList(container: LinearLayout, data: ReviewSoal) {
        container.removeAllViews()
        val context = container.context

        val opsiData = mutableListOf<Triple<String, String?, String?>>()
        val dataSoalStr = data.data_soal?.trim()

        if (!dataSoalStr.isNullOrEmpty() && dataSoalStr != "null" && dataSoalStr.startsWith("{")) {
            try {
                val dbJson = org.json.JSONObject(dataSoalStr)
                val optionsArr = dbJson.optJSONArray("options")
                if (optionsArr != null && optionsArr.length() > 0) {
                    for (i in 0 until optionsArr.length()) {
                        val item = optionsArr.getJSONObject(i)
                        val id = item.optString("id", "")
                        val text = item.optString("text", "")
                        val gambar = item.optString("gambar", "")

                        val cleanText = if (text == "null") "" else text.trim()
                        val cleanGambar = if (gambar == "null") "" else gambar.trim()

                        if (id.isNotEmpty() && (cleanText.isNotEmpty() || cleanGambar.isNotEmpty())) {
                            opsiData.add(Triple(id, cleanText, if (cleanGambar.isEmpty()) null else cleanGambar))
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (opsiData.isEmpty()) {
            val fallbackOpts = listOf(
                Triple("A", data.opsi_a, data.gambar_a),
                Triple("B", data.opsi_b, data.gambar_b),
                Triple("C", data.opsi_c, data.gambar_c),
                Triple("D", data.opsi_d, data.gambar_d)
            ).filter { 
                val text = it.second
                val img = it.third
                (!text.isNullOrEmpty() && text != "null" && text.trim().isNotEmpty()) || 
                (!img.isNullOrEmpty() && img != "null" && img.trim().isNotEmpty())
            }.map {
                Triple(it.first, if (it.second == "null") "" else it.second?.trim(), if (it.third == "null") null else it.third?.trim())
            }
            opsiData.addAll(fallbackOpts)
        }

        val siswaAnswers = data.jawaban_siswa?.split(",")?.map { it.trim().uppercase() } ?: emptyList()
        val keyAnswers = data.kunci_jawaban?.split(",")?.map { it.trim().uppercase() } ?: emptyList()

        opsiData.forEach { (key, text, imageUrl) ->
            if (text.isNullOrEmpty() && imageUrl.isNullOrEmpty()) return@forEach

            val isSelectedByStudent = siswaAnswers.contains(key)
            val isKey = keyAnswers.contains(key)

            val itemLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16) }
                setPadding(24, 24, 24, 24); gravity = android.view.Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(context, R.drawable.bg_option_selector)
            }

            val contentLayout = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            if (!text.isNullOrEmpty() && text != "-") {
                val tvText = TextView(context).apply {
                    this.text = "$key. $text"; textSize = 14f; setTextColor(Color.parseColor("#424242"))
                }
                contentLayout.addView(tvText)
            } else {
                val tvKey = TextView(context).apply {
                    this.text = "$key."; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#424242"))
                }
                contentLayout.addView(tvKey)
            }

            if (!imageUrl.isNullOrEmpty()) {
                val finalUrl = if (imageUrl.startsWith("http")) imageUrl else "https://ujian.smpn4tilkam.cloud/storage/" + imageUrl
                val iv = ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(60.dpToPx(context), 60.dpToPx(context)).apply { setMargins(0, 16, 0, 0) }
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    adjustViewBounds = true
                }
                Glide.with(context).load(finalUrl).override(60, 60).into(iv)
                contentLayout.addView(iv)
            }

            val imgStatus = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(24.dpToPx(context), 24.dpToPx(context)).apply { setMargins(16, 0, 0, 0) }
                visibility = View.GONE
            }

            if (isSelectedByStudent) {
                if (isKey) {
                    itemLayout.background.setTint(Color.parseColor("#E8F5E9"))
                    setTextColorForLayout(contentLayout, Color.parseColor("#2E7D32"))
                    imgStatus.setImageResource(android.R.drawable.checkbox_on_background); imgStatus.setColorFilter(Color.parseColor("#2E7D32"))
                    imgStatus.visibility = View.VISIBLE
                } else {
                    itemLayout.background.setTint(Color.parseColor("#FFEBEE"))
                    setTextColorForLayout(contentLayout, Color.parseColor("#C62828"))
                    imgStatus.setImageResource(android.R.drawable.ic_delete); imgStatus.setColorFilter(Color.parseColor("#C62828"))
                    imgStatus.visibility = View.VISIBLE
                }
            } else if (isKey) {
                itemLayout.background.setTintList(null)
                setTextColorForLayout(contentLayout, Color.parseColor("#2E7D32"))
                val tvKunci = TextView(context).apply {
                    this.text = "(JAWABAN BENAR)"; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#2E7D32")); setPadding(0, 8, 0, 0)
                }
                contentLayout.addView(tvKunci)
            }

            itemLayout.addView(contentLayout); itemLayout.addView(imgStatus); container.addView(itemLayout)
        }
    }

    private fun setTextColorForLayout(layout: LinearLayout, colorRes: Int) {
        for (i in 0 until layout.childCount) {
            val child = layout.getChildAt(i)
            if (child is TextView) child.setTextColor(colorRes)
        }
    }

    private fun Int.dpToPx(context: Context): Int = (this * context.resources.displayMetrics.density).toInt()
}