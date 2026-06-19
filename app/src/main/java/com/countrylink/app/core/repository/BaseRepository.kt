package com.countrylink.app.core.repository

import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.network.ApiEnvelope

abstract class BaseRepository {
    protected suspend fun <T> safeApiCall(block: suspend () -> ApiEnvelope<T>): ApiResult<T> = try {
        val envelope = block()
        val data = envelope.data
        if (envelope.success && data != null) ApiResult.Success(data)
        else ApiResult.Error(IllegalStateException(envelope.error?.message ?: "Unknown API error"), envelope.requestId)
    } catch (throwable: Throwable) {
        ApiResult.Error(throwable)
    }
}
