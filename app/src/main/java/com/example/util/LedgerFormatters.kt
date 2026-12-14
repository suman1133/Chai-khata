package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val nepaliGroupingLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

fun formatNepaliRupees(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(nepaliGroupingLocale).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    return "Rs. ${formatter.format(amount)}"
}

fun formatKg(kg: Double): String {
    val text = if (kg % 1.0 == 0.0) {
        kg.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", kg).trimEnd('0').trimEnd('.')
    }
    return "$text kg"
}

fun formatCompactNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(date)
}

fun formatShortDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(date)
}
