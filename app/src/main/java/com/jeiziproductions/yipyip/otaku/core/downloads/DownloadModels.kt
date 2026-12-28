package com.jeiziproductions.yipyip.otaku.core.downloads

import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import java.util.Locale

enum class DownloadState(val label: String) {
    QUEUED("Queued"),
    PREPARING("Preparing"),
    DOWNLOADING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    val isTerminal: Boolean get() = this == COMPLETED || this == FAILED || this == CANCELLED
    val isActive: Boolean get() = this == PREPARING || this == DOWNLOADING

    companion object {
        fun fromNameOrDefault(raw: String?): DownloadState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FAILED
    }
}

enum class DownloadFormat(val label: String, val isAdaptive: Boolean) {
    PROGRESSIVE("Video File", false),
    ADAPTIVE_HLS("Offline Stream (HLS)", true),
    ADAPTIVE_DASH("Offline Stream (DASH)", true);

    companion object {
        fun fromNameOrDefault(raw: String?): DownloadFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PROGRESSIVE
    }
}

enum class DownloadStorageLocation(val label: String, val description: String) {
    PUBLIC_DOWNLOADS(
        "Download/Yipyip Otaku/Anime",
        "Visible in file managers; compatible videos may remain after uninstall."
    ),
    APP_STORAGE(
        "App Storage",
        "Managed by Yipyip Otaku for reliable offline playback; removed on uninstall."
    ),
    MOVIES_GALLERY(
        "Movies/Yipyip Otaku",
        "Gallery-compatible location for standard MP4 downloads."
    ),
    CUSTOM_FOLDER(
        "Custom Folder",
        "User-selected folder authorized via Android Storage Access Framework."
    );

    companion object {
        fun fromNameOrDefault(raw: String?): DownloadStorageLocation =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLIC_DOWNLOADS
    }
}

data class DownloadPreferences(
    val storageLocation: DownloadStorageLocation = DownloadStorageLocation.PUBLIC_DOWNLOADS,
    val wifiOnly: Boolean = false,
    val parallelDownloads: Int = DEFAULT_PARALLEL_DOWNLOADS,
    val customTreeUri: String? = null
) {
    companion object {
        const val DEFAULT_PARALLEL_DOWNLOADS = 2
        const val MIN_PARALLEL_DOWNLOADS = 1
        const val MAX_PARALLEL_DOWNLOADS = 4
    }
}

