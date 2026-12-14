package com.countrylink.app.core.logging

import com.countrylink.app.core.datastore.JwtTokenStore
import com.countrylink.app.core.network.ClientLogRequest
import com.countrylink.app.core.network.CountryLinkApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Outcome of one upload attempt. */
enum class SendOutcome { SENT, SKIPPED, FAILED }

/**
 * Sends one client log entry to POST /logs/client.
 *
 * This class never throws. A missing endpoint, a server error, a network drop or a
 * signed-out session all just produce an outcome, so logging can never break the app.
 */
@Singleton
class RemoteLogUploader @Inject constructor(
    private val api: CountryLinkApi,
    private val tokens: JwtTokenStore
) {
    suspend fun upload(entry: ClientLogEntry): SendOutcome = try {
        if (!tokens.hasSession.first()) {
            SendOutcome.SKIPPED
        } else {
            val device = runCatching { tokens.deviceId() }.getOrNull()?.take(MAX_DEVICE_CHARS)
            val response = api.uploadClientLog(
                ClientLogRequest(
                    level = entry.level,
                    tag = entry.tag,
                    message = entry.message,
                    device = device
                )
            )
            if (response.isSuccessful) SendOutcome.SENT else SendOutcome.FAILED
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (ignored: Throwable) {
        SendOutcome.FAILED
    }

    private companion object {
        const val MAX_DEVICE_CHARS = 128
    }
}
