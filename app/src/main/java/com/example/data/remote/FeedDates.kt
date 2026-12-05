package com.example.data.remote

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Parses feed timestamps (RSS RFC 822/1123 and Atom/ISO 8601) with java.time.
 *
 * An unparseable or implausible date returns `null`. It is never silently replaced by "now",
 * because that made stale stories look fresh and could fire false breaking alerts. Callers store
 * [UNKNOWN] (0) until the v2 schema adds a nullable column (Session 04).
 */
object FeedDates {

    /** Sentinel stored in `publishedAtEpochMs` when a feed gave no usable date. */
    const val UNKNOWN: Long = 0L

    /** Dates further in the future than this are treated as bogus. */
    private const val MAX_FUTURE_SKEW_MS = 48L * 60 * 60 * 1000

    private val zonedFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.RFC_1123_DATE_TIME,                                  // Tue, 1 Dec 2026 14:30:00 +0000 / GMT
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss z", Locale.US),  // ... EST / PST
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm z", Locale.US),     // no seconds
        DateTimeFormatter.ofPattern("d MMM yyyy HH:mm:ss Z", Locale.US),       // no weekday, +0000
        DateTimeFormatter.ofPattern("d MMM yyyy HH:mm:ss z", Locale.US),
        DateTimeFormatter.ISO_OFFSET_DATE_TIME,                                // 2026-12-01T10:00:00+00:00 / Z
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[.SSS]Z", Locale.US) // +0000 without colon
    )

    fun isKnown(epochMs: Long): Boolean = epochMs > UNKNOWN

    /** Returns epoch millis, or `null` when [raw] is blank, unparseable, or far in the future. */
    fun parse(raw: String?, nowEpochMs: Long = System.currentTimeMillis()): Long? {
        val text = raw?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
        if (text.isEmpty()) return null
        val parsed = parseInstant(text) ?: return null
        val ms = parsed.toEpochMilli()
        if (ms <= 0L || ms > nowEpochMs + MAX_FUTURE_SKEW_MS) return null
        return ms
    }

    private fun parseInstant(text: String): Instant? {
        tryParse { Instant.parse(text) }?.let { return it }
        for (formatter in zonedFormatters) {
            tryParse { ZonedDateTime.parse(text, formatter).toInstant() }?.let { return it }
            tryParse { OffsetDateTime.parse(text, formatter).toInstant() }?.let { return it }
        }
        // Zone-less timestamps are assumed to be UTC.
        tryParse { LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME).toInstant(ZoneOffset.UTC) }
            ?.let { return it }
        tryParse { LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay().toInstant(ZoneOffset.UTC) }
            ?.let { return it }
        return null
    }

    private inline fun tryParse(block: () -> Instant): Instant? = try {
        block()
    } catch (_: DateTimeParseException) {
        null
    } catch (_: java.time.DateTimeException) {
        null
    }
}
