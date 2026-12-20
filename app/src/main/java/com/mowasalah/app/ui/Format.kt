package com.mowasalah.app.ui

import com.mowasalah.app.domain.SessionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone: ZoneId = ZoneId.systemDefault()

fun money(amount: Double): String = String.format(Locale.US, "%.2f", amount)

fun moneyWithLabel(amount: Double, label: String): String = "${money(amount)} $label"

fun clock(epoch: Long): String {
    if (epoch <= 0L) return "—"
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("ar"))
    return formatter.format(Instant.ofEpochMilli(epoch).atZone(zone))
}

fun fullDate(epoch: Long): String {
    if (epoch <= 0L) return "—"
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy، h:mm a", Locale.forLanguageTag("ar"))
    return formatter.format(Instant.ofEpochMilli(epoch).atZone(zone))
}

fun shortDay(epoch: Long): String {
    val formatter = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("ar"))
    return formatter.format(Instant.ofEpochMilli(epoch).atZone(zone))
}

fun firstName(name: String): String = name.trim().substringBefore(" ").ifBlank { name.ifBlank { "بك" } }

fun SessionStatus.arabic(): String = when (this) {
    SessionStatus.PENDING_PAYMENT -> "بانتظار الدفع"
    SessionStatus.PAID -> "مدفوعة"
    SessionStatus.EXITED -> "اكتملت"
    SessionStatus.CANCELLED -> "أُلغي الحجز"
}

fun lastSevenDays(paidAt: List<Pair<Long, Double>>): List<Pair<String, Double>> {
    val today = LocalDate.now(zone)
    return (6 downTo 0).map { offset ->
        val day = today.minusDays(offset.toLong())
        val total = paidAt.filter { (epoch, _) ->
            Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate() == day
        }.sumOf { it.second }
        val labelEpoch = day.atStartOfDay(zone).toInstant().toEpochMilli()
        shortDay(labelEpoch) to total
    }
}

enum class ReportPeriod(val label: String) { TODAY("اليوم"), WEEK("الأسبوع"), MONTH("الشهر") }

fun ReportPeriod.startMillis(): Long {
    val today = LocalDate.now(zone)
    val start = when (this) {
        ReportPeriod.TODAY -> today
        ReportPeriod.WEEK -> today.minusDays(6)
        ReportPeriod.MONTH -> today.withDayOfMonth(1)
    }
    return start.atStartOfDay(zone).toInstant().toEpochMilli()
}