data class DownloadRecord(
    val downloadId: String,
    val canonicalAnimeKey: String,
    val canonicalEpisodeKey: String,
    val anilistId: Int? = null,
    val animeId: String,
    val animeTitle: String,
    val thumbnailUrl: String? = null,
    val sourceId: String,
    val sourceName: String,
    val episodeId: String,
    val episodeUrl: String,
    val episodeName: String,
    val episodeNumber: Float? = null,
    val season: Int? = null,
    val dubStatus: String? = null,
    val streamUrl: String,
    val streamType: StreamType = StreamType.UNKNOWN,
    val format: DownloadFormat = DownloadFormat.PROGRESSIVE,
    val quality: String = "Auto",
    val headers: Map<String, String> = emptyMap(),
    val subtitleUrl: String? = null,
    val subtitleLanguage: String? = null,
    val localSubtitleUri: String? = null,
    val storageLocation: DownloadStorageLocation = DownloadStorageLocation.PUBLIC_DOWNLOADS,
    val localUri: String? = null,
    val relativePath: String? = null,
    val mimeType: String = "video/mp4",
    val state: DownloadState = DownloadState.QUEUED,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    /** Real percent (0..100) reported by Media3 or progressive byte math; -1f when unknown. */
    val reportedPercent: Float = -1f,
    /** Current smoothed download speed in bytes/sec; 0L when unknown/inactive. */
    val speedBytesPerSec: Long = 0L,
    val errorMessage: String? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val completedAtMs: Long? = null,
    val isFileMissing: Boolean = false
) {
    /**
     * Returns true when a reliable completion percentage is available (never fabricated).
     */
    val hasKnownProgress: Boolean
        get() = state == DownloadState.COMPLETED ||
            totalBytes > 0L ||
            (reportedPercent in 0f..100f)

    val progressFraction: Float
        get() = when {
            state == DownloadState.COMPLETED -> 1f
            totalBytes > 0L -> (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
            reportedPercent in 0f..100f -> (reportedPercent / 100f).coerceIn(0f, 0.99f)
            else -> 0f
        }
}

data class DownloadStorageStats(
    val totalDownloadedBytes: Long = 0L,
    val availableDeviceBytes: Long = 0L,
    val completedCount: Int = 0,
    val queuedCount: Int = 0,
    val activeCount: Int = 0,
    val failedCount: Int = 0
)

/**
 * Pure, testable helpers for download naming, format detection, duplicate prevention,
 * storage space checks, and statistics.
 */
object DownloadLogic {
    private val INVALID_PATH_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val MULTI_SPACE = Regex("\\s+")
    private const val MAX_SEGMENT_LENGTH = 72
    private const val MIN_FREE_BUFFER_BYTES = 50L * 1024L * 1024L // 50 MB safety buffer

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .replace(INVALID_PATH_CHARS, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
            .trim('.')
        return cleaned.take(MAX_SEGMENT_LENGTH).ifBlank { "Untitled" }
    }

    fun buildEpisodeFileName(
        episodeNumber: Float?,
        episodeName: String,
        dubStatus: String? = null,
        extension: String = "mp4"
    ): String {
        val base = if (episodeNumber != null && episodeNumber > 0f) {
            if (episodeNumber % 1f == 0f) {
                "Episode %02d".format(Locale.US, episodeNumber.toInt())
            } else {
                "Episode %.1f".format(Locale.US, episodeNumber)
            }
        } else {
            sanitizeFileName(episodeName)
        }
        val versionSuffix = when {
            dubStatus?.contains("dub", ignoreCase = true) == true -> " (Dub)"
            else -> ""
        }
        val safeExt = extension.trim().trimStart('.').lowercase(Locale.US).ifBlank { "mp4" }
        return "${sanitizeFileName("$base$versionSuffix")}.$safeExt"
    }

    fun buildPublicRelativeDir(
        location: DownloadStorageLocation,
        animeTitle: String
    ): String {
        val safeTitle = sanitizeFileName(animeTitle)
        return when (location) {
            DownloadStorageLocation.PUBLIC_DOWNLOADS -> "Download/Yipyip Otaku/Anime/$safeTitle"
            DownloadStorageLocation.MOVIES_GALLERY -> "Movies/Yipyip Otaku/$safeTitle"
            DownloadStorageLocation.APP_STORAGE -> "YipyipOtaku/Anime/$safeTitle"
            DownloadStorageLocation.CUSTOM_FOLDER -> safeTitle
        }
    }

    fun canonicalDownloadKey(canonicalEpisodeKey: String, dubStatus: String?): String {
        val variant = when {
            dubStatus?.contains("dub", ignoreCase = true) == true -> "dub"
            else -> "sub"
        }
        return "$canonicalEpisodeKey|$variant"
    }

    fun detectFormat(stream: StreamCandidate): DownloadFormat? {
        val lower = stream.url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        return when {
            stream.streamType == StreamType.HLS || lower.endsWith(".m3u8") -> DownloadFormat.ADAPTIVE_HLS
            stream.streamType == StreamType.DASH || lower.endsWith(".mpd") -> DownloadFormat.ADAPTIVE_DASH
            stream.streamType == StreamType.PROGRESSIVE ||
                lower.endsWith(".mp4") ||
                lower.endsWith(".webm") ||
                lower.endsWith(".mkv") -> DownloadFormat.PROGRESSIVE
            else -> null
        }
    }

    fun guessMimeTypeAndExt(url: String, format: DownloadFormat): Pair<String, String> {
        if (format == DownloadFormat.ADAPTIVE_HLS) return "application/x-mpegURL" to "m3u8"
        if (format == DownloadFormat.ADAPTIVE_DASH) return "application/dash+xml" to "mpd"
        val lower = url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        return when {
            lower.endsWith(".webm") -> "video/webm" to "webm"
            lower.endsWith(".mkv") -> "video/x-matroska" to "mkv"
            else -> "video/mp4" to "mp4"
        }
    }

    fun hasEnoughStorage(availableBytes: Long, requiredBytes: Long): Boolean {
        if (availableBytes <= 0L) return false
        val needed = if (requiredBytes > 0L) requiredBytes + MIN_FREE_BUFFER_BYTES else MIN_FREE_BUFFER_BYTES
        return availableBytes >= needed
    }

    fun computeStats(records: List<DownloadRecord>, availableDeviceBytes: Long): DownloadStorageStats {
        var total = 0L
        var completed = 0
        var queued = 0
        var active = 0
        var failed = 0
        records.forEach { r ->
            when (r.state) {
                DownloadState.COMPLETED -> {
                    if (!r.isFileMissing) {
                        completed++
                        total += r.bytesDownloaded.coerceAtLeast(0L)
                    }
                }
                DownloadState.QUEUED -> queued++
                DownloadState.PREPARING, DownloadState.DOWNLOADING -> active++
                DownloadState.FAILED -> failed++
                DownloadState.PAUSED, DownloadState.CANCELLED -> Unit
            }
        }
        return DownloadStorageStats(
            totalDownloadedBytes = total,
            availableDeviceBytes = availableDeviceBytes.coerceAtLeast(0L),
            completedCount = completed,
            queuedCount = queued,
            activeCount = active,
            failedCount = failed
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            else -> String.format(Locale.US, "%.0f KB", bytes / kb)
        }
    }
}
