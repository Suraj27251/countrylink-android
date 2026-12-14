package com.countrylink.app.core.logging

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps queued log entries on disk, so entries written while the phone is offline
 * survive a process restart and are sent when the network comes back.
 *
 * Writes go to a temporary file first, then replace the real one, so a crash in the
 * middle cannot leave a broken file behind. Every call is failure tolerant: a broken
 * or full disk must never break the app.
 */
@Singleton
class ClientLogSpool @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val file = File(context.filesDir, FILE_NAME)
    private val serializer = ListSerializer(ClientLogEntry.serializer())

    fun load(now: Long = System.currentTimeMillis()): List<ClientLogEntry> = runCatching {
        if (!file.exists()) return emptyList()
        json.decodeFromString(serializer, file.readText())
            .filter { now - it.queuedAt < MAX_AGE_MILLIS }
    }.getOrDefault(emptyList())

    fun save(entries: List<ClientLogEntry>) {
        runCatching {
            if (entries.isEmpty()) {
                file.delete()
                return
            }
            val temp = File(file.parentFile, "$FILE_NAME.tmp")
            temp.writeText(json.encodeToString(serializer, entries))
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
        }
    }

    private companion object {
        const val FILE_NAME = "client-log-queue.json"
        const val MAX_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}
