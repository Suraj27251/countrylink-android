package com.countrylink.app.core.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class TimeParserTest {

    private val expected = Instant.parse("2026-12-13T10:00:00Z").toEpochMilli()

    @Test
    fun `parses RFC 1123 http-date from flask`() {
        assertEquals(expected, TimeParser.parseToEpochMillis("Sun, 13 Dec 2026 10:00:00 GMT"))
    }

    @Test
    fun `parses ISO instant`() {
        assertEquals(expected, TimeParser.parseToEpochMillis("2026-12-13T10:00:00Z"))
    }

    @Test
    fun `parses ISO offset`() {
        assertEquals(expected, TimeParser.parseToEpochMillis("2026-12-13T10:00:00+00:00"))
    }

    @Test
    fun `parses mysql datetime as utc`() {
        assertEquals(expected, TimeParser.parseToEpochMillis("2026-12-13 10:00:00"))
    }

    @Test
    fun `parses epoch millis`() {
        assertEquals(expected, TimeParser.parseToEpochMillis(expected.toString()))
    }

    @Test
    fun `parses epoch seconds`() {
        assertEquals(expected, TimeParser.parseToEpochMillis((expected / 1000).toString()))
    }

    @Test
    fun `blank and invalid values return null`() {
        assertNull(TimeParser.parseToEpochMillis(null))
        assertNull(TimeParser.parseToEpochMillis("   "))
        assertNull(TimeParser.parseToEpochMillis("not-a-date"))
    }
}
