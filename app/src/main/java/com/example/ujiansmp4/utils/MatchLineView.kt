package com.example.ujiansmp4.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import android.view.View

// Class khusus untuk menggambar garis antar titik
class MatchLineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    // Data pasangan titik (Mulai -> Akhir, Warna)
    private val connections = mutableListOf<Triple<PointF, PointF, Int>>()
    private val paint = Paint().apply {
        strokeWidth = 8f
        style = Paint.Style.STROKE
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
    }

    // Fungsi untuk menambah garis baru
    fun addConnection(start: PointF, end: PointF, color: Int) {
        connections.add(Triple(start, end, color))
        invalidate() // Gambar ulang
    }

    // Hapus semua garis (misal saat reset)
    fun clear() {
        connections.clear()
        invalidate()
    }

    // Fungsi bawaan Android untuk menggambar
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for ((start, end, color) in connections) {
            paint.color = color
            canvas.drawLine(start.x, start.y, end.x, end.y, paint)
        }
    }
}