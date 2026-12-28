package com.jeiziproductions.yipyip.otaku.core.player

import com.jeiziproductions.yipyip.otaku.core.library.PreferredAnimeVersion
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import java.util.Locale

data class AudioTrackCandidate(
    val id: String,
    val label: String,
    val language: String?,
    val isDefault: Boolean = false
)

data class AudioSelectionResult(
    val trackId: String?,
    val matchesPreference: Boolean,
    val displayLabel: String?
)

/**
 * Pure, testable audio and subtitle language selection logic (v1.3.0 Phase 2).
 *
 * - For [PreferredAnimeVersion.SUBBED], prefers original-language audio (e.g. Japanese) and
 *   avoids automatically picking English-dubbed audio when an original-language track exists.
 * - For [PreferredAnimeVersion.DUBBED], prefers English audio when available.
 * - Subtitle fallback priority: preferred language -> English -> first available -> none.
 */
object SmartLanguageLogic {
    const val DEFAULT_SUBTITLE_LANGUAGE = "en"

    val SUPPORTED_SUBTITLE_LANGUAGES: List<Pair<String, String>> = listOf(
        "en" to "English",
        "fil" to "Filipino",
        "ja" to "Japanese",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "pt" to "Portuguese",
        "id" to "Indonesian",
        "ko" to "Korean",
        "zh" to "Chinese",
        "ar" to "Arabic",
        "ru" to "Russian",
        "it" to "Italian"
    )

    private val LANGUAGE_ALIASES: Map<String, Set<String>> = mapOf(
        "en" to setOf("en", "eng", "english"),
        "ja" to setOf("ja", "jp", "jpn", "japanese", "original", "raw"),
        "fil" to setOf("fil", "tl", "tgl", "filipino", "tagalog"),
        "es" to setOf("es", "spa", "spanish", "espanol", "español", "latino"),
        "fr" to setOf("fr", "fra", "fre", "french", "francais", "français"),
        "de" to setOf("de", "deu", "ger", "german", "deutsch"),
        "pt" to setOf("pt", "por", "portuguese", "brazilian", "pt-br"),
        "id" to setOf("id", "ind", "indonesian", "bahasa"),
        "ko" to setOf("ko", "kor", "korean"),
        "zh" to setOf("zh", "zho", "chi", "chinese", "mandarin", "cantonese"),
        "ar" to setOf("ar", "ara", "arabic"),
        "ru" to setOf("ru", "rus", "russian"),
        "it" to setOf("it", "ita", "italian")
    )

    fun displayNameForCode(code: String): String {
        val norm = normalizeCode(code)
        return SUPPORTED_SUBTITLE_LANGUAGES.firstOrNull { it.first == norm }?.second
            ?: code.trim().replaceFirstChar { it.uppercase() }.ifBlank { "English" }
    }

    fun normalizeCode(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val lower = raw.trim().lowercase(Locale.US).replace('_', '-')
        val primary = lower.substringBefore('-').substringBefore(' ')
        for ((code, aliases) in LANGUAGE_ALIASES) {
            if (lower in aliases || primary in aliases) return code
            if (aliases.any { alias -> alias.length >= 4 && lower.contains(alias) }) return code
        }
        return primary
    }

    fun matchesLanguage(trackValue: String?, targetCodeOrName: String?): Boolean {
        if (trackValue.isNullOrBlank() || targetCodeOrName.isNullOrBlank()) return false
        val aNorm = normalizeCode(trackValue)
        val bNorm = normalizeCode(targetCodeOrName)
        if (aNorm.isNotEmpty() && bNorm.isNotEmpty() && aNorm == bNorm) return true
        val aRaw = trackValue.trim().lowercase(Locale.US)
        val bRaw = targetCodeOrName.trim().lowercase(Locale.US)
        return aRaw == bRaw || aRaw.contains(bRaw) || bRaw.contains(aRaw)
    }

    private fun isEnglishAudio(track: AudioTrackCandidate): Boolean {
        val labelLower = track.label.lowercase(Locale.US)
        if (labelLower.contains("dub") && !labelLower.contains("non-dub")) {
            return matchesLanguage(track.language, "en") || labelLower.contains("eng") || !matchesLanguage(track.language, "ja")
        }
        return matchesLanguage(track.language, "en") || matchesLanguage(track.label, "en")
    }

