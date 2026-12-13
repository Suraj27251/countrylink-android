package com.countrylink.app.data.repository

import com.countrylink.app.BuildConfig
import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.datastore.JwtTokenStore
import com.countrylink.app.core.network.CountryLinkApi
import com.countrylink.app.core.network.DeviceRegisterRequest
import com.countrylink.app.core.network.LoginRequest
import com.countrylink.app.core.network.LogoutRequest
import com.countrylink.app.core.network.UserDto
import com.countrylink.app.core.realtime.RealtimeClient
import com.countrylink.app.core.repository.BaseRepository
import com.countrylink.app.data.mapper.toDomain
import com.countrylink.app.data.model.User
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: CountryLinkApi,
    private val tokenStore: JwtTokenStore,
    private val realtime: RealtimeClient,
    json: Json
) : BaseRepository(json) {

    suspend fun login(identifier: String, password: String, remember: Boolean): ApiResult<User> {
        val deviceId = tokenStore.deviceId()
        val result = apiCall {
            api.login(LoginRequest(username = identifier.trim(), password = password, deviceId = deviceId, remember = remember))
        }
        return when (result) {
            is ApiResult.Success -> {
                val payload = result.data
                tokenStore.saveTokens(payload.accessToken, payload.refreshToken)
                tokenStore.setRememberDevice(remember)
                tokenStore.saveUserJson(json.encodeToString(UserDto.serializer(), payload.user))
                realtime.connect(payload.accessToken)
                registerPushTokenIfAvailable()
                ApiResult.Success(payload.user.toDomain())
            }
            is ApiResult.Error -> result
        }
    }

    /** Validates the stored session; falls back to the cached user when offline. */
    suspend fun restoreSession(): User? {
        if (!tokenStore.hasSession.first()) return null
        val cached = cachedUser()
        return when (val result = apiCall { api.me() }) {
            is ApiResult.Success -> {
                tokenStore.saveUserJson(json.encodeToString(UserDto.serializer(), result.data))
                tokenStore.currentAccessToken()?.let { realtime.connect(it) }
                result.data.toDomain()
            }
            is ApiResult.Error -> {
                if (result.throwable is AppError.Unauthorized) {
                    tokenStore.clear()
                    null
                } else {
                    cached
                }
            }
        }
    }

    suspend fun logout() {
        val refresh = tokenStore.currentRefreshToken()
        runCatching { api.logout(LogoutRequest(refresh)) }
        tokenStore.clear()
        realtime.disconnect()
    }

    suspend fun cachedUser(): User? = runCatching {
        tokenStore.cachedUserJson.first()?.let { raw ->
            json.decodeFromString(UserDto.serializer(), raw).toDomain()
        }
    }.getOrNull()

    /** FCM is optional: only registers when a push token was actually obtained. */
    suspend fun registerPushTokenIfAvailable() {
        val pushToken = tokenStore.pushToken.first() ?: return
        runCatching {
            api.registerDevice(
                DeviceRegisterRequest(
                    deviceId = tokenStore.deviceId(),
                    pushToken = pushToken,
                    appVersion = BuildConfig.VERSION_NAME,
                    deviceModel = android.os.Build.MODEL,
                    osVersion = android.os.Build.VERSION.RELEASE,
                    rememberDevice = tokenStore.rememberDevice.first()
                )
            )
        }
    }
}
