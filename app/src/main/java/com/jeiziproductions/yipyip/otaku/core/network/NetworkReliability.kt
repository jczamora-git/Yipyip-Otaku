package com.jeiziproductions.yipyip.otaku.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import org.json.JSONException
import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ThreadLocalRandom
import kotlin.math.min
import kotlin.math.pow

enum class NetworkErrorKind {
    OFFLINE,
    SLOW_CONNECTION,
    CONNECTION_TIMEOUT,
    CONNECTION_LOST,
    SERVER_UNAVAILABLE,
    RATE_LIMITED,
    SOURCE_UNAVAILABLE,
    CONTENT_UNAVAILABLE,
    AUTH_OR_ACCESS_ERROR,
    INVALID_RESPONSE,
    PLAYBACK_ERROR,
    UNKNOWN
}

data class ClassifiedNetworkError(
    val kind: NetworkErrorKind,
    val title: String,
    val message: String,
    val httpStatus: Int? = null,
    val isRetryable: Boolean = false,
    val retryAfterMs: Long? = null
)

/**
 * Shared, pure-Kotlin network error classifier producing safe user-facing messages
 * without exposing raw stack traces, package names, cookies, or signed URLs.
 */
object NetworkErrorClassifier {

    fun parseRetryAfterMs(header: String?): Long? {
        val seconds = header?.trim()?.toLongOrNull() ?: return null
        if (seconds <= 0L) return null
        return seconds.coerceIn(1L, 90L) * 1000L
    }

    fun classifyHttpStatus(
        statusCode: Int,
        retryAfterHeader: String? = null
    ): ClassifiedNetworkError = when (statusCode) {
        401, 403 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.AUTH_OR_ACCESS_ERROR,
            title = "Access denied",
            message = "This service declined the request. Try again or switch sources.",
            httpStatus = statusCode,
            isRetryable = false
        )
        404, 410 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.CONTENT_UNAVAILABLE,
            title = "Unavailable",
            message = "This content isn't available right now.",
            httpStatus = statusCode,
            isRetryable = false
        )
        429 -> {
            val retryMs = parseRetryAfterMs(retryAfterHeader) ?: 10_000L
            ClassifiedNetworkError(
                kind = NetworkErrorKind.RATE_LIMITED,
                title = "Too many requests",
                message = "Please try again shortly.",
                httpStatus = 429,
                isRetryable = true,
                retryAfterMs = retryMs
            )
        }
        408 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.CONNECTION_TIMEOUT,
            title = "Request timed out",
            message = "Check your connection and try again.",
            httpStatus = 408,
            isRetryable = true
        )
        502, 503, 504 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.SERVER_UNAVAILABLE,
            title = "This server isn't responding",
            message = "Try again shortly or choose another server.",
            httpStatus = statusCode,
            isRetryable = true
        )
        500 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.SERVER_UNAVAILABLE,
            title = "Server error",
            message = "Couldn't load right now. Please try again.",
            httpStatus = 500,
            isRetryable = true
        )
        in 400..499 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.UNKNOWN,
            title = "Couldn't load right now",
            message = "Please try again.",
            httpStatus = statusCode,
            isRetryable = false
        )
        in 500..599 -> ClassifiedNetworkError(
            kind = NetworkErrorKind.SERVER_UNAVAILABLE,
            title = "This server isn't responding",
            message = "Try again shortly.",
            httpStatus = statusCode,
            isRetryable = true
        )
        else -> ClassifiedNetworkError(
            kind = NetworkErrorKind.UNKNOWN,
            title = "Couldn't load right now",
            message = "Please try again.",
            httpStatus = statusCode,
            isRetryable = false
        )
    }

    fun classifyThrowable(
        throwable: Throwable,
        isOnline: Boolean? = null
    ): ClassifiedNetworkError = when (throwable) {
        is TimeoutCancellationException, is SocketTimeoutException -> ClassifiedNetworkError(
            kind = NetworkErrorKind.CONNECTION_TIMEOUT,
            title = "Couldn't load right now",
            message = "Check your connection and try again.",
            isRetryable = true
        )
        is UnknownHostException, is ConnectException -> {
            if (isOnline == false) {
                ClassifiedNetworkError(
                    kind = NetworkErrorKind.OFFLINE,
                    title = "You're offline",
                    message = "Connect to the internet and try again.",
                    isRetryable = false
                )
            } else {
                ClassifiedNetworkError(
                    kind = NetworkErrorKind.CONNECTION_LOST,
                    title = "Couldn't load right now",
                    message = "Check your connection and try again.",
                    isRetryable = true
                )
            }
        }
        is SocketException, is EOFException -> ClassifiedNetworkError(
            kind = NetworkErrorKind.CONNECTION_LOST,
            title = "Connection interrupted",
            message = "Check your connection and try again.",
            isRetryable = true
        )
        is JSONException -> ClassifiedNetworkError(
            kind = NetworkErrorKind.INVALID_RESPONSE,
            title = "Couldn't load right now",
            message = "Received an unexpected response. Please try again.",
            isRetryable = false
        )
        is IOException -> {
            if (isOnline == false) {
                ClassifiedNetworkError(
                    kind = NetworkErrorKind.OFFLINE,
                    title = "You're offline",
                    message = "Connect to the internet and try again.",
                    isRetryable = false
                )
            } else {
                ClassifiedNetworkError(
                    kind = NetworkErrorKind.CONNECTION_LOST,
                    title = "Couldn't load right now",
                    message = "Check your connection and try again.",
                    isRetryable = true
                )
            }
        }
        else -> ClassifiedNetworkError(
            kind = NetworkErrorKind.UNKNOWN,
            title = "Couldn't load right now",
            message = "Please try again.",
            isRetryable = false
        )
    }
}

