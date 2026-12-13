package com.countrylink.app.core.common

sealed class AppError(message: String, cause: Throwable? = null) : Throwable(message, cause) {
    class Network(cause: Throwable) : AppError("Network request failed", cause)
    class Unauthorized : AppError("Authentication is required")
    class Api(
        val code: String,
        override val message: String,
        val requestId: String? = null
    ) : AppError(message)
    class Unknown(cause: Throwable) : AppError("Unexpected error", cause)
}

fun Throwable.userMessage(): String = when (this) {
    is AppError.Api -> message
    is AppError.Network -> "Unable to reach CountryLink. Check your connection."
    is AppError.Unauthorized -> "Your session has expired. Please sign in again."
    else -> message ?: "Something went wrong."
}
