package com.example.utils

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")
    private val currencyFormat = NumberFormat.getCurrencyInstance(indianLocale).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    private val expiryFormat = SimpleDateFormat("MM/yyyy", Locale.ENGLISH)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val dateOnlyFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    fun formatInr(amount: Double): String = currencyFormat.format(amount)

    fun formatExpiry(millis: Long): String = expiryFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatDate(millis: Long): String = dateOnlyFormat.format(Date(millis))

    fun parseExpiryInput(mmYyyy: String): Long? {
        val trimmed = mmYyyy.trim()
        val parts = trimmed.split("/", "-")
        if (parts.size != 2) return null
        val month = parts[0].toIntOrNull() ?: return null
        val yearRaw = parts[1].toIntOrNull() ?: return null
        val year = if (yearRaw < 100) 2000 + yearRaw else yearRaw
        if (month !in 1..12 || year !in 2020..2099) return null
        val cal = java.util.Calendar.getInstance()
        cal.set(year, month - 1, 1, 23, 59, 59)
        cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
        return cal.timeInMillis
    }
}
