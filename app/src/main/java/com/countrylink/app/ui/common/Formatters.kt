package com.countrylink.app.ui.common

import com.countrylink.app.core.time.TimeParser
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Formatters {
    private val timeOnly = DateTimeFormatter.ofPattern("HH:mm")
    private val dayMonth = DateTimeFormatter.ofPattern("dd MMM")
    private val dayMonthTime = DateTimeFormatter.ofPattern("dd MMM, HH:mm")

    fun conversationTime(epochMillis: Long?): String {
        val dateTime = TimeParser.toLocalDateTime(epochMillis) ?: return ""
        return when {
            dateTime.toLocalDate() == LocalDate.now() -> timeOnly.format(dateTime)
            dateTime.year == LocalDate.now().year -> dayMonth.format(dateTime)
            else -> DateTimeFormatter.ofPattern("dd/MM/yy").format(dateTime)
        }
    }

    fun messageTime(epochMillis: Long): String {
        val dateTime = TimeParser.toLocalDateTime(epochMillis) ?: return ""
        return if (dateTime.toLocalDate() == LocalDate.now()) {
            timeOnly.format(dateTime)
        } else {
            dayMonthTime.format(dateTime)
        }
    }

    fun initials(name: String): String = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
}
