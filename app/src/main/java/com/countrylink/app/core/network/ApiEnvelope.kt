package com.countrylink.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ApiEnvelope<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null,
    val meta: JsonObject? = null,
    val error: String? = null,
    val timestamp: String? = null,
    @SerialName("request_id") val requestId: String? = null
)
