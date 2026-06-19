package com.countrylink.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiError? = null,
    @SerialName("request_id") val requestId: String? = null
)

@Serializable
data class ApiError(val code: String, val message: String)
