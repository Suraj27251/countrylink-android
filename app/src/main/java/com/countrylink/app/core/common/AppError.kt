package com.countrylink.app.core.common

sealed class AppError(message: String, cause: Throwable? = null) : Throwable(message, cause) {
    class Network(cause: Throwable) : AppError("Network request failed", cause)
    class Unauthorized : AppError("Authentication is required")
    class Unknown(cause: Throwable) : AppError("Unexpected error", cause)
}
