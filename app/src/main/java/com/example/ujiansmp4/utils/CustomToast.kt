package com.example.ujiansmp4.utils

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import com.example.ujiansmp4.R

object CustomToast {

    fun success(context: Context, message: String) {
        show(context, message, R.color.colorPrimary, android.R.drawable.checkbox_on_background)
    }

    fun error(context: Context, message: String) {
        show(context, message, android.R.color.holo_red_dark, android.R.drawable.ic_delete)
    }

    private fun show(context: Context, message: String, colorResId: Int, iconResId: Int) {
        // 1. Inflate Layout yang baru kita buat
        val inflater = LayoutInflater.from(context)
        val layout = inflater.inflate(R.layout.layout_custom_toast, null)

        // 2. Set Text dan Icon
        val text: TextView = layout.findViewById(R.id.toast_text)
        val card: CardView = layout.findViewById(R.id.card_toast)

        text.text = message

        // Ganti warna background CardView
        card.setCardBackgroundColor(context.resources.getColor(colorResId, null))

        // 3. Buat dan Tampilkan Toast
        val toast = Toast(context)
        toast.duration = Toast.LENGTH_LONG
        toast.view = layout // Pasang layout custom kita

        // Opsional: Atur posisi (misal di tengah layar)
        // toast.setGravity(Gravity.CENTER, 0, 0)

        toast.show()
    }
}