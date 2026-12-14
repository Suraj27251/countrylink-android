package com.countrylink.app.core.logging

import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Timber tree that forwards app logs to POST /api/v1/logs/client.
 *
 * How it stays safe for the app:
 * - Only INFO and above are queued, so verbose/debug traffic is not shipped.
 * - Text is redacted before it leaves the device (tokens, passwords, OTPs).
 * - Entries go into a bounded queue and are written to disk, so entries taken while
 *   offline survive and are sent when the network returns.
 * - All uploads run on an IO coroutine and obey the server limits: one call per second,
 *   60 per minute. The caller thread only appends to a list.
 * - A missing endpoint, a 401, a 429 or a dead network never throws and never blocks.
 *   Three failures in a row pause sending for a cooldown, then it retries.
 */
@Singleton
class RemoteLogTree @Inject constructor(
    private val uploader: RemoteLogUploader,
    private val spool: ClientLogSpool
) : Timber.Tree() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = ClientLogQueue()
    private val throttle = ClientLogThrottle()
    private val draining = AtomicBoolean(false)
    private val insideLog = ThreadLocal.withInitial<Boolean> { false }

    @Volatile
    private var restored = false

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority < Log.INFO) return
        if (insideLog.get() == true) return
        insideLog.set(true)
        try {
            val text = ClientLogRedactor.redact(
                buildString {
                    append(message)
                    if (t != null) {
                        if (isNotEmpty()) append(" | ")
                        append(t.javaClass.simpleName)
                        append(": ")
                        append(t.message.orEmpty())
                    }
                }
            ).take(MAX_MESSAGE_CHARS)
            if (text.isBlank()) return
            queue.offer(
                ClientLogEntry(
                    level = levelOf(priority),
                    tag = (tag ?: DEFAULT_TAG).take(MAX_TAG_CHARS),
                    message = text
                )
            )
            schedule()
        } catch (ignored: Throwable) {
            // Logging must never break the caller.
        } finally {
            insideLog.set(false)
        }
    }

    private fun levelOf(priority: Int): String = when (priority) {
        Log.ERROR, Log.ASSERT -> "ERROR"
        Log.WARN -> "WARN"
        else -> "INFO"
    }

    /** Starts the worker if it is not already running. Cheap to call on every log line. */
    private fun schedule() {
        if (!draining.compareAndSet(false, true)) return
        scope.launch {
            try {
                work()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (ignored: Throwable) {
                // Swallow: the app keeps running even if uploads fail.
            } finally {
                draining.set(false)
            }
        }
    }

    private suspend fun work() {
        restoreFromDisk()
        while (true) {
            if (queue.isEmpty()) {
                persist()
                return
            }
            if (queue.isBlocked()) {
                persist()
                delay(queue.blockedRemainingMillis().coerceAtLeast(MIN_RETRY_MS))
                continue
            }
            val wait = throttle.waitMillis()
            if (wait > 0) {
                delay(wait)
                continue
            }
            val entry = queue.peek() ?: return
            when (uploader.upload(entry)) {
                SendOutcome.SENT -> {
                    queue.poll()
                    queue.onSuccess()
                    throttle.recordCall()
                    persist()
                }
                SendOutcome.SKIPPED -> {
                    // Signed out: keep everything queued and try again after the next login.
                    persist()
                    return
                }
                SendOutcome.FAILED -> {
                    queue.onFailure()
                    throttle.recordCall()
                    persist()
                }
            }
        }
    }

    private fun restoreFromDisk() {
        if (restored) return
        restored = true
        runCatching { spool.load() }.getOrDefault(emptyList()).let { queue.restore(it) }
    }

    private fun persist() {
        runCatching { spool.save(queue.snapshot()) }
    }

    private companion object {
        const val DEFAULT_TAG = "countrylink"
        const val MAX_TAG_CHARS = 64
        const val MAX_MESSAGE_CHARS = 4000
        const val MIN_RETRY_MS = 1000L
    }
}
