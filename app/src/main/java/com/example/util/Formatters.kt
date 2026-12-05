package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val idLocale = Locale("id", "ID")
    private val currencyFormat = NumberFormat.getCurrencyInstance(idLocale).apply {
        maximumFractionDigits = 0
    }

    fun rupiah(amount: Long): String {
        return currencyFormat.format(amount).replace("Rp", "Rp ")
    }

    fun todayIso(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return "Belum pernah"
        return SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale).format(Date(ms))
    }

    fun romanMonthNow(): String {
        val month = SimpleDateFormat("MM", Locale.US).format(Date()).toIntOrNull() ?: 12
        return listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
            .getOrElse(month - 1) { "XII" }
    }

    fun currentYear(): String {
        return SimpleDateFormat("yyyy", Locale.US).format(Date())
    }
}
