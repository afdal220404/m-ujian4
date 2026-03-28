package com.example.ujiansmp4.model

data class BankSoalResponse(
    val status: String,
    val data: List<BankSoal>?,
    val mapels: List<String>?
)
