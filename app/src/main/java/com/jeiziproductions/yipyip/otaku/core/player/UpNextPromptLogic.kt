package com.jeiziproductions.yipyip.otaku.core.player

import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

enum class PlayerOverlayCorner(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_LEFT("Bottom Left"),
    TOP_RIGHT("Top Right"),
    TOP_LEFT("Top Left");

    companion object {
        fun fromNameOrDefault(raw: String?): PlayerOverlayCorner =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BOTTOM_RIGHT
    }
}

enum class AniSkipStatus(val label: String) {
    DISABLED("Disabled"),
    WAITING_METADATA("Waiting for episode metadata"),
    MISSING_MAL_ID("Missing MAL ID"),
    EPISODE_MAPPING_UNAVAILABLE("Episode mapping unavailable"),
    WAITING_DURATION("Waiting for video duration"),
    FETCHING("Fetching timestamps"),
    MATCHED("Matched"),
    NO_TIMESTAMPS("No timestamps available"),
    TIMESTAMP_MISMATCH("Timestamp mismatch"),
    REQUEST_FAILED("Request failed"),
    RATE_LIMITED("Rate limited")
}

enum class UpNextTriggerSource {
    ANISKIP_ED,
    DURATION_FALLBACK
}

data class AniSkipInterval(
    val skipType: String,
    val startTimeSec: Double,
    val endTimeSec: Double,
    val episodeLengthSec: Double
) {
    val isOpening: Boolean get() = skipType == "op" || skipType == "mixed-op"
    val isEnding: Boolean get() = skipType == "ed" || skipType == "mixed-ed"
}

data class AniSkipCandidateDiagnostic(
    val skipType: String,
    val startTimeSec: Double,
    val endTimeSec: Double,
    val recordedLengthSec: Double,
    val actualDurationSec: Double,
    val diffSec: Double,
    val diffPercent: Double,
    val accepted: Boolean,
    val reason: String? = null,
    val fromUnfilteredProbe: Boolean = false
)

data class AniSkipResult(
    val status: AniSkipStatus,
    val opening: AniSkipInterval? = null,
    val ending: AniSkipInterval? = null,
    val malId: Int? = null,
    val episodeNumber: Int? = null,
    val episodeNumberInferred: Boolean = false,
    val durationSec: Double? = null,
    val httpStatus: Int? = null,
    val primaryHttpStatus: Int? = null,
    val primaryReturnedCount: Int = 0,
    val diagnosticHttpStatus: Int? = null,
    val diagnosticReturnedCount: Int = 0,
    val returnedCount: Int = 0,
    val acceptedCount: Int = 0,
    val fromCache: Boolean = false,
    val candidates: List<AniSkipCandidateDiagnostic> = emptyList(),
    val detail: String? = null
) {
    val hasAnyTimestamp: Boolean get() = opening != null || ending != null
}

data class ResolvedEpisodeNumber(
    val number: Int,
    val inferredFromTitle: Boolean
)

data class SeekBarSkipMarker(
    val startFraction: Float,
    val endFraction: Float,
    val isOpening: Boolean
)

data class UpNextTriggerResult(
    val triggerPositionMs: Long,
    val source: UpNextTriggerSource
)

data class UpNextDiagnostics(
    val statusLabel: String,
    val reason: String? = null,
    val triggerSourceLabel: String,
    val showAtLabel: String,
    val positionLabel: String,
    val durationLabel: String,
    val thresholdReached: Boolean,
    val hasNextEpisode: Boolean,
    val nextEpisodeLabel: String?,
    val dismissed: Boolean,
    val eligible: Boolean
)

/**
 * Pure, testable logic for AniSkip OP/ED intervals and the fullscreen player "Up Next" prompt.
 * Never triggers automatic skipping, never triggers automatic next-episode playback,
 * and never mutates episode watched state.
 */
object UpNextPromptLogic {

