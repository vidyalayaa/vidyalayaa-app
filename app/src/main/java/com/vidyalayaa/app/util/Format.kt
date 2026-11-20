package com.vidyalayaa.app.util

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val INDIA: ZoneId = ZoneId.of("Asia/Kolkata")

fun JsonObject.text(key: String): String =
    (this[key] as? JsonPrimitive)?.let { runCatching { it.content }.getOrNull() }
        ?.takeIf { it.isNotBlank() && it != "null" } ?: ""

fun JsonObject.num(key: String): Double =
    (this[key] as? JsonPrimitive)?.let { runCatching { it.content.toDoubleOrNull() }.getOrNull() } ?: 0.0

fun JsonObject.flag(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.let { runCatching { it.booleanOrNull }.getOrNull() } ?: false

fun JsonObject.jsonOrNull(key: String): JsonObject? = this[key] as? JsonObject

fun String.pretty(): String {
    if (isBlank()) return "—"
    return replace('_', ' ')
        .lowercase()
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
}

fun String.roleLabel(): String = when (this) {
    "SUPER_ADMIN" -> "Super Admin"
    "school_admin" -> "School Admin"
    "principal" -> "Principal"
    "teacher" -> "Teacher"
    "parent" -> "Parent"
    "student" -> "Student"
    "finance_staff" -> "Finance"
    else -> pretty()
}

fun String.initials(): String =
    split(' ', '.', '_', '-').filter { it.isNotBlank() }.take(2)
        .map { it.first().uppercaseChar() }.joinToString("").ifBlank { "V" }

fun formatDate(value: String?, withYear: Boolean = true): String {
    if (value.isNullOrBlank()) return "—"
    return runCatching {
        val date = if (value.length >= 10) LocalDate.parse(value.take(10)) else return "—"
        val pattern = if (withYear) "d MMM yyyy" else "d MMM"
        date.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
    }.getOrDefault(value)
}

fun formatDateTime(value: String?): String {
    if (value.isNullOrBlank()) return "—"
    return runCatching {
        val cleaned = value.replace(" ", "T").substringBefore('+')
        val date = if (cleaned.length >= 19) LocalDateTime.parse(cleaned.take(19)) else
            LocalDate.parse(cleaned.take(10)).atStartOfDay()
        date.format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH))
    }.getOrDefault(formatDate(value))
}

fun formatTime(value: String?): String {
    if (value.isNullOrBlank()) return "—"
    val raw = value.substringAfterLast(' ').take(8)
    return runCatching {
        LocalDateTime.of(LocalDate.now(), java.time.LocalTime.parse(raw))
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    }.getOrDefault(value)
}

fun todayIso(): String = LocalDate.now(INDIA).toString()

fun isoDaysAgo(days: Long): String = LocalDate.now(INDIA).minusDays(days).toString()

fun isoDaysAhead(days: Long): String = LocalDate.now(INDIA).plusDays(days).toString()

fun formatMoney(amount: Double, currency: String? = "INR"): String {
    return runCatching {
        val fmt = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        fmt.currency = runCatching { java.util.Currency.getInstance(currency ?: "INR") }
            .getOrDefault(java.util.Currency.getInstance("INR"))
        fmt.maximumFractionDigits = 2
        fmt.format(amount)
    }.getOrDefault(amount.toString())
}

fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.ENGLISH, "%.1f", value)

fun relativeTime(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return runCatching {
        val instant = Instant.parse(value)
        val minutes = (System.currentTimeMillis() - instant.toEpochMilli()) / 60000
        when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 1440 -> "${minutes / 60}h ago"
            minutes < 10080 -> "${minutes / 1440}d ago"
            else -> formatDate(value)
        }
    }.getOrDefault(formatDate(value))
}

fun weekdayName(index: Int): String = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
).getOrElse(index) { "—" }
