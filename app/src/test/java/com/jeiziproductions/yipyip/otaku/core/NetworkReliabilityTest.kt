package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.network.NetworkErrorClassifier
import com.jeiziproductions.yipyip.otaku.core.network.NetworkErrorKind
import com.jeiziproductions.yipyip.otaku.core.network.NetworkRetryPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkReliabilityTest {

    @Test
    fun `classifyHttpStatus distinguishes permanent 4xx from transient 5xx and 429`() {
        val forbidden = NetworkErrorClassifier.classifyHttpStatus(403)
        assertEquals(NetworkErrorKind.AUTH_OR_ACCESS_ERROR, forbidden.kind)
        assertFalse(forbidden.isRetryable)

        val notFound = NetworkErrorClassifier.classifyHttpStatus(404)
        assertEquals(NetworkErrorKind.CONTENT_UNAVAILABLE, notFound.kind)
        assertFalse(notFound.isRetryable)

        val rateLimited = NetworkErrorClassifier.classifyHttpStatus(429, retryAfterHeader = "12")
        assertEquals(NetworkErrorKind.RATE_LIMITED, rateLimited.kind)
        assertTrue(rateLimited.isRetryable)
        assertEquals(12_000L, rateLimited.retryAfterMs)

        val unavailable = NetworkErrorClassifier.classifyHttpStatus(503)
        assertEquals(NetworkErrorKind.SERVER_UNAVAILABLE, unavailable.kind)
        assertTrue(unavailable.isRetryable)
    }

    @Test
    fun `classifyThrowable distinguishes offline, timeout, connection lost, invalid json, and unknown`() {
        assertEquals(
            NetworkErrorKind.OFFLINE,
            NetworkErrorClassifier.classifyThrowable(UnknownHostException("host"), isOnline = false).kind
        )
        assertEquals(
            NetworkErrorKind.CONNECTION_LOST,
            NetworkErrorClassifier.classifyThrowable(UnknownHostException("host"), isOnline = true).kind
        )
        assertEquals(
            NetworkErrorKind.CONNECTION_TIMEOUT,
            NetworkErrorClassifier.classifyThrowable(SocketTimeoutException("timeout")).kind
        )
        assertEquals(
            NetworkErrorKind.CONNECTION_LOST,
            NetworkErrorClassifier.classifyThrowable(SocketException("reset")).kind
        )
        val jsonErr = NetworkErrorClassifier.classifyThrowable(JSONException("bad"))
        assertEquals(NetworkErrorKind.INVALID_RESPONSE, jsonErr.kind)
        assertFalse(jsonErr.isRetryable)

        val unknown = NetworkErrorClassifier.classifyThrowable(IllegalStateException("boom"))
        assertEquals(NetworkErrorKind.UNKNOWN, unknown.kind)
        assertFalse(unknown.isRetryable)
    }

    @Test
    fun `retry policy bounds attempts, respects Retry-After, and skips non-retryable errors`() {
        val timeout = NetworkErrorClassifier.classifyThrowable(SocketTimeoutException())
        assertTrue(NetworkRetryPolicy.shouldRetry(timeout, attempt = 0, maxRetries = 2))
        assertTrue(NetworkRetryPolicy.shouldRetry(timeout, attempt = 1, maxRetries = 2))
        assertFalse(NetworkRetryPolicy.shouldRetry(timeout, attempt = 2, maxRetries = 2))

        val offline = NetworkErrorClassifier.classifyThrowable(IOException("down"), isOnline = false)
        assertFalse(NetworkRetryPolicy.shouldRetry(offline, attempt = 0, maxRetries = 2))

        assertEquals(600L, NetworkRetryPolicy.computeBackoffMs(attempt = 0, jitterFraction = 0.0))
        assertEquals(1_200L, NetworkRetryPolicy.computeBackoffMs(attempt = 1, jitterFraction = 0.0))
        assertEquals(15_000L, NetworkRetryPolicy.computeBackoffMs(attempt = 0, retryAfterMs = 15_000L, jitterFraction = 0.0))
    }

    @Test
    fun `executeWithRetry recovers from transient failure and does not retry permanent error`() = runBlocking {
        var attempts = 0
        val delays = mutableListOf<Long>()
        val result = NetworkRetryPolicy.executeWithRetry(
            maxRetries = 2,
            delayFn = { delays += it }
        ) {
            attempts++
            if (attempts == 1) throw SocketTimeoutException("slow")
            "ok"
        }
        assertEquals("ok", result)
        assertEquals(2, attempts)
        assertEquals(1, delays.size)

        var permAttempts = 0
        try {
            NetworkRetryPolicy.executeWithRetry(maxRetries = 2, delayFn = {}) {
                permAttempts++
                throw JSONException("malformed")
            }
        } catch (_: JSONException) {
            // expected
        }
        assertEquals(1, permAttempts)
    }

    @Test
    fun `executeWithRetry propagates CancellationException without retrying`() = runBlocking {
        var attempts = 0
        var cancelled = false
        try {
            NetworkRetryPolicy.executeWithRetry(maxRetries = 2, delayFn = {}) {
                attempts++
                throw CancellationException("stopped")
            }
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(1, attempts)
    }
}
