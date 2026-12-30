package com.jeiziproductions.yipyip.otaku.core.player

import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import java.net.URI

/**
 * Safe, URL-free record of the last playback server that actually reached STATE_READY
 * for a given `(canonicalAnimeKey, sourceId, dubVariant)` tuple.
 *
 * Never stores temporary HLS/DASH URLs, signed links, query tokens, headers, or credentials.
 */
data class LastWorkingServerRecord(
    val canonicalAnimeKey: String,
    val sourceId: String,
    val dubVariant: String,
    val serverName: String? = null,
    val serverHost: String? = null,
    val preferredQuality: String? = null,
    val preferredFormat: String? = null,
    val updatedAtMs: Long = 0L
)

object LastWorkingServerLogic {
    const val MAX_AUTO_FALLBACK_ATTEMPTS = 3

    private val GENERIC_SERVER_PATTERN = Regex("^server\\s*\\d+$", RegexOption.IGNORE_CASE)

    fun normalizeDubVariant(dubStatus: String?): String {
        val raw = dubStatus?.trim()?.lowercase().orEmpty()
        return when {
            raw.contains("dub") -> "dub"
            raw.contains("sub") -> "sub"
            else -> ""
        }
    }

    fun buildKey(canonicalAnimeKey: String, sourceId: String, dubStatus: String?): String {
        val anime = canonicalAnimeKey.trim().lowercase()
        val source = sourceId.trim().lowercase()
        val dub = normalizeDubVariant(dubStatus)
        return "$anime|$source|$dub"
    }

    fun extractSafeHost(rawUrl: String): String? = runCatching {
        val host = URI(rawUrl.trim()).host?.lowercase()?.removePrefix("www.")
        host?.takeIf { it.isNotBlank() && it.length <= 64 }
    }.getOrNull()

    fun isGenericServerName(name: String?): Boolean {
        val trimmed = name?.trim().orEmpty()
        return trimmed.isEmpty() || GENERIC_SERVER_PATTERN.matches(trimmed)
    }

    fun sanitizeServerName(name: String?): String? {
        val trimmed = name?.trim()?.take(64).orEmpty()
        return if (trimmed.isEmpty() || isGenericServerName(trimmed)) null else trimmed
    }

    fun createRecord(
        canonicalAnimeKey: String,
        sourceId: String,
        dubStatus: String?,
        stream: StreamCandidate,
        nowMs: Long
    ): LastWorkingServerRecord {
        return LastWorkingServerRecord(
            canonicalAnimeKey = canonicalAnimeKey.trim(),
            sourceId = sourceId.trim(),
            dubVariant = normalizeDubVariant(dubStatus),
            serverName = sanitizeServerName(stream.serverName),
            serverHost = extractSafeHost(stream.url),
            preferredQuality = stream.quality.trim().takeIf { it.isNotBlank() },
            preferredFormat = stream.streamType.name,
            updatedAtMs = nowMs
        )
    }

    /**
     * Selects the best compatible [StreamCandidate], prioritizing the saved last working server
     * (by non-generic serverName first, then sanitized host) while respecting excluded failed URLs,
     * preferred quality (as a soft preference, never a hard block), and stream format.
     */
    fun selectBestCandidate(
        candidates: List<StreamCandidate>,
        savedServer: LastWorkingServerRecord? = null,
        preferredQuality: String? = null,
        globalPreferredHost: String? = null,
        excludedUrls: Set<String> = emptySet()
    ): StreamCandidate? {
        val eligible = candidates
            .distinctBy { it.url.trim() }
            .filter { it.url.isNotBlank() && it.url.trim() !in excludedUrls }
        if (eligible.isEmpty()) return null

        val targetQuality = preferredQuality
            ?.takeIf { it.isNotBlank() && !it.equals("Auto", ignoreCase = true) }
            ?: savedServer?.preferredQuality?.takeIf { it.isNotBlank() && !it.equals("Auto", ignoreCase = true) }
        val targetRank = parseQualityRank(targetQuality)
        val normSavedName = sanitizeServerName(savedServer?.serverName)?.lowercase()
        val normSavedHost = savedServer?.serverHost?.trim()?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        val normGlobalHost = globalPreferredHost?.trim()?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        val prefFormat = savedServer?.preferredFormat?.trim()?.uppercase()

        return eligible.maxWithOrNull(
            compareBy<StreamCandidate> { candidate ->
                val cName = sanitizeServerName(candidate.serverName)?.lowercase()
                val cHost = extractSafeHost(candidate.url)
                when {
                    normSavedName != null && cName == normSavedName -> 3
                    normSavedHost != null && cHost == normSavedHost -> 2
                    normGlobalHost != null && cHost == normGlobalHost -> 1
                    else -> 0
                }
            }
                .thenBy { candidate ->
                    val rank = parseQualityRank(candidate.quality)
                    if (targetRank > 0 && rank == targetRank) 1 else 0
                }
                .thenBy { candidate ->
                    val rank = parseQualityRank(candidate.quality)
                    if (targetRank > 0 && rank in 1..targetRank) rank else 0
                }
                .thenBy { candidate ->
                    if (prefFormat != null && candidate.streamType.name == prefFormat) 1 else 0
                }
                .thenBy { parseQualityRank(it.quality) }
                .thenBy { -formatPriority(it.streamType) }
                .thenBy { if (it.subtitles.isNotEmpty()) 1 else 0 }
        )
    }

    private fun parseQualityRank(quality: String?): Int {
        if (quality.isNullOrBlank()) return 0
        val match = Regex("(\\d{3,4})").find(quality)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun formatPriority(type: StreamType): Int = when (type) {
        StreamType.HLS -> 0
        StreamType.DASH -> 1
        StreamType.PROGRESSIVE -> 2
        StreamType.UNKNOWN -> 3
    }
}
