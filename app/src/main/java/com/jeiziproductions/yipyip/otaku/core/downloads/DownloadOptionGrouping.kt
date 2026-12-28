package com.jeiziproductions.yipyip.otaku.core.downloads

import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import java.net.URI
import java.util.Locale

data class DownloadServerOption(
    val id: String,
    val label: String,
    val formatLabel: String,
    val isAdaptive: Boolean,
    val candidate: StreamCandidate
)

data class DownloadQualityGroup(
    val qualityLabel: String,
    val resolutionScore: Int,
    val servers: List<DownloadServerOption>
)

/**
 * Groups resolved [StreamCandidate] entries into:
 * 1. Deduplicated video quality chips (1080p, 720p, 480p, ... / Original)
 * 2. Distinct server mirrors under each quality (never discarding different working mirrors)
 *
 * Uses user-facing labels:
 * - "Video file - MP4" / "Video file - WebM" / "Video file - MKV"
 * - "In-app offline - HLS" / "In-app offline - DASH"
 */
object DownloadOptionGrouping {
    private val RESOLUTION_REGEX = Regex("(\\d{3,4})\\s*[pP]?")

    fun normalizeQuality(raw: String?): Pair<String, Int> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("auto", ignoreCase = true) || trimmed.equals("default", ignoreCase = true)) {
            return "Original" to 0
        }
        val lower = trimmed.lowercase(Locale.US)
        if (lower.contains("4k") || lower.contains("2160")) return "2160p" to 2160
        if (lower.contains("2k") || lower.contains("1440")) return "1440p" to 1440
        val match = RESOLUTION_REGEX.find(trimmed)
        val num = match?.groupValues?.get(1)?.toIntOrNull()
        if (num != null && num in 144..4320) {
            return "${num}p" to num
        }
        if (lower.contains("unknown")) return "Unknown" to -1
        return trimmed.take(18) to 0
    }

    fun formatTypeLabel(candidate: StreamCandidate, format: DownloadFormat): String {
        val (mime, _) = DownloadLogic.guessMimeTypeAndExt(candidate.url, format)
        return when (format) {
            DownloadFormat.ADAPTIVE_HLS -> "In-app offline - HLS"
            DownloadFormat.ADAPTIVE_DASH -> "In-app offline - DASH"
            DownloadFormat.PROGRESSIVE -> when (mime) {
                "video/mp4" -> "Video file - MP4"
                "video/webm" -> "Video file - WebM"
                "video/x-matroska" -> "Video file - MKV"
                else -> "Video file"
            }
        }
    }

    private fun extractSafeHostLabel(url: String): String? = runCatching {
        val host = URI(url).host?.lowercase(Locale.US)?.removePrefix("www.") ?: return@runCatching null
        val short = host.substringBefore('.').take(16)
        if (short.length >= 3 && short.all { it.isLetterOrDigit() || it == '-' }) {
            short.replaceFirstChar { it.uppercase() }
        } else null
    }.getOrNull()

    fun groupCandidates(candidates: List<StreamCandidate>): List<DownloadQualityGroup> {
        val supported = candidates.mapNotNull { cand ->
            val fmt = DownloadLogic.detectFormat(cand) ?: return@mapNotNull null
            Triple(cand, fmt, normalizeQuality(cand.quality))
        }
        if (supported.isEmpty()) return emptyList()

        // Deduplicate ONLY truly identical stream entries (same URL, type, and normalized quality).
        val seenExact = HashSet<String>()
        val unique = supported.filter { (cand, fmt, qual) ->
            seenExact.add("${qual.first}|${fmt.name}|${cand.url}")
        }

        val grouped = LinkedHashMap<String, MutableList<Triple<StreamCandidate, DownloadFormat, Pair<String, Int>>>>()
        unique.forEach { entry ->
            grouped.getOrPut(entry.third.first) { mutableListOf() }.add(entry)
        }

        return grouped.entries.map { (qualityLabel, list) ->
            val score = list.first().third.second
            // Prefer standard Video file downloads over adaptive In-app offline streams.
            val sorted = list.sortedBy { if (it.second.isAdaptive) 1 else 0 }

            val baseLabels = sorted.map { (cand, _, _) ->
                cand.serverName
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?.take(28)
                    ?.takeIf { it.isNotBlank() }
                    ?: extractSafeHostLabel(cand.url)
                    ?: "Server"
            }
            val labelCounts = baseLabels.groupingBy { it }.eachCount()
            val runningIndex = mutableMapOf<String, Int>()

            val servers = sorted.mapIndexed { idx, (cand, fmt, _) ->
                val base = baseLabels[idx]
                val count = labelCounts[base] ?: 1
                val displayName = if (base == "Server" || count > 1) {
                    val n = (runningIndex[base] ?: 0) + 1
                    runningIndex[base] = n
                    if (base == "Server") "Server ${idx + 1}" else "$base $n"
                } else {
                    base
                }
                DownloadServerOption(
                    id = "${qualityLabel}_${idx}_${fmt.name}",
                    label = displayName,
                    formatLabel = formatTypeLabel(cand, fmt),
                    isAdaptive = fmt.isAdaptive,
                    candidate = cand
                )
            }
            DownloadQualityGroup(
                qualityLabel = qualityLabel,
                resolutionScore = score,
                servers = servers
            )
        }.sortedWith(compareByDescending<DownloadQualityGroup> { it.resolutionScore }.thenBy { it.qualityLabel })
    }

    fun pickDefaultSelection(groups: List<DownloadQualityGroup>): Pair<String, String>? {
        val firstGroup = groups.firstOrNull() ?: return null
        val firstServer = firstGroup.servers.firstOrNull() ?: return null
        return firstGroup.qualityLabel to firstServer.id
    }

    fun formatSaveDestination(
        selectedServer: DownloadServerOption?,
        prefs: DownloadPreferences
    ): String {
        if (selectedServer == null) return prefs.storageLocation.label
        return if (selectedServer.isAdaptive) {
            "Yipyip offline storage"
        } else {
            prefs.storageLocation.label
        }
    }

    /**
     * Stable, privacy-safe compatibility key (never includes signed URLs, tokens, or cookies).
     */
    fun serverCompatKey(sourceId: String, server: DownloadServerOption): String {
        val kind = if (server.isAdaptive) "adaptive" else "progressive"
        return "$sourceId|${server.label.lowercase(Locale.US)}|$kind"
    }

    /**
     * Ranks same-quality candidates for automatic download selection:
     * 1. Verified-compatible candidates (higher recent success count, not recently failed).
     * 2. Unverified candidates (preserving deterministic existing order — does NOT assume MP4 always beats HLS).
     * 3. Recently failed candidates last (still available for manual troubleshooting).
     */
    fun rankCandidatesForAutoSelection(
        sourceId: String,
        servers: List<DownloadServerOption>,
        successCounts: Map<String, Int> = emptyMap(),
        failedUrls: Set<String> = emptySet()
    ): List<DownloadServerOption> {
        if (servers.size <= 1) return servers
        return servers
            .withIndex()
            .sortedWith(
                compareBy<IndexedValue<DownloadServerOption>> { (_, srv) ->
                    if (srv.candidate.url in failedUrls) 1 else 0
                }.thenByDescending { (_, srv) ->
                    successCounts[serverCompatKey(sourceId, srv)] ?: 0
                }.thenBy { (index, _) ->
                    index
                }
            )
            .map { it.value }
    }
}
