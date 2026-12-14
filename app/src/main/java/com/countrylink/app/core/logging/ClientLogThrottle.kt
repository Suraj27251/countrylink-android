package com.countrylink.app.core.logging

/**
 * Keeps the app inside the server limits: at most one call per second and at most
 * 60 calls in any rolling minute, per signed-in user.
 *
 * Pure Kotlin with an injectable clock, so it is unit tested without Android.
 */
class ClientLogThrottle(
    private val minGapMillis: Long = 1000L,
    private val windowMillis: Long = 60_000L,
    private val maxPerWindow: Int = 60,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val sentAt = ArrayDeque<Long>()

    /** Returns 0 if a call is allowed now, or the milliseconds to wait first. */
    @Synchronized
    fun waitMillis(): Long {
        val now = clock()
        prune(now)

        val gapWait = if (sentAt.isEmpty()) 0L else (sentAt.last() + minGapMillis - now).coerceAtLeast(0L)
        if (sentAt.size >= maxPerWindow) {
            val windowWait = (sentAt.first() + windowMillis - now).coerceAtLeast(0L)
            return maxOf(gapWait, windowWait)
        }
        return gapWait
    }

    /** Records one attempted call, successful or not, against both limits. */
    @Synchronized
    fun recordCall() {
        sentAt.addLast(clock())
        while (sentAt.size > maxPerWindow) sentAt.removeFirst()
    }

    @Synchronized
    fun callsInWindow(): Int {
        prune(clock())
        return sentAt.size
    }

    private fun prune(now: Long) {
        while (sentAt.isNotEmpty() && now - sentAt.first() >= windowMillis) sentAt.removeFirst()
    }
}