    private const val FALLBACK_RATIO = 0.93
    private const val FALLBACK_REMAINING_MS = 90_000L
    private const val SEEK_BACK_HIDE_HYSTERESIS_MS = 5_000L
    private const val MIN_DURATION_TOLERANCE_SEC = 15.0
    private const val MAX_DURATION_TOLERANCE_RATIO = 0.08
    private const val MIN_ENDING_START_RATIO = 0.50
    private const val MIN_INTERVAL_LENGTH_SEC = 10.0
    private const val MAX_INTERVAL_LENGTH_SEC = 300.0
    private val EXPLICIT_EPISODE_REGEX = Regex(
        """^(?:\[[^\]]+\]\s*)?(?:S\d+\s+)?(?:Episode|Ep\.?)\s+0*([1-9]\d{0,3})(?:\s*$|[\s:\-—].*)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Conservative episode number resolver for AniSkip lookups:
     * 1. Explicit positive whole `episode.episodeNumber`.
     * 2. Explicit `"Episode N"` / `"Ep N"` prefix in `episode.displayTitle`.
     * Never trusts list index, fractional specials, episode 0, or arbitrary digits.
     */
    fun resolveEpisodeNumber(episode: AnimeEpisode?): ResolvedEpisodeNumber? {
        if (episode == null) return null
        val explicit = episode.episodeNumber
        if (explicit != null) {
            return if (explicit > 0f && explicit % 1f == 0f) {
                ResolvedEpisodeNumber(number = explicit.toInt(), inferredFromTitle = false)
            } else {
                null
            }
        }
        val rawTitle = episode.displayTitle?.trim().orEmpty()
        if (rawTitle.isEmpty()) return null
        val match = EXPLICIT_EPISODE_REGEX.matchEntire(rawTitle) ?: return null
        val parsed = match.groupValues.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return ResolvedEpisodeNumber(number = parsed, inferredFromTitle = true)
    }

    fun computeFallbackTriggerMs(durationMs: Long): Long? {
        if (durationMs <= 0L) return null
        val ratioMs = (durationMs * FALLBACK_RATIO).roundToLong()
        val remainingMs = durationMs - FALLBACK_REMAINING_MS
        return max(ratioMs, remainingMs).coerceIn(1L, durationMs)
    }

    /**
     * Single source of truth explaining why an interval is accepted (`null`)
     * or rejected (exact human-readable reason).
     */
    fun rejectionReason(interval: AniSkipInterval, actualDurationSec: Double): String? {
        if (actualDurationSec <= 0.0 || !actualDurationSec.isFinite()) return "Invalid video duration"
        if (!interval.isOpening && !interval.isEnding) return "Unsupported type: ${interval.skipType}"
        if (!interval.startTimeSec.isFinite() || !interval.endTimeSec.isFinite() || !interval.episodeLengthSec.isFinite()) {
            return "Non-finite timestamp"
        }
        if (interval.startTimeSec < 0.0 || interval.endTimeSec <= interval.startTimeSec) {
            return "Invalid start/end range"
        }
        if (interval.episodeLengthSec <= 0.0) return "Recorded length missing (0s)"

        val lengthSec = interval.endTimeSec - interval.startTimeSec
        if (lengthSec < MIN_INTERVAL_LENGTH_SEC || lengthSec > MAX_INTERVAL_LENGTH_SEC) {
            return "Segment length ${lengthSec.toInt()}s out of bounds (${MIN_INTERVAL_LENGTH_SEC.toInt()}s–${MAX_INTERVAL_LENGTH_SEC.toInt()}s)"
        }

        val diffSec = abs(interval.episodeLengthSec - actualDurationSec)
        val toleranceSec = max(MIN_DURATION_TOLERANCE_SEC, actualDurationSec * MAX_DURATION_TOLERANCE_RATIO)
        if (diffSec > toleranceSec) {
            return "Length diff ${diffSec.toInt()}s exceeds tolerance ±${toleranceSec.toInt()}s"
        }
        if (interval.endTimeSec > actualDurationSec + 2.0) {
            return "Ends past video duration (${formatClock(interval.endTimeSec)} > ${formatClock(actualDurationSec)})"
        }

        if (interval.isEnding) {
            if (interval.startTimeSec < actualDurationSec * MIN_ENDING_START_RATIO) {
                return "ED starts before 50% of video"
            }
            if (interval.startTimeSec >= actualDurationSec - 5.0) {
                return "ED starts too close to end of video"
            }
        }
        return null
    }

    fun isIntervalReliable(interval: AniSkipInterval, actualDurationSec: Double): Boolean =
        rejectionReason(interval, actualDurationSec) == null

    fun parseCandidateDiagnostics(
        json: String,
        actualDurationSec: Double,
        fromUnfilteredProbe: Boolean = false
    ): List<AniSkipCandidateDiagnostic> {
        if (json.isBlank()) return emptyList()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        if (!root.optBoolean("found", false)) return emptyList()
        val results = root.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<AniSkipCandidateDiagnostic>(results.length())
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val skipType = item.optString("skipType").trim().lowercase(Locale.US)
            if (skipType != "op" && skipType != "ed" && skipType != "mixed-op" && skipType != "mixed-ed") {
                continue
            }
            val interval = item.optJSONObject("interval") ?: continue
            val start = interval.optDouble("startTime", Double.NaN)
            val end = interval.optDouble("endTime", Double.NaN)
            val epLen = item.optDouble("episodeLength", Double.NaN).takeIf { it.isFinite() }
                ?: interval.optDouble("episodeLength", Double.NaN)
            if (!start.isFinite() || !end.isFinite() || !epLen.isFinite()) continue
            val candidate = AniSkipInterval(skipType, start, end, epLen)
            val reason = rejectionReason(candidate, actualDurationSec)
            val diffSec = epLen - actualDurationSec
            val diffPct = if (actualDurationSec > 0.0) abs(diffSec) / actualDurationSec * 100.0 else 0.0
            out.add(
                AniSkipCandidateDiagnostic(
                    skipType = skipType,
                    startTimeSec = start,
                    endTimeSec = end,
                    recordedLengthSec = epLen,
                    actualDurationSec = actualDurationSec,
                    diffSec = diffSec,
                    diffPercent = diffPct,
                    accepted = reason == null,
                    reason = reason,
                    fromUnfilteredProbe = fromUnfilteredProbe
                )
            )
        }
        return out
    }

    /**
     * Parses an AniSkip v2 `/skip-times/{malId}/{episodeNumber}` response for
     * `op`, `mixed-op`, `ed`, and `mixed-ed`, returning validated intervals and diagnostic status.
     */
    fun parseAndSelectIntervals(
        json: String,
        actualDurationSec: Double,
        malId: Int? = null,
        episodeNumber: Int? = null
    ): AniSkipResult {
        if (json.isBlank() || actualDurationSec <= 0.0) {
            return AniSkipResult(
                status = AniSkipStatus.NO_TIMESTAMPS,
                malId = malId,
                episodeNumber = episodeNumber
            )
        }
        val root = runCatching { JSONObject(json) }.getOrNull()
            ?: return AniSkipResult(
                status = AniSkipStatus.REQUEST_FAILED,
                malId = malId,
                episodeNumber = episodeNumber,
                detail = "Invalid JSON response"
            )
        if (!root.optBoolean("found", false)) {
            return AniSkipResult(
                status = AniSkipStatus.NO_TIMESTAMPS,
                malId = malId,
                episodeNumber = episodeNumber
            )
        }
        val results = root.optJSONArray("results")
            ?: return AniSkipResult(
                status = AniSkipStatus.NO_TIMESTAMPS,
                malId = malId,
                episodeNumber = episodeNumber
            )

        val rawCandidates = ArrayList<AniSkipInterval>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val skipType = item.optString("skipType").trim().lowercase(Locale.US)
            if (skipType != "op" && skipType != "ed" && skipType != "mixed-op" && skipType != "mixed-ed") {
                continue
            }
            val interval = item.optJSONObject("interval") ?: continue
            val start = interval.optDouble("startTime", Double.NaN)
            val end = interval.optDouble("endTime", Double.NaN)
            val epLen = item.optDouble("episodeLength", Double.NaN).takeIf { it.isFinite() }
                ?: interval.optDouble("episodeLength", Double.NaN)
            if (!start.isFinite() || !end.isFinite() || !epLen.isFinite()) continue
            rawCandidates.add(
                AniSkipInterval(
                    skipType = skipType,
                    startTimeSec = start,
                    endTimeSec = end,
                    episodeLengthSec = epLen
                )
            )
        }

        if (rawCandidates.isEmpty()) {
            return AniSkipResult(
                status = AniSkipStatus.NO_TIMESTAMPS,
                malId = malId,
                episodeNumber = episodeNumber,
                durationSec = actualDurationSec,
                returnedCount = 0,
                acceptedCount = 0
            )
        }

        val diagnostics = parseCandidateDiagnostics(json, actualDurationSec, fromUnfilteredProbe = false)
        val valid = rawCandidates.filter { isIntervalReliable(it, actualDurationSec) }
        if (valid.isEmpty()) {
            return AniSkipResult(
                status = AniSkipStatus.TIMESTAMP_MISMATCH,
                malId = malId,
                episodeNumber = episodeNumber,
                durationSec = actualDurationSec,
                primaryReturnedCount = rawCandidates.size,
                returnedCount = rawCandidates.size,
                acceptedCount = 0,
                candidates = diagnostics,
                detail = diagnostics.firstOrNull { !it.accepted }?.reason
                    ?: "Returned intervals did not match video duration"
            )
        }

        val opening = valid.firstOrNull { it.skipType == "op" }
            ?: valid.filter { it.skipType == "mixed-op" }.minByOrNull { it.startTimeSec }
        val ending = valid.firstOrNull { it.skipType == "ed" }
            ?: valid.filter { it.skipType == "mixed-ed" }.minByOrNull { it.startTimeSec }

        return AniSkipResult(
            status = AniSkipStatus.MATCHED,
            opening = opening,
            ending = ending,
            malId = malId,
            episodeNumber = episodeNumber,
            durationSec = actualDurationSec,
            primaryReturnedCount = rawCandidates.size,
            returnedCount = rawCandidates.size,
            acceptedCount = valid.size,
            candidates = diagnostics
        )
    }

    fun parseAndSelectEndingInterval(json: String, actualDurationSec: Double): AniSkipInterval? =
        parseAndSelectIntervals(json, actualDurationSec).ending

    /**
     * Returns the currently active validated OP or ED interval at [positionMs], or null.
     */
    fun findActiveSkipInterval(
        positionMs: Long,
        durationMs: Long,
        result: AniSkipResult?
    ): AniSkipInterval? {
        if (result == null || result.status != AniSkipStatus.MATCHED || durationMs <= 0L || positionMs < 0L) {
            return null
        }
        val posSec = positionMs / 1000.0
        val op = result.opening
        if (op != null && posSec >= op.startTimeSec && posSec < op.endTimeSec) {
            return op
        }
        val ed = result.ending
        if (ed != null && posSec >= ed.startTimeSec && posSec < ed.endTimeSec) {
            return ed
        }
        return null
    }

    fun formatSecondsRange(interval: AniSkipInterval): String =
        "${formatClock(interval.startTimeSec)} - ${formatClock(interval.endTimeSec)}"

    fun formatClockMs(ms: Long): String =
        if (ms <= 0L) "--:--" else formatClock(ms / 1000.0)

    fun buildDiagnostics(
        positionMs: Long,
        durationMs: Long,
        trigger: UpNextTriggerResult?,
        nextEpisode: AnimeEpisode?,
        dismissedForEpisode: Boolean,
        isPlayingAd: Boolean = false,
        isTransitioning: Boolean = false
    ): UpNextDiagnostics {
        val hasNext = nextEpisode != null
        val thresholdReached = trigger != null && durationMs > 0L && positionMs >= trigger.triggerPositionMs
        val eligible = hasNext && !dismissedForEpisode && !isPlayingAd && !isTransitioning && thresholdReached
        val statusLabel: String
        val reason: String?
        when {
            !hasNext -> {
                statusLabel = "Unavailable"
                reason = "No next episode in selected source"
            }
            durationMs <= 0L || trigger == null -> {
                statusLabel = "Waiting"
                reason = "Video duration not ready"
            }
            dismissedForEpisode -> {
                statusLabel = "Dismissed"
                reason = "Hidden for current episode session"
            }
            isPlayingAd -> {
                statusLabel = "Waiting"
                reason = "Ad playback active"
            }
            isTransitioning -> {
                statusLabel = "Waiting"
                reason = "Transitioning to next episode"
            }
            thresholdReached -> {
                statusLabel = "Ready"
                reason = null
            }
            else -> {
                statusLabel = "Waiting"
                reason = "Playback has not reached trigger"
            }
        }
        val sourceLabel = when (trigger?.source) {
            UpNextTriggerSource.ANISKIP_ED -> "AniSkip ED"
            UpNextTriggerSource.DURATION_FALLBACK -> "Duration fallback"
            null -> "Pending"
        }
        return UpNextDiagnostics(
            statusLabel = statusLabel,
            reason = reason,
            triggerSourceLabel = sourceLabel,
            showAtLabel = trigger?.triggerPositionMs?.let(::formatClockMs) ?: "--:--",
            positionLabel = formatClockMs(positionMs),
            durationLabel = formatClockMs(durationMs),
            thresholdReached = thresholdReached,
            hasNextEpisode = hasNext,
            nextEpisodeLabel = nextEpisode?.let(::formatNextEpisodeLabel),
            dismissed = dismissedForEpisode,
            eligible = eligible
        )
    }

    /**
     * Converts validated AniSkip OP/ED intervals into clamped proportional seekbar markers.
     * Returns an empty list when duration is invalid or AniSkip did not match.
     */
    fun computeSeekBarMarkers(
        durationMs: Long,
        result: AniSkipResult?
    ): List<SeekBarSkipMarker> {
        if (durationMs <= 0L || result == null || result.status != AniSkipStatus.MATCHED) {
            return emptyList()
        }
        val durationSec = durationMs / 1000.0
        val markers = ArrayList<SeekBarSkipMarker>(2)
        result.opening?.let { op ->
            val start = (op.startTimeSec / durationSec).toFloat().coerceIn(0f, 1f)
            val end = (op.endTimeSec / durationSec).toFloat().coerceIn(0f, 1f)
            if (end > start) {
                markers.add(SeekBarSkipMarker(start, end, isOpening = true))
            }
        }
        result.ending?.let { ed ->
            val start = (ed.startTimeSec / durationSec).toFloat().coerceIn(0f, 1f)
            val end = (ed.endTimeSec / durationSec).toFloat().coerceIn(0f, 1f)
            if (end > start) {
                markers.add(SeekBarSkipMarker(start, end, isOpening = false))
            }
        }
        return markers.sortedBy { it.startFraction }
    }

    private fun formatClock(seconds: Double): String {
        val total = seconds.toLong().coerceAtLeast(0L)
        val m = total / 60L
        val s = total % 60L
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun resolveTrigger(
        durationMs: Long,
        endingInterval: AniSkipInterval?
    ): UpNextTriggerResult? {
        if (durationMs <= 0L) return null
        val actualDurationSec = durationMs / 1000.0
        if (endingInterval != null && isIntervalReliable(endingInterval, actualDurationSec)) {
            val triggerMs = (endingInterval.startTimeSec * 1000.0).roundToLong()
                .coerceIn(1L, durationMs)
            return UpNextTriggerResult(triggerMs, UpNextTriggerSource.ANISKIP_ED)
        }
        val fallbackMs = computeFallbackTriggerMs(durationMs) ?: return null
        return UpNextTriggerResult(fallbackMs, UpNextTriggerSource.DURATION_FALLBACK)
    }

    fun shouldShowPrompt(
        positionMs: Long,
        durationMs: Long,
        trigger: UpNextTriggerResult?,
        hasNextEpisode: Boolean,
        dismissedForEpisode: Boolean,
        currentlyVisible: Boolean,
        isPlayingAd: Boolean = false,
        isTransitioning: Boolean = false
    ): Boolean {
        if (!hasNextEpisode || dismissedForEpisode || isPlayingAd || isTransitioning) return false
        if (durationMs <= 0L || trigger == null) return false
        if (positionMs < 0L) return false
        return if (currentlyVisible) {
            positionMs >= trigger.triggerPositionMs - SEEK_BACK_HIDE_HYSTERESIS_MS
        } else {
            positionMs >= trigger.triggerPositionMs
        }
    }

    fun resolveNextEpisode(
        episodes: List<AnimeEpisode>,
        currentEpisode: AnimeEpisode?
    ): AnimeEpisode? {
        if (currentEpisode == null || episodes.isEmpty()) return null
        val index = episodes.indexOfFirst { it.id == currentEpisode.id }
        if (index < 0 || index + 1 >= episodes.size) return null
        return episodes[index + 1]
    }

    fun formatNextEpisodeLabel(nextEpisode: AnimeEpisode): String {
        val number = nextEpisode.episodeNumber
        val formattedNumber = if (number != null && number > 0f) {
            if (number % 1f == 0f) number.toInt().toString() else number.toString()
        } else {
            null
        }
        val rawTitle = (nextEpisode.displayTitle?.takeIf { it.isNotBlank() } ?: nextEpisode.name).trim()
        val numPrefix = formattedNumber?.let { "Episode $it" }
        return when {
            numPrefix != null && rawTitle.isBlank() -> numPrefix
            numPrefix != null && rawTitle.equals(numPrefix, ignoreCase = true) -> numPrefix
            numPrefix != null && rawTitle.equals("Ep $formattedNumber", ignoreCase = true) -> numPrefix
            numPrefix != null && rawTitle.equals("Ep. $formattedNumber", ignoreCase = true) -> numPrefix
            numPrefix != null -> "$numPrefix — $rawTitle"
            rawTitle.isNotBlank() -> rawTitle
            else -> "Next Episode"
        }
    }
}
