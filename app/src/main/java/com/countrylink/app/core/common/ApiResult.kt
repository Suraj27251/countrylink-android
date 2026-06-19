package com.countrylink.app.core.common

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val throwable: Throwable, val requestId: String? = null) : ApiResult<Nothing>
}