    private fun isOriginalAudio(track: AudioTrackCandidate, originalLanguageCode: String?): Boolean {
        val labelLower = track.label.lowercase(Locale.US)
        if (labelLower.contains("original") || labelLower.contains("raw")) return true
        if (!originalLanguageCode.isNullOrBlank()) {
            return matchesLanguage(track.language, originalLanguageCode) ||
                matchesLanguage(track.label, originalLanguageCode)
        }
        return false
    }

    /**
     * Selects the best audio track according to [preferredVersion].
     * When [originalLanguageCode] is provided (default `"ja"` for anime), Subbed avoids
     * selecting English-dubbed audio when an original-language or non-English track exists.
     */
    fun resolveBestAudioTrack(
        tracks: List<AudioTrackCandidate>,
        preferredVersion: PreferredAnimeVersion,
        originalLanguageCode: String? = "ja"
    ): AudioSelectionResult {
        if (tracks.isEmpty()) return AudioSelectionResult(null, matchesPreference = false, displayLabel = null)
        if (tracks.size == 1) {
            val only = tracks.first()
            val matches = when (preferredVersion) {
                PreferredAnimeVersion.SUBBED -> !isEnglishAudio(only) || isOriginalAudio(only, originalLanguageCode)
                PreferredAnimeVersion.DUBBED -> isEnglishAudio(only)
            }
            return AudioSelectionResult(only.id, matches, only.label)
        }

        val chosen = when (preferredVersion) {
            PreferredAnimeVersion.SUBBED -> {
                tracks.firstOrNull { isOriginalAudio(it, originalLanguageCode) }
                    ?: tracks.firstOrNull { !isEnglishAudio(it) && it.language != null && it.language != "und" }
                    ?: tracks.firstOrNull { !isEnglishAudio(it) }
            }
            PreferredAnimeVersion.DUBBED -> {
                tracks.firstOrNull { isEnglishAudio(it) }
            }
        }

        return if (chosen != null) {
            AudioSelectionResult(chosen.id, matchesPreference = true, displayLabel = chosen.label)
        } else {
            val fallback = tracks.firstOrNull { it.isDefault } ?: tracks.first()
            AudioSelectionResult(fallback.id, matchesPreference = false, displayLabel = fallback.label)
        }
    }

    /**
     * Resolves the best subtitle track URL with priority:
     * 1. [perAnimePreferredLang] (if present and available)
     * 2. [globalPreferredLang] (e.g. `"en"`, `"fil"`, `"es"`)
     * 3. English fallback (`"en"`)
     * 4. First available subtitle track
     * 5. `null` when no subtitle tracks exist
     */
    fun resolveBestSubtitleUrl(
        subtitles: List<SubtitleTrack>,
        globalPreferredLang: String = DEFAULT_SUBTITLE_LANGUAGE,
        perAnimePreferredLang: String? = null
    ): String? {
        if (subtitles.isEmpty()) return null
        if (!perAnimePreferredLang.isNullOrBlank()) {
            subtitles.firstOrNull { matchesLanguage(it.language, perAnimePreferredLang) }
                ?.let { return it.url }
        }
        if (globalPreferredLang.isNotBlank()) {
            subtitles.firstOrNull { matchesLanguage(it.language, globalPreferredLang) }
                ?.let { return it.url }
        }
        // Fallback to English if global preference wasn't available
        subtitles.firstOrNull { matchesLanguage(it.language, DEFAULT_SUBTITLE_LANGUAGE) }
            ?.let { return it.url }
        // Fallback to another available track rather than leaving subtitles silently off
        return subtitles.first().url
    }

    /**
     * Helper to check whether a provider episode's dubStatus label aligns with the user's
     * preferred anime version. Does NOT prove audio language on its own — used only as a
     * tie-breaker / preference filter when selecting among available provider variants.
     */
    fun isDubOptionCompatible(option: String?, preferredVersion: PreferredAnimeVersion): Boolean {
        if (option.isNullOrBlank()) return true
        val norm = option.trim().lowercase(Locale.US)
        return when (preferredVersion) {
            PreferredAnimeVersion.SUBBED -> norm.contains("sub") || norm == "raw" || norm == "jp" || norm == "japanese"
            PreferredAnimeVersion.DUBBED -> norm.contains("dub")
        }
    }
}
