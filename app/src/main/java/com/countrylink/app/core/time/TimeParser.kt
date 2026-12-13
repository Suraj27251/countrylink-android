package com.countrylink.app.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The Flask backend serialises datetimes with its default JSON provider, which emits
 * RFC 1123 / HTTP-date strings (e.g. "Sun, 13 Dec 2026 10:00:00 GMT"). Different
 * endpoints and MySQL drivers may also return ISO-8601, "yyyy-MM-dd HH:mm:ss" or epoch
 * millis, so accept all of them and normalise to epoch millis (UTC).
 */
object TimeParser {
    private val sqlFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val sqlWithFraction = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS")
    private val isoLocal = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    fun parseToEpochMillis(raw: String?): Long? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null

        // Epoch seconds/millis as a bare number.
        if (value.all { it.isDigit() } && value.length >= 10) {
            val number = value.toLongOrNull() ?: return null
            return if (value.length >= 13) number else number * 1000
        }

        runCatching { return Instant.parse(value).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(value).toInstant().toEpochMilli() }
        runCatching {
            return LocalDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
                .atZone(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        runCatching { return LocalDateTime.parse(value, isoLocal).atZone(ZoneOffset.UTC).toInstant().toEpochMilli() }
        runCatching { return LocalDateTime.parse(value, sqlWithFraction).atZone(ZoneOffset.UTC).toInstant().toEpochMilli() }
        runCatching { return LocalDateTime.parse(value, sqlFormatter).atZone(ZoneOffset.UTC).toInstant().toEpochMilli() }
        runCatching {
            return LocalDate.parse(value, isoDate).atStartOfDay().atZone(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        // Last resort: drop a trailing timezone name the RFC formatter may not accept.
        val stripped = value.replace(Regex("\\s+(GMT|UTC|Z)$"), "")
        runCatching {
            return LocalDateTime.parse(stripped, sqlFormatter).atZone(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        return null
    }

    fun toLocalDateTime(epochMillis: Long?): LocalDateTime? =
        epochMillis?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
}
