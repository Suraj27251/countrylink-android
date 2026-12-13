package com.countrylink.app.core.repository

import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.network.ApiEnvelope
import com.countrylink.app.core.network.ApiEnvelopeParser
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

abstract class BaseRepository(protected val json: Json) {
    protected suspend fun <T> apiCall(block: suspend () -> ApiEnvelope<T>): ApiResult<T> = try {
        val envelope = block()
        val data = envelope.data
        if (envelope.success && data != null) {
            ApiResult.Success(data)
        } else {
            ApiResult.Error(toApiError(envelope))
        }
    } catch (throwable: HttpException) {
        ApiResult.Error(ApiEnvelopeParser.toError(throwable, json))
    } catch (io: IOException) {
        ApiResult.Error(AppError.Network(io))
    } catch (throwable: Throwable) {
        ApiResult.Error(AppError.Unknown(throwable))
    }

    protected suspend fun action(block: suspend () -> ApiEnvelope<*>) {
        try {
            val envelope = block()
            if (!envelope.success) throw toApiError(envelope)
        } catch (throwable: HttpException) {
            throw ApiEnvelopeParser.toError(throwable, json)
        } catch (io: IOException) {
            throw AppError.Network(io)
        }
    }

    private fun toApiError(envelope: ApiEnvelope<*>): AppError = AppError.Api(
        code = envelope.error ?: "API_ERROR",
        message = envelope.message ?: "Request failed",
        requestId = envelope.requestId
    )
}
