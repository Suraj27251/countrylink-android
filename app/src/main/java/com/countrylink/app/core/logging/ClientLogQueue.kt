package com.countrylink.app.core.logging

import kotlinx.serialization.Serializable

/** One client log line waiting for upload. */
@Serializable
data class ClientLogEntry(
    val level: String,
    val tag: String,
    val message: String,
    val queuedAt: Long = System.currentTimeMillis()
)

/**
 * Bounded FIFO of client log entries plus a failure circuit breaker.
 *
 * The queue never grows without limit: when it is full the oldest entry is dropped,
 * so a slow or missing endpoint cannot grow memory. After [maxConsecutiveFailures]
 * failed uploads the queue blocks until [cooldownMillis] has passed.
 *
 * This class is pure Kotlin so it can be unit tested without Android.
 */
class ClientLogQueue(
    private val maxSize: Int = 100,
    private val maxConsecutiveFailures: Int = 3,
    private val cooldownMillis: Long = 5 * 60 * 1000L,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val entries = ArrayDeque<ClientLogEntry>()
    private var consecutiveFailures = 0
    private var blockedUntil = 0L

    @Synchronized
    fun offer(entry: ClientLogEntry) {
        if (entries.size >= maxSize) entries.removeFirst()
        entries.addLast(entry)
    }

    @Synchronized
    fun peek(): ClientLogEntry? = entries.firstOrNull()

    @Synchronized
    fun poll(): ClientLogEntry? = entries.removeFirstOrNull()

    @Synchronized
    fun isEmpty(): Boolean = entries.isEmpty()

    @Synchronized
    fun size(): Int = entries.size

    @Synchronized
    fun snapshot(): List<ClientLogEntry> = entries.toList()

    /** Merges entries read back from disk in front of what is already queued. */
    @Synchronized
    fun restore(saved: List<ClientLogEntry>) {
        if (saved.isEmpty()) return
        val merged = (saved + entries).takeLast(maxSize)
        entries.clear()
        entries.addAll(merged)
    }

    /** True while the breaker is open, so no upload should be attempted. */
    @Synchronized
    fun isBlocked(): Boolean = clock() < blockedUntil

    /** Milliseconds left on the breaker, or 0 when it is closed. */
    @Synchronized
    fun blockedRemainingMillis(): Long = (blockedUntil - clock()).coerceAtLeast(0L)

    @Synchronized
    fun onSuccess() {
        consecutiveFailures = 0
        blockedUntil = 0L
    }

    @Synchronized
    fun onFailure() {
        consecutiveFailures += 1
        if (consecutiveFailures >= maxConsecutiveFailures) {
            blockedUntil = clock() + cooldownMillis
            consecutiveFailures = 0
        }
    }
}
