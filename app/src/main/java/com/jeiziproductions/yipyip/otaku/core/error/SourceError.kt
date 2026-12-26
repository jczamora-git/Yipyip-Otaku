package com.jeiziproductions.yipyip.otaku.core.error

enum class SourceErrorCategory {
    TIMEOUT,
    CANCELLED,
    NETWORK,
    HTTP,
    NOT_FOUND,
    UNSUPPORTED_OPERATION,
    INCOMPATIBLE_EXTENSION,
    RUNTIME_LINKAGE,
    PROVIDER_CRASH,
    EMPTY_RESULT,
    UNKNOWN
}

data class SourceError(
    val category: SourceErrorCategory,
    val message: String,
    val httpStatus: Int? = null,
    val causeClass: String? = null
)

sealed interface SourceResult<out T> {
    data class Success<T>(val data: T) : SourceResult<T>
    data class Failure(val error: SourceError) : SourceResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Failure -> null
    }
}
