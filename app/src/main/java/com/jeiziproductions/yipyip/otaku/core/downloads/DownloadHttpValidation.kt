package com.jeiziproductions.yipyip.otaku.core.downloads

import java.util.Locale

sealed interface MediaResponseValidation {
    data object Valid : MediaResponseValidation
    data class Invalid(val userMessage: String, val category: String) : MediaResponseValidation
}

/**
 * Pure, testable HTTP response validation helpers for progressive video downloads:
 * - Rejects HTML error pages, JSON payloads, text responses, and images.
 * - Detects HLS/DASH playlists disguised behind progressive `.mp4` extractor labels.
 * - Validates HTTP `206` + `Content-Range` start byte to prevent corrupted resume appends.
 */
object DownloadHttpValidation {

    private val CONTENT_RANGE_REGEX = Regex("bytes\\s+(\\d+)-(\\d+)?/(\\d+|\\*)", RegexOption.IGNORE_CASE)

    fun validateContentType(rawContentType: String?): MediaResponseValidation {
        if (rawContentType.isNullOrBlank()) return MediaResponseValidation.Valid
        val mime = rawContentType.substringBefore(';').trim().lowercase(Locale.US)
        if (mime.isEmpty()) return MediaResponseValidation.Valid

        return when {
            mime.startsWith("video/") ||
                mime == "application/octet-stream" ||
                mime == "binary/octet-stream" -> MediaResponseValidation.Valid

            mime == "application/vnd.apple.mpegurl" ||
                mime == "application/x-mpegurl" ||
                mime == "audio/mpegurl" ||
                mime == "audio/x-mpegurl" ||
                mime == "application/dash+xml" -> MediaResponseValidation.Invalid(
                userMessage = "This server returned a streaming playlist instead of a video file. Try another server or source.",
                category = "playlist_mismatch"
            )

            mime == "text/html" ||
                mime == "application/xhtml+xml" ||
                mime == "application/json" ||
                mime == "application/xml" ||
                mime == "text/xml" ||
                mime.startsWith("text/") ||
                mime.startsWith("image/") -> MediaResponseValidation.Invalid(
                userMessage = "This server returned an invalid video response. Try another server or source.",
                category = "invalid_content_type:$mime"
            )

            else -> MediaResponseValidation.Valid
        }
    }

    /**
     * Parses the start byte from an HTTP `Content-Range` header (e.g. `bytes 1024-2047/4096`).
     * Returns `null` if the header is missing or malformed.
     */
    fun parseContentRangeStart(rawHeader: String?): Long? {
        if (rawHeader.isNullOrBlank()) return null
        val match = CONTENT_RANGE_REGEX.find(rawHeader.trim()) ?: return null
        return match.groupValues[1].toLongOrNull()
    }

    /**
     * Parses the total resource length from an HTTP `Content-Range` header when known.
     * Returns `-1L` when unknown (`*`), missing, or malformed.
     */
    fun parseContentRangeTotal(rawHeader: String?): Long {
        if (rawHeader.isNullOrBlank()) return -1L
        val match = CONTENT_RANGE_REGEX.find(rawHeader.trim()) ?: return -1L
        val total = match.groupValues[3]
        return if (total == "*") -1L else (total.toLongOrNull() ?: -1L)
    }

    /**
     * Determines whether a resume response can be safely appended at [resumeOffset].
     * Returns `true` ONLY when HTTP status is `206` and `Content-Range` starts exactly at [resumeOffset].
     */
    fun canSafelyAppendResume(
        httpCode: Int,
        contentRangeHeader: String?,
        resumeOffset: Long
    ): Boolean {
        if (resumeOffset <= 0L) return false
        if (httpCode != 206) return false
        val rangeStart = parseContentRangeStart(contentRangeHeader) ?: return false
        return rangeStart == resumeOffset
    }

    fun classifyHttpStatusError(httpCode: Int): Pair<String, String> = when (httpCode) {
        401, 403 -> "This server doesn't allow downloading this stream. Try another available server or source." to "server_rejected_$httpCode"
        404, 410 -> "This download link has expired or is no longer available. Try another server or source." to "link_expired_$httpCode"
        416 -> "Resume range was rejected by the server. Try restarting the download." to "range_not_satisfiable"
        429 -> "The server is rate-limiting requests. Try again shortly." to "rate_limited"
        in 500..599 -> "The streaming server is temporarily unavailable (HTTP $httpCode). Try another server or source." to "server_error_$httpCode"
        else -> "Server rejected download (HTTP $httpCode)." to "http_$httpCode"
    }
}
