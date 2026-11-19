package com.beckarby.daio.core.common

/**
 * Typed domain and infrastructure errors shared across features.
 */
sealed interface AppError {
    data object Unauthorized : AppError
    data class Network(val message: String? = null) : AppError
    data class Validation(
        val fieldErrors: Map<String, String> = emptyMap(),
        val message: String? = null,
    ) : AppError
    data class Unknown(val message: String? = null) : AppError
}

/**
 * Lightweight outcome wrapper for use cases and repositories.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}
