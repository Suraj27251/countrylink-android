package com.countrylink.app.core.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientLogThrottleTest {

    private var now = 0L
    private fun throttle() = ClientLogThrottle(
        minGapMillis = 1000L,
        windowMillis = 60_000L,
        maxPerWindow = 60,
        clock = { now }
    )

    @Test
    fun `first call is allowed at once`() {
        assertEquals(0L, throttle().waitMillis())
    }

    @Test
    fun `second call waits for the one second gap`() {
        val throttle = throttle()
        now = 5000L
        throttle.recordCall()
        // Right after a call the one second gap applies.
        assertEquals(1000L, throttle.waitMillis())

        now = 5300L
        assertEquals(700L, throttle.waitMillis())

        now = 6000L
        assertEquals(0L, throttle.waitMillis())
    }

    @Test
    fun `stops at sixty calls in a minute`() {
        val throttle = throttle()
        repeat(60) { index ->
            now = 1000L + index * 1000L
            throttle.recordCall()
        }
        assertEquals(60, throttle.callsInWindow())

        // 60 calls landed between 1000 and 60000; the oldest frees up one minute later.
        now = 60_500L
        assertTrue(throttle.waitMillis() > 0L)

        now = 61_500L
        assertEquals(0L, throttle.waitMillis())
    }

    @Test
    fun `old calls leave the window`() {
        val throttle = throttle()
        now = 0L
        repeat(5) {
            throttle.recordCall()
            now += 1000L
        }
        now = 120_000L
        assertEquals(0, throttle.callsInWindow())
        assertEquals(0L, throttle.waitMillis())
    }
}
