package com.jeiziproductions.yipyip.otaku.core.matching

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import java.text.Normalizer
import kotlin.math.abs

enum class MatchConfidence(val label: String?) {
    EXACT("Exact match"),
    LIKELY("Likely match"),
    UNCERTAIN(null),
    UNRELATED(null)
}

data class ScoredSourceCandidate(
    val anime: AnimeSummary,
    val sourceName: String,
    val score: Int,
    val confidence: MatchConfidence
)

sealed interface AutoMatchOutcome {
    data class Matched(val best: ScoredSourceCandidate) : AutoMatchOutcome
    data class Ambiguous(val suggestions: List<ScoredSourceCandidate>) : AutoMatchOutcome
    data object NoMatch : AutoMatchOutcome
}

/**
 * Conservative, identity-aware AniList -> CloudStream candidate matcher.
 * - Separates candidates into EXACT, LIKELY, UNCERTAIN, and UNRELATED.
 * - Preserves season, part, cour, and format tokens so Season 1 never matches Season 2.
 * - Requires distinctive token coverage so single shared words (e.g. "promised") never
 *   produce false-positive LIKELY matches.
 * - Auto-linking requires EXACT or strong conflict-free LIKELY with a clear gap over runner-up.
 */
object SourceMatcher {

    const val AUTO_MATCH_THRESHOLD = 78
    const val MIN_CONFIDENCE_GAP = 15

