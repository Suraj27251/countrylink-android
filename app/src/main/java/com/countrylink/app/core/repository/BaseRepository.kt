package com.countrylink.app.core.repository

import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.network.ApiEnvelope
import com.countrylink.app.core.network.ApiEnvelopeParser
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import timber.log.Timber
import java.io.IOException

abstract class BaseRepository(protected val json: Json) {
    protected suspend fun <T> apiCall(block: suspend () -> ApiEnvelope<T>): ApiResult<T> = try {
        val envelope = block()
        val data = envelope.data
        if (envelope.success && data != null) {
            ApiResult.Success(data)
        } else {
            val error = toApiError(envelope)
            Timber.w("api failure code=%s request_id=%s", error.code, error.requestId)
            ApiResult.Error(error)
        }
    } catch (throwable: HttpException) {
        val error = ApiEnvelopeParser.toError(throwable, json)
        Timber.w("http failure status=%d reason=%s", throwable.code(), error.message)
        ApiResult.Error(error)
    } catch (io: IOException) {
        Timber.w(io, "network failure")
        ApiResult.Error(AppError.Network(io))
    } catch (throwable: Throwable) {
        Timber.e(throwable, "unexpected api failure")
        ApiResult.Error(AppError.Unknown(throwable))
    }

    protected suspend fun action(block: suspend () -> ApiEnvelope<*>) {
        try {
            val envelope = block()
            if (!envelope.success) {
                val error = toApiError(envelope)
                Timber.w("api failure code=%s request_id=%s", error.code, error.requestId)
                throw error
            }
        } catch (throwable: HttpException) {
            val error = ApiEnvelopeParser.toError(throwable, json)
            Timber.w("http failure status=%d reason=%s", throwable.code(), error.message)
            throw error
        } catch (io: IOException) {
            Timber.w(io, "network failure")
            throw AppError.Network(io)
        }
    }

    private fun toApiError(envelope: ApiEnvelope<*>): AppError.Api = AppError.Api(
        code = envelope.error ?: "API_ERROR",
        message = envelope.message ?: "Request failed",
        requestId = envelope.requestId
    )
}
