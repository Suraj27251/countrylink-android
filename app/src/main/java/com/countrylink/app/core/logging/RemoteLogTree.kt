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
 * Timber tree that forwards app logs to the backend log file.
 *
 * Behaviour that keeps the app safe:
 * - Only INFO and above are queued, so verbose/debug traffic is not shipped.
 * - Entries go into a bounded queue; a slow or missing endpoint drops the oldest lines.
 * - Uploads run on an IO coroutine and are rate limited, never on the calling thread.
 * - After repeated failures the queue stops trying for a cooldown, so a 404 endpoint
 *   costs at most three requests per five minutes.
 * - Nothing here throws, and the tree ignores its own log calls to avoid recursion.
 */
@Singleton
class RemoteLogTree @Inject constructor(
    private val uploader: RemoteLogUploader
) : Timber.Tree() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = ClientLogQueue()
    private val draining = AtomicBoolean(false)
    private val insideLog = ThreadLocal.withInitial { false }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority < Log.INFO) return
        if (insideLog.get()) return
        insideLog.set(true)
        try {
            val text = buildString {
                append(message)
                if (t != null) {
                    if (isNotEmpty()) append(" | ")
                    append(t.javaClass.simpleName)
                    append(": ")
                    append(t.message.orEmpty())
                }
            }.take(MAX_MESSAGE_CHARS)
            if (text.isBlank()) return
            queue.offer(ClientLogEntry(level = levelOf(priority), tag = tag ?: DEFAULT_TAG, message = text))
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

    private fun schedule() {
        if (!draining.compareAndSet(false, true)) return
        scope.launch {
            try {
                drain()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (ignored: Throwable) {
                // Swallow: the app keeps running even if uploads fail.
            } finally {
                draining.set(false)
            }
        }
    }

    private suspend fun drain() {
        var sent = 0
        while (sent < MAX_PER_DRAIN && !queue.isBlocked()) {
            val entry = queue.peek() ?: return
            when (uploader.upload(entry)) {
                SendOutcome.SENT -> {
                    queue.poll()
                    queue.onSuccess()
                    sent += 1
                    delay(SEND_INTERVAL_MS)
                }
                SendOutcome.SKIPPED -> return // not signed in: keep the entry, retry later
                SendOutcome.FAILED -> {
                    queue.onFailure()
                    if (queue.isBlocked()) return
                }
            }
        }
    }

    private companion object {
        const val DEFAULT_TAG = "countrylink"
        const val MAX_MESSAGE_CHARS = 4000
        const val MAX_PER_DRAIN = 20
        const val SEND_INTERVAL_MS = 1000L
    }
}