    private val SEASON_REGEX = Regex("\\b(?:season|s)\\s*(\\d{1,2})\\b")
    private val ORDINAL_SEASON_REGEX = Regex("\\b(\\d{1,2})(?:st|nd|rd|th)\\s+season\\b")
    private val PART_REGEX = Regex("\\b(?:part|cour)\\s*(\\d{1,2})\\b")
    private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}\\s]")
    private val SPACE_REGEX = Regex("\\s+")
    private val STOP_WORDS = setOf(
        "the", "a", "an", "of", "no", "wo", "ni", "wa", "to", "and", "in", "on", "for", "my", "our", "your"
    )

    /** Returns up to 2 strongest deduplicated query variants for searching providers. */
    fun buildSearchVariants(media: AniListMedia): List<String> {
        val raw = buildList {
            media.titleEnglish?.takeIf { it.isNotBlank() }?.let(::add)
            if (media.titleRomaji.isNotBlank()) add(media.titleRomaji)
            media.synonyms.firstOrNull { it.isNotBlank() && it.length in 3..60 }?.let(::add)
            media.titleNative?.takeIf { it.isNotBlank() }?.let(::add)
        }
        val seenNorm = mutableSetOf<String>()
        return raw.filter { candidate ->
            val norm = normalizeTitle(candidate)
            norm.length >= 2 && seenNorm.add(norm)
        }.take(2)
    }

    fun evaluate(
        media: AniListMedia,
        candidates: List<Pair<AnimeSummary, String>>
    ): AutoMatchOutcome {
        if (candidates.isEmpty()) return AutoMatchOutcome.NoMatch
        val ranked = candidates
            .distinctBy { it.first.id }
            .map { (summary, sourceName) -> classify(media, summary, sourceName) }
            .sortedByDescending { it.score }

        val strong = ranked.filter { it.confidence == MatchConfidence.EXACT || it.confidence == MatchConfidence.LIKELY }
        if (strong.isEmpty()) {
            val uncertain = ranked.filter { it.confidence == MatchConfidence.UNCERTAIN }.take(8)
            return if (uncertain.isEmpty()) AutoMatchOutcome.NoMatch else AutoMatchOutcome.Ambiguous(uncertain)
        }

        val best = strong.first()
        val runnerUp = ranked.getOrNull(1)
        val hasClearGap = runnerUp == null || (best.score - runnerUp.score) >= MIN_CONFIDENCE_GAP
        return if (best.score >= AUTO_MATCH_THRESHOLD && hasClearGap) {
            AutoMatchOutcome.Matched(best)
        } else {
            AutoMatchOutcome.Ambiguous(strong.take(8))
        }
    }

    fun classify(
        media: AniListMedia,
        candidate: AnimeSummary,
        sourceName: String
    ): ScoredSourceCandidate {
        val targetTitles = media.allTitles.map(::normalizeTitle).filter { it.isNotEmpty() }
        val candNorm = normalizeTitle(candidate.title)
        if (targetTitles.isEmpty() || candNorm.isEmpty()) {
            return ScoredSourceCandidate(candidate, sourceName, 0, MatchConfidence.UNRELATED)
        }

        val targetSeason = targetTitles.firstNotNullOfOrNull(::extractSeasonNumber)
        val candSeason = extractSeasonNumber(candNorm)
        val targetPart = targetTitles.firstNotNullOfOrNull(::extractPartNumber)
        val candPart = extractPartNumber(candNorm)

        // Check season, part, format, and year conflicts explicitly
        val seasonConflict = when {
            targetSeason != null && candSeason != null && targetSeason != candSeason -> true
            targetSeason == null && candSeason != null && candSeason > 1 -> true
            targetSeason != null && targetSeason > 1 && candSeason == null -> true
            else -> false
        }
        val partConflict = when {
            targetPart != null && candPart != null && targetPart != candPart -> true
            (targetPart == null) != (candPart == null) && (targetPart ?: candPart ?: 1) > 1 -> true
            else -> false
        }
        val targetFormat = normalizeFormat(media.format)
        val candFormat = normalizeFormat(candidate.mediaType)
        val formatConflict = targetFormat != null && candFormat != null && targetFormat != candFormat

        val candYear = Regex("\\b(19\\d{2}|20\\d{2})\\b").find(candidate.title)?.groupValues?.get(1)?.toIntOrNull()
        val yearConflict = media.seasonYear != null && candYear != null && abs(media.seasonYear - candYear) > 1

        val hasAnyConflict = seasonConflict || partConflict || formatConflict || yearConflict

        // Whole-title exact normalized match (canonical or alternative/synonym)
        val isExactTitle = targetTitles.any { it == candNorm }

        // Distinctive token coverage (prevents single shared generic word like "promise" from scoring high)
        val candTokens = meaningfulTokens(candNorm)
        var bestJaccard = 0f
        var bestTargetCoverage = 0f
        var bestMatchedCount = 0
        for (t in targetTitles) {
            val tTokens = meaningfulTokens(t)
            if (tTokens.isEmpty() || candTokens.isEmpty()) continue
            val matched = tTokens.intersect(candTokens).size
            val jaccard = matched.toFloat() / tTokens.union(candTokens).size.toFloat()
            val coverage = matched.toFloat() / tTokens.size.toFloat()
            if (jaccard > bestJaccard) {
                bestJaccard = jaccard
                bestTargetCoverage = coverage
                bestMatchedCount = matched
            }
        }

        val baseScore = when {
            isExactTitle -> 86
            bestJaccard >= 0.80f && bestTargetCoverage >= 0.80f -> 74
            bestJaccard >= 0.65f && bestTargetCoverage >= 0.75f && bestMatchedCount >= 2 -> 64
            bestJaccard >= 0.45f && bestMatchedCount >= 2 -> 48
            bestJaccard >= 0.35f && bestTargetCoverage >= 0.50f -> 38
            else -> 10
        }

        var score = baseScore
        if (seasonConflict) score -= 42
        else if (targetSeason != null && candSeason == targetSeason) score += 8
        if (partConflict) score -= 32
        if (formatConflict) score -= 24
        else if (targetFormat != null && candFormat == targetFormat) score += 6
        if (yearConflict) score -= 28
        else if (media.seasonYear != null && candYear != null && abs(media.seasonYear - candYear) <= 1) score += 8
        score = score.coerceIn(0, 100)

        val confidence = when {
            isExactTitle && !hasAnyConflict -> MatchConfidence.EXACT
            isExactTitle && hasAnyConflict -> MatchConfidence.UNCERTAIN
            !hasAnyConflict && bestJaccard >= 0.65f && bestTargetCoverage >= 0.75f && score >= 62 -> MatchConfidence.LIKELY
            score >= 42 -> MatchConfidence.UNCERTAIN
            else -> MatchConfidence.UNRELATED
        }

        return ScoredSourceCandidate(candidate, sourceName, score, confidence)
    }

    fun normalizeTitle(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        var s = decomposed.lowercase()
            .replace("×", "x")
            .replace("–", " ")
            .replace("—", " ")
            .replace("’", "'")
        s = ORDINAL_SEASON_REGEX.replace(s) { m -> "season ${m.groupValues[1]}" }
        s = SEASON_REGEX.replace(s) { m -> "season ${m.groupValues[1]}" }
        s = PART_REGEX.replace(s) { m -> "part ${m.groupValues[1]}" }
        s = s.replace(NON_ALNUM_REGEX, " ")
        return s.replace(SPACE_REGEX, " ").trim()
    }

    private fun extractSeasonNumber(norm: String): Int? =
        SEASON_REGEX.find(norm)?.groupValues?.get(1)?.toIntOrNull()

    private fun extractPartNumber(norm: String): Int? =
        PART_REGEX.find(norm)?.groupValues?.get(1)?.toIntOrNull()

    private fun meaningfulTokens(norm: String): Set<String> =
        norm.split(' ')
            .filter { it.isNotBlank() && it !in STOP_WORDS }
            .toSet()

    private fun normalizeFormat(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val upper = raw.uppercase()
        return when {
            upper.contains("MOVIE") -> "MOVIE"
            upper.contains("OVA") -> "OVA"
            upper.contains("ONA") -> "ONA"
            upper.contains("SPECIAL") -> "SPECIAL"
            upper.contains("ANIME") || upper.contains("TV") -> "TV"
            else -> null
        }
    }
}
