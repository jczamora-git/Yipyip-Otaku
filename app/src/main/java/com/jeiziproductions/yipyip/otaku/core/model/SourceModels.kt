package com.jeiziproductions.yipyip.otaku.core.model

enum class SourceKind {
    ANIME,
    MANGA
}

enum class Capability {
    DISCOVERY,
    LOADING,
    SEARCH,
    DETAILS,
    EPISODES_OR_CHAPTERS,
    CONTENT_RESOLUTION,
    CONTENT_RENDERING
}

enum class CapabilityStatus {
    PASS,
    FAIL,
    BLOCKED,
    NOT_TESTED
}

enum class StreamType {
    HLS,
    DASH,
    PROGRESSIVE,
    UNKNOWN
}

data class SourceDescriptor(
    val id: String,
    val name: String,
    val kind: SourceKind,
    val language: String,
    val extensionPackage: String,
    val apiVersion: String,
    val isAvailable: Boolean = true,
    val supportsPopular: Boolean = false,
    val supportsLatest: Boolean = false,
    val supportsMainPage: Boolean = false,
    val unavailableReason: String? = null
)

data class MediaPage<T>(
    val items: List<T>,
    val hasNextPage: Boolean = false
)

// Anime domain models

data class AnimeSummary(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val sourceId: String
)

data class AnimeDetails(
    val id: String,
    val url: String,
    val title: String,
    val description: String? = null,
    val artist: String? = null,
    val author: String? = null,
    val genres: List<String> = emptyList(),
    val status: String? = null,
    val thumbnailUrl: String? = null,
    val sourceId: String
)

data class AnimeEpisode(
    val id: String,
    val url: String,
    val name: String,
    val episodeNumber: Float? = null,
    val uploadDateEpochMs: Long = 0L,
    val scanlator: String? = null
)

data class SubtitleTrack(
    val url: String,
    val language: String
)

data class AudioTrack(
    val url: String,
    val language: String
)

data class StreamCandidate(
    val url: String,
    val quality: String,
    val streamType: StreamType,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val audioTracks: List<AudioTrack> = emptyList(),
    val language: String? = null
)

// Manga domain models

data class MangaSummary(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val sourceId: String
)

data class MangaDetails(
    val id: String,
    val url: String,
    val title: String,
    val description: String? = null,
    val artist: String? = null,
    val author: String? = null,
    val genres: List<String> = emptyList(),
    val status: String? = null,
    val thumbnailUrl: String? = null,
    val sourceId: String
)

data class MangaChapter(
    val id: String,
    val url: String,
    val name: String,
    val chapterNumber: Float? = null,
    val uploadDateEpochMs: Long = 0L,
    val scanlator: String? = null
)

data class MangaPage(
    val index: Int,
    val imageUrl: String?,
    val headers: Map<String, String> = emptyMap(),
    val isAvailable: Boolean = !imageUrl.isNullOrBlank()
)

data class DiagnosticRecord(
    val timestampMs: Long,
    val sourceId: String?,
    val sourceName: String?,
    val extensionPackage: String?,
    val apiVersion: String?,
    val operation: String,
    val durationMs: Long,
    val resultCount: Int? = null,
    val errorCategory: String? = null,
    val httpStatus: Int? = null,
    val failureReason: String? = null,
    val succeeded: Boolean
)
