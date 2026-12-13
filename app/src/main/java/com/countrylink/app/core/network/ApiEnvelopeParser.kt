package com.countrylink.app.core.network

import com.countrylink.app.core.common.AppError
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

object ApiEnvelopeParser {
    fun toError(exception: HttpException, json: Json): AppError {
        val raw = runCatching { exception.response()?.errorBody()?.string() }.getOrNull()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val envelope = json.decodeFromString<ApiEnvelope<JsonObject>>(raw)
                return AppError.Api(
                    code = envelope.error ?: "HTTP_${exception.code()}",
                    message = envelope.message ?: "Request failed (${exception.code()})",
                    requestId = envelope.requestId
                )
            }
        }
        return when (exception.code()) {
            401 -> AppError.Unauthorized()
            403 -> AppError.Api("FORBIDDEN", "You are not allowed to perform this action.")
            404 -> AppError.Api("NOT_FOUND", "The requested resource was not found.")
            422 -> AppError.Api("VALIDATION_ERROR", "Some fields are invalid.")
            else -> AppError.Api("HTTP_${exception.code()}", "Request failed (${exception.code()}).")
        }
    }

    /** Parse a JSON error body into an [AppError.Api] without throwing. */
    fun parseErrorBody(raw: String?, fallbackCode: String, json: Json): AppError {
        if (!raw.isNullOrBlank()) {
            runCatching {
                val envelope = json.decodeFromString<ApiEnvelope<JsonObject>>(raw)
                return AppError.Api(
                    code = envelope.error ?: fallbackCode,
                    message = envelope.message ?: "Request failed",
                    requestId = envelope.requestId
                )
            }
        }
        return AppError.Api(fallbackCode, "Request failed")
    }
}

/** MySQL TINYINT flags arrive as 0/1, other deployments may send true/false. */
fun kotlinx.serialization.json.JsonElement?.asBooleanLenient(): Boolean? {
    if (this == null) return null
    return runCatching {
        val primitive = jsonPrimitive
        when {
            primitive.isString -> when (primitive.content.lowercase()) {
                "1", "true", "yes", "on" -> true
                "0", "false", "no", "off" -> false
                else -> null
            }
            else -> primitive.content != "0"
        }
    }.getOrNull()
}
