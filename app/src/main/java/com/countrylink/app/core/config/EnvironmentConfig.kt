package com.countrylink.app.core.config

import com.countrylink.app.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnvironmentConfig @Inject constructor() {
    val baseUrl: String = BuildConfig.BASE_URL
    val socketUrl: String = BuildConfig.SOCKET_URL
}
