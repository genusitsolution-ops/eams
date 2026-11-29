package com.mark2day.eams.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Date/time helpers. The server is authoritative for attendance times; `device_time` is sent
 * for forensics only, and server timestamps (UTC ISO-8601) are rendered in the device zone.
 */
object TimeUtils {
    private val displayDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val displayDateShort = DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH)
    private val displayDateTime = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val displayTime = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    val apiDate: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /** Current device time as ISO-8601 with offset, e.g. `2026-10-10T22:10:05+05:30`. */
    fun deviceTimeIso(): String =
        OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    /** `YYYY-MM-DD` → `10 Oct 2026`; returns the input unchanged if it cannot be parsed. */
    fun formatDate(apiDate: String?): String {
        if (apiDate.isNullOrBlank()) return "--"
        return runCatching { LocalDate.parse(apiDate.take(10)).format(displayDate) }.getOrDefault(apiDate)
    }

    fun formatDateShort(apiDate: String?): String {
        if (apiDate.isNullOrBlank()) return "--"
        return runCatching { LocalDate.parse(apiDate.take(10)).format(displayDateShort) }.getOrDefault(apiDate)
    }

    /** Server UTC ISO timestamp → local `10 Oct 2026, 09:15 AM`. */
    fun formatIsoDateTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "--"
        return runCatching {
            Instant.parse(iso).atZone(ZoneId.systemDefault()).format(displayDateTime)
        }.getOrElse {
            runCatching { OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).format(displayDateTime) }
                .getOrDefault(iso)
        }
    }

    fun formatIsoTime(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).format(displayTime) }.getOrNull()
    }

    fun toApiDate(epochMillisUtc: Long): String =
        Instant.ofEpochMilli(epochMillisUtc).atZone(ZoneId.of("UTC")).toLocalDate().format(apiDate)

    fun todayApiDate(): String = LocalDate.now().format(apiDate)

    /** `net_minutes` → `7h 45m`. */
    /** v1.2.0 — "m:ss" for short countdowns (password lock). */
    fun formatCountdown(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun minutesToHours(minutes: Int?): String {
        if (minutes == null || minutes <= 0) return "0h 0m"
        return "${minutes / 60}h ${minutes % 60}m"
    }
}
