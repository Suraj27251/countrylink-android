package com.countrylink.app.core.logging

import com.countrylink.app.core.network.ClientLogRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientLogQueueTest {

    private var now = 0L

    private fun queue(
        maxSize: Int = 100,
        maxFailures: Int = 3,
        cooldown: Long = 1000L
    ) = ClientLogQueue(
        maxSize = maxSize,
        maxConsecutiveFailures = maxFailures,
        cooldownMillis = cooldown,
        clock = { now }
    )

    private fun entry(id: String) = ClientLogEntry(level = "INFO", tag = "test", message = id)

    @Test
    fun `drops the oldest entry when full`() {
        val queue = queue(maxSize = 3)
        queue.offer(entry("1"))
        queue.offer(entry("2"))
        queue.offer(entry("3"))
        queue.offer(entry("4"))

        assertEquals(3, queue.size())
        assertEquals("2", queue.poll()?.message)
        assertEquals("3", queue.poll()?.message)
        assertEquals("4", queue.poll()?.message)
        assertNull(queue.poll())
    }

    @Test
    fun `success resets the failure count`() {
        val queue = queue(maxFailures = 3)
        queue.onFailure()
        queue.onFailure()
        queue.onSuccess()
        queue.onFailure()
        queue.onFailure()
        assertFalse(queue.isBlocked())
        queue.onFailure()
        assertTrue(queue.isBlocked())
    }

    @Test
    fun `blocks after repeated failures and recovers after the cooldown`() {
        val queue = queue(maxFailures = 3, cooldown = 1000L)
        now = 500L
        repeat(3) { queue.onFailure() }
        assertTrue(queue.isBlocked())

        now = 1499L
        assertTrue(queue.isBlocked())

        now = 1500L
        assertFalse(queue.isBlocked())
    }

    @Test
    fun `peek keeps the entry until it is polled`() {
        val queue = queue()
        queue.offer(entry("1"))
        assertEquals("1", queue.peek()?.message)
        assertEquals(1, queue.size())
        assertEquals("1", queue.poll()?.message)
        assertTrue(queue.isEmpty())
    }

    @Test
    fun `request body matches the agreed backend keys`() {
        val json = Json { explicitNulls = false }
            .encodeToString(ClientLogRequest(level = "INFO", tag = "network", message = "hi", device = "d1"))

        assertEquals("""{"level":"INFO","tag":"network","message":"hi","device":"d1"}""", json)
    }
}
