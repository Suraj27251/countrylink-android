package com.countrylink.app.core.network

import com.countrylink.app.core.datastore.JwtTokenStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On a 401 it rotates the access token exactly once (single-flight via [Mutex]) and
 * replays the original request. If refresh fails, local credentials are cleared so the
 * UI can return to the login screen instead of looping on 401s.
 */
@Singleton
class TokenRefreshInterceptor @Inject constructor(
    private val tokenStore: JwtTokenStore,
    private val refreshApi: dagger.Lazy<TokenRefreshApi>
) : Interceptor {

    private val refreshMutex = Mutex()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")) {
            return chain.proceed(request)
        }

        val response = chain.proceed(request)
        if (response.code != 401) return response

        val sentToken = request.header("Authorization")?.removePrefix("Bearer ")?.trim()
        val freshToken = runBlocking {
            refreshMutex.withLock {
                val current = tokenStore.currentAccessToken()
                // Another request already refreshed while this one was in flight.
                if (current != null && sentToken != null && current != sentToken) {
                    return@withLock current
                }
                refreshTokens()
            }
        }

        if (freshToken == null) return response

        response.close()
        val retried = request.newBuilder()
            .header("Authorization", "Bearer $freshToken")
            .build()
        return chain.proceed(retried)
    }

    private suspend fun refreshTokens(): String? {
        val refreshToken = tokenStore.currentRefreshToken()
        if (refreshToken.isNullOrBlank()) {
            tokenStore.clear()
            return null
        }
        return runCatching {
            val envelope = refreshApi.get().refresh(RefreshTokenRequest(refreshToken))
            val data = envelope.data
            if (envelope.success && data != null) {
                tokenStore.saveTokens(data.accessToken, data.refreshToken)
                data.accessToken
            } else {
                tokenStore.clear()
                null
            }
        }.getOrElse {
            tokenStore.clear()
            null
        }
    }
}
