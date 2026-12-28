package com.jeiziproductions.yipyip.otaku.core.downloads

import android.content.Context
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-first SharedPreferences store for offline episode download queue, metadata,
 * and download settings. Separate from library/history/stats so deleting downloads
 * never affects user viewing records.
 */
class DownloadStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<DownloadPreferences> = _preferences.asStateFlow()

    private val _records = MutableStateFlow(loadRecords())
    val records: StateFlow<List<DownloadRecord>> = _records.asStateFlow()

    init {
        resetStuckActiveStates()
    }

    fun updatePreferences(updated: DownloadPreferences) {
        val clamped = updated.copy(
            parallelDownloads = updated.parallelDownloads.coerceIn(
                DownloadPreferences.MIN_PARALLEL_DOWNLOADS,
                DownloadPreferences.MAX_PARALLEL_DOWNLOADS
            )
        )
        _preferences.value = clamped
        val obj = JSONObject().apply {
            put("storageLocation", clamped.storageLocation.name)
            put("wifiOnly", clamped.wifiOnly)
            put("parallelDownloads", clamped.parallelDownloads)
            clamped.customTreeUri?.let { put("customTreeUri", it) }
        }
        prefs.edit().putString(KEY_PREFS, obj.toString()).apply()
    }

    fun upsert(record: DownloadRecord) {
        val current = _records.value
        val idx = current.indexOfFirst { it.downloadId == record.downloadId }
        val next = if (idx >= 0) {
            current.toMutableList().apply { set(idx, record) }
        } else {
            listOf(record) + current
        }
        _records.value = next
        persistRecords(next)
    }

    fun update(downloadId: String, transform: (DownloadRecord) -> DownloadRecord) {
        val current = _records.value
        var changed = false
        val next = current.map { r ->
            if (r.downloadId == downloadId) {
                changed = true
                transform(r)
            } else r
        }
        if (changed) {
            _records.value = next
            persistRecords(next)
        }
    }

    fun remove(downloadId: String) {
        val next = _records.value.filterNot { it.downloadId == downloadId }
        _records.value = next
        persistRecords(next)
    }

    fun findById(downloadId: String): DownloadRecord? =
        _records.value.firstOrNull { it.downloadId == downloadId }

    fun findEquivalent(canonicalEpisodeKey: String, dubStatus: String?): DownloadRecord? {
        val targetKey = DownloadLogic.canonicalDownloadKey(canonicalEpisodeKey, dubStatus)
        return _records.value.firstOrNull {
            DownloadLogic.canonicalDownloadKey(it.canonicalEpisodeKey, it.dubStatus) == targetKey &&
                it.state != DownloadState.CANCELLED
        }
    }

    /**
     * Returns any active/pending download occupying this canonical episode slot, regardless
     * of quality, server, source, format, or Subbed/Dubbed variant.
     */
    fun findActiveForEpisode(canonicalEpisodeKey: String): DownloadRecord? {
        return _records.value.firstOrNull {
            it.canonicalEpisodeKey == canonicalEpisodeKey &&
                (it.state == DownloadState.QUEUED ||
                    it.state == DownloadState.PREPARING ||
                    it.state == DownloadState.DOWNLOADING ||
                    it.state == DownloadState.PAUSED)
        }
    }

    fun findCompletedForEpisode(canonicalEpisodeKey: String, dubStatus: String?): DownloadRecord? {
        val targetKey = DownloadLogic.canonicalDownloadKey(canonicalEpisodeKey, dubStatus)
        return _records.value.firstOrNull {
            it.state == DownloadState.COMPLETED &&
                !it.isFileMissing &&
                DownloadLogic.canonicalDownloadKey(it.canonicalEpisodeKey, it.dubStatus) == targetKey
        }
    }

    /** Moves downloads stuck in PREPARING/DOWNLOADING from a prior process kill into PAUSED. */
    private fun resetStuckActiveStates() {
        val current = _records.value
        var changed = false
        val next = current.map { r ->
            if (r.state == DownloadState.PREPARING || r.state == DownloadState.DOWNLOADING) {
                changed = true
                r.copy(state = DownloadState.PAUSED, updatedAtMs = System.currentTimeMillis())
            } else r
        }
        if (changed) {
            _records.value = next
            persistRecords(next)
        }
    }

    private fun loadPreferences(): DownloadPreferences {
        val raw = prefs.getString(KEY_PREFS, null) ?: return DownloadPreferences()
        return runCatching {
            val o = JSONObject(raw)
            DownloadPreferences(
                storageLocation = DownloadStorageLocation.fromNameOrDefault(o.optString("storageLocation")),
                wifiOnly = o.optBoolean("wifiOnly", false),
                parallelDownloads = o.optInt("parallelDownloads", DownloadPreferences.DEFAULT_PARALLEL_DOWNLOADS)
                    .coerceIn(
                        DownloadPreferences.MIN_PARALLEL_DOWNLOADS,
                        DownloadPreferences.MAX_PARALLEL_DOWNLOADS
                    ),
                customTreeUri = o.optString("customTreeUri").takeIf { it.isNotBlank() }
            )
        }.getOrDefault(DownloadPreferences())
    }

    private fun loadRecords(): List<DownloadRecord> {
        val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("downloadId")
                    val streamUrl = o.optString("streamUrl")
                    if (id.isBlank() || streamUrl.isBlank()) continue
                    val headersObj = o.optJSONObject("headers")
                    val headersMap = buildMap {
                        headersObj?.keys()?.forEach { k ->
                            put(k, headersObj.optString(k))
                        }
                    }
                    add(
                        DownloadRecord(
                            downloadId = id,
                            canonicalAnimeKey = o.optString("canonicalAnimeKey"),
                            canonicalEpisodeKey = o.optString("canonicalEpisodeKey"),
                            anilistId = if (o.has("anilistId") && !o.isNull("anilistId")) o.optInt("anilistId").takeIf { it > 0 } else null,
                            animeId = o.optString("animeId"),
                            animeTitle = o.optString("animeTitle").ifBlank { "Untitled" },
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            sourceId = o.optString("sourceId"),
                            sourceName = o.optString("sourceName"),
                            episodeId = o.optString("episodeId"),
                            episodeUrl = o.optString("episodeUrl"),
                            episodeName = o.optString("episodeName").ifBlank { "Episode" },
                            episodeNumber = if (o.has("episodeNumber") && !o.isNull("episodeNumber")) o.optDouble("episodeNumber").toFloat() else null,
                            season = if (o.has("season") && !o.isNull("season")) o.optInt("season").takeIf { it > 0 } else null,
                            dubStatus = o.optString("dubStatus").takeIf { it.isNotBlank() },
                            streamUrl = streamUrl,
                            streamType = StreamType.entries.firstOrNull { it.name == o.optString("streamType") } ?: StreamType.UNKNOWN,
                            format = DownloadFormat.fromNameOrDefault(o.optString("format")),
                            quality = o.optString("quality").ifBlank { "Auto" },
                            headers = headersMap,
                            subtitleUrl = o.optString("subtitleUrl").takeIf { it.isNotBlank() },
                            subtitleLanguage = o.optString("subtitleLanguage").takeIf { it.isNotBlank() },
                            localSubtitleUri = o.optString("localSubtitleUri").takeIf { it.isNotBlank() },
                            storageLocation = DownloadStorageLocation.fromNameOrDefault(o.optString("storageLocation")),
                            localUri = o.optString("localUri").takeIf { it.isNotBlank() },
                            relativePath = o.optString("relativePath").takeIf { it.isNotBlank() },
                            mimeType = o.optString("mimeType").ifBlank { "video/mp4" },
                            state = DownloadState.fromNameOrDefault(o.optString("state")),
                            bytesDownloaded = o.optLong("bytesDownloaded", 0L),
                            totalBytes = o.optLong("totalBytes", -1L),
                            reportedPercent = o.optDouble("reportedPercent", -1.0).toFloat(),
                            speedBytesPerSec = 0L,
                            errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                            createdAtMs = o.optLong("createdAtMs", 0L),
                            updatedAtMs = o.optLong("updatedAtMs", 0L),
                            completedAtMs = if (o.has("completedAtMs") && !o.isNull("completedAtMs")) o.optLong("completedAtMs") else null,
                            isFileMissing = o.optBoolean("isFileMissing", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistRecords(list: List<DownloadRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("downloadId", r.downloadId)
                    put("canonicalAnimeKey", r.canonicalAnimeKey)
                    put("canonicalEpisodeKey", r.canonicalEpisodeKey)
                    r.anilistId?.let { put("anilistId", it) }
                    put("animeId", r.animeId)
                    put("animeTitle", r.animeTitle)
                    r.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    put("sourceId", r.sourceId)
                    put("sourceName", r.sourceName)
                    put("episodeId", r.episodeId)
                    put("episodeUrl", r.episodeUrl)
                    put("episodeName", r.episodeName)
                    r.episodeNumber?.let { put("episodeNumber", it.toDouble()) }
                    r.season?.let { put("season", it) }
                    r.dubStatus?.let { put("dubStatus", it) }
                    put("streamUrl", r.streamUrl)
                    put("streamType", r.streamType.name)
                    put("format", r.format.name)
                    put("quality", r.quality)
                    if (r.headers.isNotEmpty()) {
                        put("headers", JSONObject().apply { r.headers.forEach { (k, v) -> put(k, v) } })
                    }
                    r.subtitleUrl?.let { put("subtitleUrl", it) }
                    r.subtitleLanguage?.let { put("subtitleLanguage", it) }
                    r.localSubtitleUri?.let { put("localSubtitleUri", it) }
                    put("storageLocation", r.storageLocation.name)
                    r.localUri?.let { put("localUri", it) }
                    r.relativePath?.let { put("relativePath", it) }
                    put("mimeType", r.mimeType)
                    put("state", r.state.name)
                    put("bytesDownloaded", r.bytesDownloaded)
                    put("totalBytes", r.totalBytes)
                    put("reportedPercent", r.reportedPercent.toDouble())
                    r.errorMessage?.let { put("errorMessage", it) }
                    put("createdAtMs", r.createdAtMs)
                    put("updatedAtMs", r.updatedAtMs)
                    r.completedAtMs?.let { put("completedAtMs", it) }
                    put("isFileMissing", r.isFileMissing)
                }
            )
        }
        prefs.edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_downloads_prefs"
        private const val KEY_PREFS = "download_preferences"
        private const val KEY_RECORDS = "download_records"
    }
}
