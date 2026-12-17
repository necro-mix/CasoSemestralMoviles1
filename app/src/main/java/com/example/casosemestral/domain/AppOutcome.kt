package com.example.casosemestral.domain

sealed interface AppOutcome<out T> {
    data class Success<T>(val data: T) : AppOutcome<T>
    data object Empty : AppOutcome<Nothing>
    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : AppOutcome<Nothing>
}

inline fun <T, R> AppOutcome<T>.fold(
    onSuccess: (T) -> R,
    onEmpty: () -> R,
    onError: (String, Throwable?) -> R
): R {
    return when (this) {
        is AppOutcome.Success -> onSuccess(data)
        AppOutcome.Empty -> onEmpty()
        is AppOutcome.Error -> onError(message, cause)
    }
}
