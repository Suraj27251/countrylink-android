package com.countrylink.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

interface TokenRefreshApi {
    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): ApiEnvelope<TokenPair>
}

@Serializable
data class RefreshTokenRequest(@SerialName("refresh_token") val refreshToken: String)