/**
 * Bounded exponential-backoff retry policy for safe, idempotent read operations.
 */
object NetworkRetryPolicy {
    const val DEFAULT_MAX_RETRIES = 2
    const val BASE_BACKOFF_MS = 600L
    const val MAX_BACKOFF_MS = 8_000L

    fun shouldRetry(
        error: ClassifiedNetworkError,
        attempt: Int,
        maxRetries: Int = DEFAULT_MAX_RETRIES
    ): Boolean {
        if (attempt >= maxRetries) return false
        return error.isRetryable && error.kind != NetworkErrorKind.OFFLINE
    }

    fun computeBackoffMs(
        attempt: Int,
        retryAfterMs: Long? = null,
        baseBackoffMs: Long = BASE_BACKOFF_MS,
        maxBackoffMs: Long = MAX_BACKOFF_MS,
        jitterFraction: Double = 0.2
    ): Long {
        if (retryAfterMs != null && retryAfterMs > 0L) {
            return retryAfterMs.coerceAtMost(90_000L)
        }
        val exp = baseBackoffMs.toDouble() * 2.0.pow(attempt.coerceAtLeast(0).toDouble())
        val capped = min(exp, maxBackoffMs.toDouble())
        val jitter = if (jitterFraction > 0.0) {
            capped * jitterFraction * ThreadLocalRandom.current().nextDouble()
        } else {
            0.0
        }
        return (capped + jitter).toLong().coerceAtLeast(0L)
    }

    suspend fun <T> executeWithRetry(
        maxRetries: Int = DEFAULT_MAX_RETRIES,
        classify: (Throwable) -> ClassifiedNetworkError = { NetworkErrorClassifier.classifyThrowable(it) },
        delayFn: suspend (Long) -> Unit = { delay(it) },
        block: suspend (attempt: Int) -> T
    ): T {
        var attempt = 0
        while (true) {
            try {
                return block(attempt)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                val classified = classify(t)
                if (!shouldRetry(classified, attempt, maxRetries)) {
                    throw t
                }
                val waitMs = computeBackoffMs(attempt, classified.retryAfterMs)
                delayFn(waitMs)
                attempt++
            }
        }
    }
}
