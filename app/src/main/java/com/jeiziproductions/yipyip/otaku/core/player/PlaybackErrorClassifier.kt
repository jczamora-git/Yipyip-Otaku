package com.jeiziproductions.yipyip.otaku.core.player

import androidx.media3.common.PlaybackException

enum class PlaybackErrorCategory {
    NETWORK,
    HTTP_SERVER,
    MANIFEST_PARSING,
    STREAM_EXTRACTION,
    UNSUPPORTED_FORMAT,
    SUBTITLE,
    UNKNOWN
}

data class FriendlyPlaybackError(
    val category: PlaybackErrorCategory,
    val title: String,
    val message: String,
    val recoveryHint: String?,
    val technicalCode: String,
    val technicalDetail: String?,
    val recommendServerOrSource: Boolean
)

/**
 * Classifies Media3 [PlaybackException] instances and stream errors into concise,
 * user-friendly messages without exposing raw stream URLs, tokens, cookies, or headers.
 */
object PlaybackErrorClassifier {

    private val URL_REGEX = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    private val TOKEN_REGEX = Regex("(token|key|auth|signature|sig|cookie|bearer)=[^&\\s]+", RegexOption.IGNORE_CASE)

    fun classify(error: PlaybackException): FriendlyPlaybackError {
        val code = error.errorCode
        val codeName = error.errorCodeName
        val rawMessage = error.message.orEmpty()
        val causeMessage = error.cause?.message.orEmpty()
        val combined = "$rawMessage $causeMessage".lowercase()

        val category = when {
            combined.contains("subtitle") || combined.contains("subrip") || combined.contains("webvtt") ->
                PlaybackErrorCategory.SUBTITLE
            code == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
                code == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                PlaybackErrorCategory.MANIFEST_PARSING
            code == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                code == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                code == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                PlaybackErrorCategory.HTTP_SERVER
            code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                code == PlaybackException.ERROR_CODE_TIMEOUT ->
                PlaybackErrorCategory.NETWORK
            code == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                code == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                code == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                code == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                code == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                code == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ->
                PlaybackErrorCategory.UNSUPPORTED_FORMAT
            else -> PlaybackErrorCategory.UNKNOWN
        }

        val (title, message, hint, recommendSwitch) = when (category) {
            PlaybackErrorCategory.MANIFEST_PARSING -> Quad(
                "Stream unavailable",
                "This video stream couldn't be loaded correctly.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.HTTP_SERVER -> Quad(
                "Server unavailable",
                "The streaming server is unavailable or rejected the request.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.NETWORK -> Quad(
                "Connection issue",
                "Check your internet connection and try again.",
                null,
                false
            )
            PlaybackErrorCategory.UNSUPPORTED_FORMAT -> Quad(
                "Unsupported video format",
                "This video format may not be supported on your device.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.SUBTITLE -> Quad(
                "Subtitle error",
                "The selected subtitle track couldn't be loaded.",
                "Try turning subtitles off or choosing another server.",
                true
            )
            PlaybackErrorCategory.STREAM_EXTRACTION -> Quad(
                "Couldn't load episode",
                "The streaming source didn't return a playable stream.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.UNKNOWN -> Quad(
                "Playback error",
                "Something went wrong while playing this episode.",
                "Try retrying, changing servers, or switching sources.",
                true
            )
        }

        return FriendlyPlaybackError(
            category = category,
            title = title,
            message = message,
            recoveryHint = hint,
            technicalCode = codeName,
            technicalDetail = sanitizeTechnicalDetail(error.message ?: error.cause?.message),
            recommendServerOrSource = recommendSwitch
        )
    }

    fun classifyMessage(rawMessage: String): FriendlyPlaybackError {
        val lower = rawMessage.lowercase()
        val category = when {
            lower.contains("timeout") || lower.contains("offline") || lower.contains("network") || lower.contains("host") ->
                PlaybackErrorCategory.NETWORK
            lower.contains("http") || lower.contains("403") || lower.contains("404") || lower.contains("500") || lower.contains("503") ->
                PlaybackErrorCategory.HTTP_SERVER
            lower.contains("manifest") || lower.contains("m3u8") || lower.contains("mpd") ->
                PlaybackErrorCategory.MANIFEST_PARSING
            lower.contains("no playable") || lower.contains("no streams") || lower.contains("extract") ->
                PlaybackErrorCategory.STREAM_EXTRACTION
            else -> PlaybackErrorCategory.UNKNOWN
        }
        val (title, message, hint, recommendSwitch) = when (category) {
            PlaybackErrorCategory.NETWORK -> Quad(
                "Connection issue",
                "Check your internet connection and try again.",
                null,
                false
            )
            PlaybackErrorCategory.HTTP_SERVER -> Quad(
                "Server unavailable",
                "The streaming server is unavailable or rejected the request.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.MANIFEST_PARSING -> Quad(
                "Stream unavailable",
                "This video stream couldn't be loaded correctly.",
                "Try another server or switch streaming sources.",
                true
            )
            PlaybackErrorCategory.STREAM_EXTRACTION -> Quad(
                "Couldn't load episode",
                "No playable streams were found for this episode.",
                "Try switching streaming sources.",
                true
            )
            else -> Quad(
                "Playback error",
                "Something went wrong while playing this episode.",
                "Try retrying or switching streaming sources.",
                true
            )
        }
        return FriendlyPlaybackError(
            category = category,
            title = title,
            message = message,
            recoveryHint = hint,
            technicalCode = category.name,
            technicalDetail = sanitizeTechnicalDetail(rawMessage),
            recommendServerOrSource = recommendSwitch
        )
    }

    /** Removes URLs, query parameters, auth tokens, and cookies from technical error details. */
    internal fun sanitizeTechnicalDetail(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val stripped = raw
            .replace(URL_REGEX, "[url]")
            .replace(TOKEN_REGEX, "$1=[redacted]")
            .trim()
        return stripped.take(180).takeIf { it.isNotBlank() }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
