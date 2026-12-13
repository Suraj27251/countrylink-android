package com.countrylink.app.core.network

import com.countrylink.app.core.datastore.JwtTokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Adds the bearer token to authenticated requests. Auth endpoints are left alone. */
@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStore: JwtTokenStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (isAuthEndpoint(request.url.encodedPath) || request.header("Authorization") != null) {
            return chain.proceed(request)
        }
        val token = runBlocking { tokenStore.currentAccessToken() }
        val authorized = if (token.isNullOrBlank()) {
            request
        } else {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(authorized)
    }

    private fun isAuthEndpoint(path: String): Boolean =
        path.endsWith("/auth/login") || path.endsWith("/auth/refresh")
}
