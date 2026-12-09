package com.example.pantry.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Expiration dates are stored as UTC midnight milliseconds (the DatePicker format).
// These helpers turn them into calendar days so "today" and "tomorrow" are exact.

fun expiryDate(expiresAt: Long): LocalDate =
    Instant.ofEpochMilli(expiresAt).atZone(ZoneOffset.UTC).toLocalDate()

// Negative = already expired, 0 = expires today, 1 = tomorrow, ...
fun daysUntilExpiry(expiresAt: Long, today: LocalDate = LocalDate.now()): Long =
    expiryDate(expiresAt).toEpochDay() - today.toEpochDay()

// Last millisecond that counts as "expiring within [days] days"
fun expiryLimitMillis(days: Long, today: LocalDate = LocalDate.now()): Long =
    today.plusDays(days + 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1

// Text shown in the list and in the notification
fun expiryLabel(days: Long): String = when {
    days < 0 -> "Expired"
    days == 0L -> "Expires today"
    days == 1L -> "Expires tomorrow"
    else -> "Expires in $days days"
}