package com.jeiziproductions.yipyip.otaku.ui.stream

import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import java.net.URI

/**
 * Presentation-layer grouping and normalization for resolved [StreamCandidate] entries.
 * Never mutates URLs, headers, referer, or subtitle tracks.
 * Never leaks query parameters, tokens, or cookies into display labels.
 */
data class StreamOptionUi(
    val candidate: StreamCandidate,
    val serverLabel: String,
    val hostLabel: String,
    val qualityLabel: String,
    val qualityRank: Int,
    val formatLabel: String,
    val subtitleSummary: String?,
    val distinctSubtitleLanguages: List<String>
)

data class StreamServerGroup(
    val serverKey: String,
    val displayName: String,
    val hostHint: String?,
    val bestOption: StreamOptionUi,
    val options: List<StreamOptionUi>,
    val alternatives: List<StreamOptionUi>
)

data class GroupedStreamsResult(
    val recommended: StreamOptionUi?,
    val serverGroups: List<StreamServerGroup>,
    val availableFormats: List<StreamType>,
    val totalUniqueStreams: Int
)

object StreamGrouping {

    fun group(
        candidates: List<StreamCandidate>,
        preferredQuality: String = "Auto",
        preferredServerHost: String? = null
    ): GroupedStreamsResult {
        if (candidates.isEmpty()) {
            return GroupedStreamsResult(
                recommended = null,
                serverGroups = emptyList(),
                availableFormats = emptyList(),
                totalUniqueStreams = 0
            )
        }

        // Deduplicate ONLY genuinely identical URLs while keeping distinct fallback URLs.
        val uniqueCandidates = candidates.distinctBy { it.url.trim() }

        // Group by sanitized hostname (no path/query/tokens) so servers are distinguishable.
        val hostGroups = LinkedHashMap<String, MutableList<StreamCandidate>>()
        uniqueCandidates.forEach { candidate ->
            val host = extractSafeHost(candidate.url) ?: "unknown"
            hostGroups.getOrPut(host) { mutableListOf() }.add(candidate)
        }

        val serverGroups = mutableListOf<StreamServerGroup>()
        var serverIndex = 1

        hostGroups.forEach { (hostKey, groupCandidates) ->
            val serverLabel = "Server $serverIndex"
            val hostDisplay = hostKey.takeIf { it != "unknown" }
            serverIndex++

            val mapped = groupCandidates.map { candidate ->
                val qualityLabel = candidate.quality.ifBlank { "Auto" }
                val rank = parseQualityRank(qualityLabel)
                val langs = candidate.subtitles
                    .map { it.language.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                val subtitleSummary = when {
                    langs.isEmpty() -> null
                    langs.size == 1 -> "Subtitles available"
                    else -> "Subtitles • ${langs.size} languages"
                }
                StreamOptionUi(
                    candidate = candidate,
                    serverLabel = serverLabel,
                    hostLabel = hostDisplay ?: serverLabel,
                    qualityLabel = qualityLabel,
                    qualityRank = rank,
                    formatLabel = formatStreamType(candidate.streamType),
                    subtitleSummary = subtitleSummary,
                    distinctSubtitleLanguages = langs
                )
            }.sortedWith(
                compareByDescending<StreamOptionUi> { qualityPreferenceScore(it, preferredQuality) }
                    .thenByDescending { it.qualityRank }
                    .thenBy { formatPriority(it.candidate.streamType) }
            )

            // Primary distinct (quality + format) entries vs additional alternatives with same label
            val primary = mutableListOf<StreamOptionUi>()
            val alternatives = mutableListOf<StreamOptionUi>()
            val seenLabelKeys = mutableSetOf<String>()
            mapped.forEach { opt ->
                val labelKey = "${opt.qualityLabel.lowercase()}|${opt.candidate.streamType.name}"
                if (seenLabelKeys.add(labelKey)) {
                    primary += opt
                } else {
                    alternatives += opt
                }
            }

            serverGroups += StreamServerGroup(
                serverKey = hostKey,
                displayName = serverLabel,
                hostHint = hostDisplay,
                bestOption = mapped.first(),
                options = primary,
                alternatives = alternatives
            )
        }

        val allOptions = serverGroups.flatMap { it.options + it.alternatives }
        val normPrefHost = preferredServerHost?.trim()?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        val prefRank = parseQualityRank(preferredQuality)
        val recommended = allOptions.maxWithOrNull(
            compareBy<StreamOptionUi> {
                if (normPrefHost != null && it.hostLabel.equals(normPrefHost, ignoreCase = true)) 1 else 0
            }
                .thenBy { qualityPreferenceScore(it, preferredQuality) }
                // When preferred resolution is unavailable, prefer the nearest suitable lower resolution
                .thenBy {
                    if (prefRank > 0 && it.qualityRank in 1..prefRank) it.qualityRank else 0
                }
                .thenBy { it.qualityRank }
                .thenBy { -formatPriority(it.candidate.streamType) }
                .thenBy { if (it.distinctSubtitleLanguages.isNotEmpty()) 1 else 0 }
        )

        val formats = uniqueCandidates
            .map { it.streamType }
            .distinct()
            .sortedBy { formatPriority(it) }

        return GroupedStreamsResult(
            recommended = recommended,
            serverGroups = serverGroups,
            availableFormats = formats,
            totalUniqueStreams = uniqueCandidates.size
        )
    }

    fun formatStreamType(type: StreamType): String = when (type) {
        StreamType.HLS -> "HLS"
        StreamType.DASH -> "DASH"
        StreamType.PROGRESSIVE -> "Direct"
        StreamType.UNKNOWN -> "Stream"
    }

    private fun extractSafeHost(rawUrl: String): String? = runCatching {
        val host = URI(rawUrl).host?.lowercase()?.removePrefix("www.")
        host?.takeIf { it.isNotBlank() && it.length <= 64 }
    }.getOrNull()

    private fun parseQualityRank(quality: String): Int {
        val match = Regex("(\\d{3,4})").find(quality)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun formatPriority(type: StreamType): Int = when (type) {
        StreamType.HLS -> 0
        StreamType.DASH -> 1
        StreamType.PROGRESSIVE -> 2
        StreamType.UNKNOWN -> 3
    }

    private fun qualityPreferenceScore(option: StreamOptionUi, preferred: String): Int {
        if (preferred.equals("Auto", ignoreCase = true)) return 0
        val prefNum = parseQualityRank(preferred)
        return if (prefNum > 0 && option.qualityRank == prefNum) 1 else 0
    }
}
