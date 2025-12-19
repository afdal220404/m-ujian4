package com.example.ujiansmp4.fragment

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ujiansmp4.LoginActivity // Sesuaikan dengan nama Activity Login Anda
import com.example.ujiansmp4.R
import com.example.ujiansmp4.api.RetrofitClient
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {

    private var siswaId: Int = 0

    // Views
    private lateinit var tvNama: TextView
    private lateinit var tvDetail: TextView
    private lateinit var tvRata: TextView
    private lateinit var tvTotal: TextView
    private lateinit var tvMapel: TextView
    private lateinit var btnGantiPass: Button
    private lateinit var btnLogout: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profil, container, false)

        // Binding
        tvNama = view.findViewById(R.id.tv_prof_nama)
        tvDetail = view.findViewById(R.id.tv_prof_detail)
        tvRata = view.findViewById(R.id.tv_stat_rata)
        tvTotal = view.findViewById(R.id.tv_stat_total)
        tvMapel = view.findViewById(R.id.tv_stat_mapel)
        btnGantiPass = view.findViewById(R.id.btn_ganti_password)
        btnLogout = view.findViewById(R.id.btn_logout)

        // Ambil ID dari Arguments
        arguments?.let {
            siswaId = it.getInt("SISWA_ID", 0)
        }

        if (siswaId != 0) {
            loadProfilData()
        }

        // Setup Buttons
        btnGantiPass.setOnClickListener { showDialogGantiPassword() }
        btnLogout.setOnClickListener { doLogout() }

        return view
    }

    private fun loadProfilData() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getProfilSiswa(siswaId)
                if (response.isSuccessful && response.body()?.status == "success") {
                    val data = response.body()?.data
                    if (data != null) {
                        // Set Profil
                        tvNama.text = data.profil.nama_lengkap
                        tvDetail.text = "Kelas ${data.profil.kelas} | NISN: ${data.profil.nisn}"

                        // Set Stats
                        tvRata.text = data.stats.rata_total
                        tvTotal.text = data.stats.total_ujian.toString()
                        tvMapel.text = data.stats.mapel_terkuat
                    }
                }
            } catch (e: Exception) {
                // Handle Error silent
            }
        }
    }

    private fun showDialogGantiPassword() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_ganti_password, null)
        val etOld = dialogView.findViewById<EditText>(R.id.et_old_pass)
        val etNew = dialogView.findViewById<EditText>(R.id.et_new_pass)
        val etConfirm = dialogView.findViewById<EditText>(R.id.et_confirm_pass)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Ganti Password")
            .setView(dialogView)
            .setPositiveButton("Simpan", null) // Set null dulu agar tidak auto-close
            .setNegativeButton("Batal", null)
            .create()

        dialog.show()

        // Override onClick PositiveButton agar bisa validasi tanpa close dialog
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val oldPass = etOld.text.toString()
            val newPass = etNew.text.toString()
            val confirmPass = etConfirm.text.toString()

            if (oldPass.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(context, "Mohon isi semua kolom", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                Toast.makeText(context, "Password baru tidak cocok", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Panggil API Ganti Password
            performChangePassword(oldPass, newPass, dialog)
        }
    }

    private fun performChangePassword(old: String, new: String, dialog: AlertDialog) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.changePassword(siswaId, old, new)
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(context, "Password berhasil diubah!", Toast.LENGTH_LONG).show()
                    dialog.dismiss()
                } else {
                    val msg = response.body()?.message ?: "Gagal mengubah password"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error koneksi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun doLogout() {
        // Hapus SharedPreferences Sesi (Jika ada)
        val sharedPref = activity?.getSharedPreferences("USER_SESSION", Context.MODE_PRIVATE)
        sharedPref?.edit()?.clear()?.apply()

        // Kembali ke Login Activity
        val intent = Intent(activity, LoginActivity::class.java)
        // Clear task agar tidak bisa back ke halaman ini
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        activity?.finish()
    }
}