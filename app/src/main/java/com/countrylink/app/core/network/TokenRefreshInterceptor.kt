package com.countrylink.app.core.network

import com.countrylink.app.core.datastore.JwtTokenStore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class TokenRefreshInterceptor @Inject constructor(
    private val tokenStore: JwtTokenStore,
    private val tokenRefreshApi: TokenRefreshApi
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code != 401) return response

        response.close()
        val refreshed = runBlocking {
            val refreshToken = tokenStore.refreshToken.firstOrNull() ?: return@runBlocking null
            val envelope = tokenRefreshApi.refresh(RefreshTokenRequest(refreshToken))
            envelope.data?.also { tokenStore.saveTokens(it.accessToken, it.refreshToken) }
        } ?: return chain.proceed(chain.request())

        val retried = chain.request().newBuilder()
            .header("Authorization", "Bearer ${refreshed.accessToken}")
            .build()
        return chain.proceed(retried)
    }
}
