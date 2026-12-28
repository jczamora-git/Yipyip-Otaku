package com.jeiziproductions.yipyip.otaku.core.downloads

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

/**
 * App-scoped background download manager (v1.3.0 Phases 4–5).
 *
 * - Progressive streams (MP4/WebM/MKV): OkHttp downloader with safe HTTP `Range` resume
 *   (restarts cleanly if server returns 200 instead of 206), saved via [DownloadStorageManager].
 * - Adaptive streams (HLS/DASH): Media3 offline [DefaultDownloaderFactory] into app-managed
 *   [SimpleCache] (never renamed to `.mp4`).
 * - Honors `parallelDownloads` (default 2) and `wifiOnly`.
 * - Posts safe Android progress notifications when `POST_NOTIFICATIONS` is granted.
 */
@OptIn(UnstableApi::class)
class OtakuDownloadManager(
    context: Context,
    private val okHttpClient: OkHttpClient,
    val store: DownloadStore,
    val storage: DownloadStorageManager
) {
    private val appContext = context.applicationContext ?: context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeAdaptiveDownloaders = ConcurrentHashMap<String, Downloader>()
    private val directExecutor = Executor { runnable -> runnable.run() }
    private val enqueueLock = Any()
    // Short-lived in-memory compatibility evidence (never permanently blacklists providers).
    private val sessionServerSuccessCounts = ConcurrentHashMap<String, Int>()
    private val sessionFailedUrls = ConcurrentHashMap<String, Long>()
    private val fallbackCandidatesByDownloadId = ConcurrentHashMap<String, MutableList<StreamCandidate>>()
    private val triedUrlsByDownloadId = ConcurrentHashMap<String, MutableSet<String>>()

    fun getServerSuccessCounts(): Map<String, Int> = HashMap(sessionServerSuccessCounts)

    fun getActiveFailedUrls(): Set<String> {
        val now = System.currentTimeMillis()
        sessionFailedUrls.entries.removeIf { now - it.value > FAILED_URL_TTL_MS }
        return HashSet(sessionFailedUrls.keys)
    }

    private fun compatKeyForRecord(record: DownloadRecord): String {
        val kind = if (record.format.isAdaptive) "adaptive" else "progressive"
        val host = runCatching { java.net.URI(record.streamUrl).host?.lowercase()?.removePrefix("www.") }.getOrNull() ?: "server"
        return "${record.sourceId}|$host|$kind"
    }

    private fun recordServerSuccess(record: DownloadRecord) {
        val key = compatKeyForRecord(record)
        sessionServerSuccessCounts.compute(key) { _, prev -> (prev ?: 0) + 1 }
        sessionFailedUrls.remove(record.streamUrl)
    }

    private fun recordServerFailure(url: String) {
        sessionFailedUrls[url] = System.currentTimeMillis()
    }

    // In-memory session CookieJar so legitimate Set-Cookie headers across redirects are preserved
    // within download requests without accessing external apps or bypassing server protections.
    private val sessionCookieStore = ConcurrentHashMap<String, MutableList<okhttp3.Cookie>>()
    private val sessionCookieJar = object : okhttp3.CookieJar {
        override fun saveFromResponse(url: okhttp3.HttpUrl, cookies: List<okhttp3.Cookie>) {
            if (cookies.isEmpty()) return
            val existing = sessionCookieStore.getOrPut(url.host) { mutableListOf() }
            synchronized(existing) {
                cookies.forEach { incoming ->
                    existing.removeAll { it.name == incoming.name && it.path == incoming.path }
                    existing.add(incoming)
                }
            }
        }

        override fun loadForRequest(url: okhttp3.HttpUrl): List<okhttp3.Cookie> {
            val now = System.currentTimeMillis()
            val list = sessionCookieStore[url.host] ?: return emptyList()
            return synchronized(list) {
                list.removeAll { it.expiresAt < now }
                list.filter { it.matches(url) }
            }
        }
    }

    // Dedicated OkHttpClient with download-appropriate timeouts & session cookie handling.
    private val downloadHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .cookieJar(sessionCookieJar)
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    sealed interface EnqueueResult {
        data class Enqueued(val record: DownloadRecord) : EnqueueResult
        data class AlreadyActive(val existing: DownloadRecord) : EnqueueResult
        data class AlreadyCompleted(val existing: DownloadRecord) : EnqueueResult
        data class Unsupported(val message: String) : EnqueueResult
    }

    val records: StateFlow<List<DownloadRecord>> = store.records
    val preferences: StateFlow<DownloadPreferences> = store.preferences

    private val offlineCacheDir: File by lazy {
        File(appContext.noBackupFilesDir, "otaku_offline_media").apply { mkdirs() }
    }

    private val offlineDatabaseProvider: StandaloneDatabaseProvider by lazy {
        StandaloneDatabaseProvider(appContext)
    }

    private val offlineCache: SimpleCache by lazy {
        SimpleCache(offlineCacheDir, NoOpCacheEvictor(), offlineDatabaseProvider)
    }

    private val offlineSubsDir: File by lazy {
        File(appContext.noBackupFilesDir, "otaku_offline_subs").apply { mkdirs() }
    }

    init {
        ensureNotificationChannel()
        scope.launch { reconcileMissingFiles() }
    }

    /**
     * Returns a strict no-network read-only Media3 [CacheDataSource.Factory] for completed
     * offline HLS/DASH downloads stored inside [offlineCache].
     *
     * Unlike an OkHttp upstream, missing segments immediately fail with [java.io.IOException]
     * instead of silently falling back to the internet or buffering endlessly.
     */
    fun createOfflineReadOnlyDataSourceFactory(@Suppress("UNUSED_PARAMETER") headers: Map<String, String> = emptyMap()): DataSource.Factory {
        val strictOfflineFailUpstream = DataSource.Factory {
            object : DataSource {
                override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) = Unit
                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    throw java.io.IOException("Offline media segment missing from cache. Repair or redownload this episode.")
                }
                override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                    throw java.io.IOException("Offline media segment missing from cache.")
                override fun getUri(): Uri? = null
                override fun close() = Unit
            }
        }
        return CacheDataSource.Factory()
            .setCache(offlineCache)
            .setUpstreamDataSourceFactory(strictOfflineFailUpstream)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)
    }

    fun enqueueChecked(
        canonicalAnimeKey: String,
        canonicalEpisodeKey: String,
        anilistId: Int?,
        anime: AnimeSummary,
        sourceName: String,
        episode: AnimeEpisode,
        stream: StreamCandidate,
        subtitleTrack: SubtitleTrack? = null,
        fallbackCandidates: List<StreamCandidate> = emptyList()
    ): EnqueueResult = synchronized(enqueueLock) {
        val format = DownloadLogic.detectFormat(stream)
            ?: return@synchronized EnqueueResult.Unsupported("This stream format isn't supported for offline download.")

        // 1. Atomic check: only ONE active/pending download job per canonical episode at a time,
        //    regardless of quality, server, source, format, or Subbed/Dubbed variant.
        val active = store.findActiveForEpisode(canonicalEpisodeKey)
        if (active != null) {
            return@synchronized EnqueueResult.AlreadyActive(active)
        }

        // 2. Variant-aware check for already-completed downloads (preserve distinct Sub/Dub completed files).
        val existingCompleted = store.findCompletedForEpisode(canonicalEpisodeKey, episode.dubStatus)
        if (existingCompleted != null) {
            return@synchronized EnqueueResult.AlreadyCompleted(existingCompleted)
        }

        // 3. Replace FAILED or CANCELLED record safely (never block user from picking another download).
        val existing = store.findEquivalent(canonicalEpisodeKey, episode.dubStatus)
        if (existing != null && existing.state == DownloadState.FAILED) {
            activeAdaptiveDownloaders.remove(existing.downloadId)?.cancel()
            activeJobs.remove(existing.downloadId)?.cancel()
            if (!existing.format.isAdaptive && !existing.localUri.isNullOrBlank()) {
                storage.deleteFile(existing)
            }
        }

        val prefs = store.preferences.value
        val (mimeType, ext) = DownloadLogic.guessMimeTypeAndExt(stream.url, format)
        val now = System.currentTimeMillis()
        val id = existing?.downloadId ?: "dl_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val record = DownloadRecord(
            downloadId = id,
            canonicalAnimeKey = canonicalAnimeKey,
            canonicalEpisodeKey = canonicalEpisodeKey,
            anilistId = anilistId,
            animeId = anime.id,
            animeTitle = anime.title,
            thumbnailUrl = anime.thumbnailUrl,
            sourceId = anime.sourceId,
            sourceName = sourceName,
            episodeId = episode.id,
            episodeUrl = episode.url,
            episodeName = episode.name,
            episodeNumber = episode.episodeNumber,
            season = episode.season,
            dubStatus = episode.dubStatus,
            streamUrl = stream.url,
            streamType = stream.streamType,
            format = format,
            quality = stream.quality.ifBlank { "Auto" },
            headers = stream.headers,
            subtitleUrl = subtitleTrack?.url,
            subtitleLanguage = subtitleTrack?.language,
            storageLocation = if (format.isAdaptive) DownloadStorageLocation.APP_STORAGE else prefs.storageLocation,
            localUri = if (format.isAdaptive) stream.url else null,
            relativePath = if (format.isAdaptive) {
                "offline_cache/${DownloadLogic.sanitizeFileName(anime.title)}"
            } else {
                "${DownloadLogic.buildPublicRelativeDir(prefs.storageLocation, anime.title)}/" +
                    DownloadLogic.buildEpisodeFileName(episode.episodeNumber, episode.name, episode.dubStatus, ext)
            },
            mimeType = mimeType,
            state = DownloadState.QUEUED,
            bytesDownloaded = 0L,
            totalBytes = -1L,
            reportedPercent = -1f,
            speedBytesPerSec = 0L,
            errorMessage = null,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
            completedAtMs = null,
            isFileMissing = false
        )
        store.upsert(record)
        // Store distinct same-quality fallback candidates for bounded automatic server switching.
        val distinctFallbacks = fallbackCandidates
            .filter { it.url != stream.url && DownloadLogic.detectFormat(it) != null }
            .distinctBy { it.url }
            .toMutableList()
        if (distinctFallbacks.isNotEmpty()) {
            fallbackCandidatesByDownloadId[record.downloadId] = distinctFallbacks
        } else {
            fallbackCandidatesByDownloadId.remove(record.downloadId)
        }
        triedUrlsByDownloadId[record.downloadId] = mutableSetOf(stream.url)
        pumpQueue()
        EnqueueResult.Enqueued(record)
    }

    fun enqueue(
        canonicalAnimeKey: String,
        canonicalEpisodeKey: String,
        anilistId: Int?,
        anime: AnimeSummary,
        sourceName: String,
        episode: AnimeEpisode,
        stream: StreamCandidate,
        subtitleTrack: SubtitleTrack? = null
    ): DownloadRecord? {
        return when (val res = enqueueChecked(canonicalAnimeKey, canonicalEpisodeKey, anilistId, anime, sourceName, episode, stream, subtitleTrack)) {
            is EnqueueResult.Enqueued -> res.record
            is EnqueueResult.AlreadyActive -> res.existing
            is EnqueueResult.AlreadyCompleted -> res.existing
            is EnqueueResult.Unsupported -> null
        }
    }

    fun pause(downloadId: String) {
        activeAdaptiveDownloaders.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        store.update(downloadId) { r ->
            if (r.state == DownloadState.QUEUED || r.state == DownloadState.PREPARING || r.state == DownloadState.DOWNLOADING) {
                r.copy(state = DownloadState.PAUSED, updatedAtMs = System.currentTimeMillis())
            } else r
        }
        dismissNotification(downloadId)
        pumpQueue()
    }

    fun resume(downloadId: String) {
        val record = store.findById(downloadId) ?: return
        if (record.state == DownloadState.PAUSED || record.state == DownloadState.FAILED) {
            store.update(downloadId) { r ->
                r.copy(state = DownloadState.QUEUED, errorMessage = null, updatedAtMs = System.currentTimeMillis())
            }
            pumpQueue()
        }
    }

    fun retry(downloadId: String) = resume(downloadId)

    fun cancel(downloadId: String) {
        activeAdaptiveDownloaders.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        val record = store.findById(downloadId)
        if (record != null && !record.format.isAdaptive) {
            storage.deleteFile(record)
        }
        store.update(downloadId) { r ->
            r.copy(
                state = DownloadState.CANCELLED,
                bytesDownloaded = 0L,
                updatedAtMs = System.currentTimeMillis()
            )
        }
        dismissNotification(downloadId)
        pumpQueue()
    }

    fun delete(downloadId: String) {
        activeAdaptiveDownloaders.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        val record = store.findById(downloadId)
        if (record != null) {
            if (record.format.isAdaptive) {
                runCatching { offlineCache.removeResource(record.streamUrl) }
            } else {
                storage.deleteFile(record)
            }
            record.localSubtitleUri?.let { subUri ->
                runCatching {
                    val f = Uri.parse(subUri).path?.let(::File)
                    if (f != null && f.exists()) f.delete()
                }
            }
        }
        store.remove(downloadId)
        dismissNotification(downloadId)
        pumpQueue()
    }

    fun updatePreferences(updated: DownloadPreferences) {
        store.updatePreferences(updated)
        pumpQueue()
    }

    fun getStats(): DownloadStorageStats {
        return DownloadLogic.computeStats(store.records.value, storage.getAvailableDeviceBytes())
    }

    fun reconcileMissingFiles() {
        val current = store.records.value
        current.filter { it.state == DownloadState.COMPLETED }.forEach { record ->
            val exists = if (record.format.isAdaptive) {
                runCatching {
                    val cached = offlineCache.getCachedBytes(record.streamUrl, 0L, Long.MAX_VALUE)
                    cached > 0L
                }.getOrDefault(false)
            } else {
                storage.validateFileExists(record)
            }
            if (exists == record.isFileMissing) {
                store.update(record.downloadId) { it.copy(isFileMissing = !exists) }
            }
        }
    }

    /**
     * Returns a playable offline [StreamCandidate] when a verified completed download exists
     * for the given canonical episode and version. Never returns partial or missing downloads.
     */
    fun resolvePlayableOfflineCandidate(
        canonicalEpisodeKey: String,
        dubStatus: String?
    ): StreamCandidate? {
        val record = store.findCompletedForEpisode(canonicalEpisodeKey, dubStatus) ?: return null
        val exists = if (record.format.isAdaptive) {
            runCatching { offlineCache.getCachedBytes(record.streamUrl, 0L, Long.MAX_VALUE) > 0L }
                .getOrDefault(false)
        } else {
            storage.validateFileExists(record)
        }
        if (!exists) {
            store.update(record.downloadId) { it.copy(isFileMissing = true) }
            return null
        }
        val playUrl = if (record.format.isAdaptive) {
            record.streamUrl
        } else {
            record.localUri ?: return null
        }
        val resolvedSubUri = record.localSubtitleUri?.takeIf { sub ->
            val f = runCatching { Uri.parse(sub).path?.let(::File) }.getOrNull()
            f != null && f.exists() && f.length() > 0L
        }
        val offlineSubtitles = if (resolvedSubUri != null && !record.subtitleLanguage.isNullOrBlank()) {
            listOf(SubtitleTrack(url = resolvedSubUri, language = record.subtitleLanguage))
        } else {
            emptyList()
        }
        return StreamCandidate(
            url = playUrl,
            streamType = record.streamType,
            quality = "${record.quality} · Offline",
            headers = emptyMap(),
            subtitles = offlineSubtitles
        )
    }

    private fun isNetworkAllowed(wifiOnly: Boolean): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        if (wifiOnly) {
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }
        return true
    }

    private fun pumpQueue() {
        val prefs = store.preferences.value
        val maxParallel = prefs.parallelDownloads.coerceIn(
            DownloadPreferences.MIN_PARALLEL_DOWNLOADS,
            DownloadPreferences.MAX_PARALLEL_DOWNLOADS
        )
        val runningCount = activeJobs.size
        if (runningCount >= maxParallel) return

        val queued = store.records.value
            .filter { it.state == DownloadState.QUEUED && !activeJobs.containsKey(it.downloadId) }
            .sortedBy { it.createdAtMs }

        for (record in queued) {
            if (activeJobs.size >= maxParallel) break
            if (!isNetworkAllowed(prefs.wifiOnly)) {
                store.update(record.downloadId) {
                    it.copy(
                        state = DownloadState.PAUSED,
                        errorMessage = if (prefs.wifiOnly) "Waiting for Wi-Fi connection." else "No internet connection.",
                        updatedAtMs = System.currentTimeMillis()
                    )
                }
                continue
            }
            val job = scope.launch {
                try {
                    runWithAutomaticFallback(record.downloadId)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    markFailed(record.downloadId, friendlyDownloadError(e))
                } finally {
                    activeJobs.remove(record.downloadId)
                    activeAdaptiveDownloaders.remove(record.downloadId)
                    pumpQueue()
                }
            }
            activeJobs[record.downloadId] = job
        }
    }

    private fun runProgressiveDownload(record: DownloadRecord) {
        val available = storage.getAvailableDeviceBytes()
        if (!DownloadLogic.hasEnoughStorage(available, record.totalBytes)) {
            markFailed(record.downloadId, "Not enough free storage space.")
            return
        }

        store.update(record.downloadId) {
            it.copy(state = DownloadState.PREPARING, errorMessage = null, updatedAtMs = System.currentTimeMillis())
        }
        postNotification(record, progressPercent = null, statusText = "Preparing…")

        val (_, ext) = DownloadLogic.guessMimeTypeAndExt(record.streamUrl, record.format)
        val fileName = DownloadLogic.buildEpisodeFileName(record.episodeNumber, record.episodeName, record.dubStatus, ext)
        val existingUri = record.localUri?.takeIf { record.bytesDownloaded > 0L }
        val resumeOffset = if (existingUri != null && record.bytesDownloaded > 0L) record.bytesDownloaded else 0L

        val reqBuilder = Request.Builder().url(record.streamUrl)
        var hasUserAgent = false
        record.headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                reqBuilder.header(k, v)
                if (k.equals("User-Agent", ignoreCase = true)) hasUserAgent = true
            }
        }
        if (!hasUserAgent) {
            reqBuilder.header("User-Agent", "Yipyip-Otaku/1.3.0 (Android)")
        }
        if (resumeOffset > 0L) {
            reqBuilder.header("Range", "bytes=$resumeOffset-")
        }

        // Validate HTTP response BEFORE creating a new output file or MediaStore pending entry.
        downloadHttpClient.newCall(reqBuilder.build()).execute().use { response ->
            val contentType = response.header("Content-Type")
            val contentRange = response.header("Content-Range")
            val contentLength = response.body.contentLength()
            android.util.Log.i(
                DIAG_TAG,
                "progressive resp id=${record.downloadId} src=${record.sourceName} q=${record.quality} " +
                    "fmt=${record.format} code=${response.code} " +
                    "type=${contentType?.substringBefore(';') ?: "none"} len=$contentLength resumed=${resumeOffset > 0L}"
            )

            if (!response.isSuccessful && response.code != 206) {
                val (msg, cat) = DownloadHttpValidation.classifyHttpStatusError(response.code)
                android.util.Log.w(DIAG_TAG, "progressive fail id=${record.downloadId} cat=$cat")
                markFailed(record.downloadId, msg)
                return
            }

            when (val typeCheck = DownloadHttpValidation.validateContentType(contentType)) {
                is MediaResponseValidation.Invalid -> {
                    android.util.Log.w(DIAG_TAG, "progressive fail id=${record.downloadId} cat=${typeCheck.category}")
                    markFailed(record.downloadId, typeCheck.userMessage)
                    return
                }
                MediaResponseValidation.Valid -> Unit
            }

            // Safely decide append vs clean restart using validated Content-Range.
            val append = DownloadHttpValidation.canSafelyAppendResume(response.code, contentRange, resumeOffset)
            val target = if (append && existingUri != null) {
                val uri = Uri.parse(existingUri)
                val rawFile = if (uri.scheme == "file") uri.path?.let(::File) else null
                DownloadOutputTarget(
                    uri = uri,
                    relativePath = record.relativePath ?: fileName,
                    isMediaStorePending = uri.scheme == "content" && record.storageLocation != DownloadStorageLocation.CUSTOM_FOLDER,
                    rawFile = rawFile
                )
            } else {
                // Clean up stale partial file if server ignored Range or returned a mismatched Content-Range.
                if (existingUri != null) {
                    storage.deleteFile(record)
                }
                storage.createOutputTarget(
                    location = record.storageLocation,
                    animeTitle = record.animeTitle,
                    fileName = fileName,
                    mimeType = record.mimeType,
                    customTreeUri = store.preferences.value.customTreeUri
                )
            }

            store.update(record.downloadId) {
                it.copy(
                    localUri = target.uri.toString(),
                    relativePath = target.relativePath,
                    updatedAtMs = System.currentTimeMillis()
                )
            }

            var downloaded = if (append) resumeOffset else 0L
            val rangeTotal = DownloadHttpValidation.parseContentRangeTotal(contentRange)
            val totalBytes = when {
                append && rangeTotal > 0L -> rangeTotal
                contentLength > 0L -> if (append) resumeOffset + contentLength else contentLength
                else -> record.totalBytes
            }

            store.update(record.downloadId) {
                it.copy(
                    state = DownloadState.DOWNLOADING,
                    bytesDownloaded = downloaded,
                    totalBytes = totalBytes,
                    updatedAtMs = System.currentTimeMillis()
                )
            }

            val out = storage.openOutputStream(target, append = append) ?: run {
                storage.cleanupPartialTarget(target)
                android.util.Log.w(DIAG_TAG, "progressive fail id=${record.downloadId} cat=storage_open_failed")
                markFailed(record.downloadId, "Unable to write download file.")
                return
            }

            var lastReportMs = System.currentTimeMillis()
            var lastReportBytes = downloaded
            out.use { output ->
                response.body.byteStream().use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastReportMs
                        if (elapsedMs >= 350L) {
                            val speed = ((downloaded - lastReportBytes) * 1000L) / elapsedMs.coerceAtLeast(1L)
                            val pctFloat = if (totalBytes > 0L) ((downloaded.toFloat() / totalBytes.toFloat()) * 100f).coerceIn(0f, 99f) else -1f
                            lastReportMs = now
                            lastReportBytes = downloaded
                            store.update(record.downloadId) {
                                it.copy(
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalBytes,
                                    reportedPercent = pctFloat,
                                    speedBytesPerSec = speed.coerceAtLeast(0L),
                                    updatedAtMs = now
                                )
                            }
                            val pct = if (pctFloat >= 0f) pctFloat.toInt() else null
                            postNotification(record, pct, "${DownloadLogic.formatBytes(downloaded)}${if (totalBytes > 0L) " / ${DownloadLogic.formatBytes(totalBytes)}" else ""}")
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < MIN_VALID_VIDEO_BYTES || (totalBytes > 0L && downloaded < totalBytes)) {
                android.util.Log.w(DIAG_TAG, "progressive incomplete id=${record.downloadId} written=$downloaded expected=$totalBytes")
                if (downloaded < MIN_VALID_VIDEO_BYTES) {
                    storage.cleanupPartialTarget(target)
                    markFailed(record.downloadId, "Download returned incomplete media data. Try another server or source.")
                } else {
                    store.update(record.downloadId) {
                        it.copy(
                            state = DownloadState.PAUSED,
                            bytesDownloaded = downloaded,
                            totalBytes = totalBytes,
                            speedBytesPerSec = 0L,
                            updatedAtMs = System.currentTimeMillis(),
                            errorMessage = "Download interrupted — tap Resume to finish."
                        )
                    }
                }
                return
            }

            storage.finalizeOutputTarget(target, record.mimeType)
            val localSubUri = downloadSubtitleLocally(record)
            val now = System.currentTimeMillis()
            android.util.Log.i(DIAG_TAG, "progressive complete id=${record.downloadId} bytes=$downloaded hasSub=${localSubUri != null}")
            store.update(record.downloadId) {
                it.copy(
                    state = DownloadState.COMPLETED,
                    bytesDownloaded = downloaded,
                    totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                    reportedPercent = 100f,
                    speedBytesPerSec = 0L,
                    localSubtitleUri = localSubUri ?: it.localSubtitleUri,
                    completedAtMs = now,
                    updatedAtMs = now,
                    isFileMissing = false,
                    errorMessage = null
                )
            }
            postCompleteNotification(record, "Download complete")
        }
    }

    private fun runAdaptiveDownload(record: DownloadRecord) {
        val available = storage.getAvailableDeviceBytes()
        if (!DownloadLogic.hasEnoughStorage(available, -1L)) {
            markFailed(record.downloadId, "Not enough free storage space.")
            return
        }

        store.update(record.downloadId) {
            it.copy(state = DownloadState.PREPARING, errorMessage = null, updatedAtMs = System.currentTimeMillis())
        }
        postNotification(record, progressPercent = null, statusText = "Preparing offline stream…")

        val upstreamFactory = OkHttpDataSource.Factory(downloadHttpClient).apply {
            if (record.headers.isNotEmpty()) setDefaultRequestProperties(record.headers)
        }
        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(offlineCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
        val downloaderFactory = DefaultDownloaderFactory(cacheDataSourceFactory, directExecutor)
        val downloadRequest = DownloadRequest.Builder(record.downloadId, Uri.parse(record.streamUrl)).build()
        val downloader = downloaderFactory.createDownloader(downloadRequest)
        activeAdaptiveDownloaders[record.downloadId] = downloader

        store.update(record.downloadId) {
            it.copy(state = DownloadState.DOWNLOADING, updatedAtMs = System.currentTimeMillis())
        }

        var lastReportMs = System.currentTimeMillis()
        var lastReportedBytes = record.bytesDownloaded.coerceAtLeast(0L)
        var lastSpeedSampleBytes = lastReportedBytes
        var lastReportedContentLength = record.totalBytes
        var lastReportedPercent = record.reportedPercent

        downloader.download { contentLength, bytesDownloaded, percentDownloaded ->
            if (bytesDownloaded > lastReportedBytes) lastReportedBytes = bytesDownloaded
            if (contentLength > 0L) lastReportedContentLength = contentLength
            if (percentDownloaded in 0f..100f) lastReportedPercent = percentDownloaded

            val now = System.currentTimeMillis()
            val elapsedMs = now - lastReportMs
            if (elapsedMs >= 400L) {
                val speed = ((lastReportedBytes - lastSpeedSampleBytes) * 1000L) / elapsedMs.coerceAtLeast(1L)
                lastReportMs = now
                lastSpeedSampleBytes = lastReportedBytes
                store.update(record.downloadId) {
                    it.copy(
                        bytesDownloaded = lastReportedBytes,
                        totalBytes = if (lastReportedContentLength > 0L) lastReportedContentLength else it.totalBytes,
                        reportedPercent = lastReportedPercent,
                        speedBytesPerSec = speed.coerceAtLeast(0L),
                        updatedAtMs = now
                    )
                }
                val pct = if (lastReportedPercent in 0f..100f) lastReportedPercent.toInt().coerceIn(0, 99) else null
                val pctPrefix = if (pct != null) "$pct% · " else ""
                postNotification(record, pct, "$pctPrefix${DownloadLogic.formatBytes(lastReportedBytes)}")
            }
        }

        // Download actual subtitle resource locally so offline playback never needs internet.
        val localSubUri = downloadSubtitleLocally(record)

        // IMPORTANT: Do NOT overwrite total downloaded bytes with offlineCache.getCachedBytes(record.streamUrl),
        // because for HLS/DASH that returns ONLY the manifest playlist size (~46 KB), not the ~500 MB segments!
        val manifestBytes = runCatching {
            offlineCache.getCachedBytes(record.streamUrl, 0L, Long.MAX_VALUE)
        }.getOrDefault(0L)
        val finalBytes = maxOf(
            lastReportedBytes,
            lastReportedContentLength.coerceAtLeast(0L),
            manifestBytes
        )
        // Guard against false COMPLETED entries containing only a tiny manifest (e.g. 1 KB - 46 KB).
        val meetsSizeSanity = finalBytes >= MIN_VALID_VIDEO_BYTES
        val isComplete = meetsSizeSanity && (
            lastReportedPercent >= 99.5f ||
                (lastReportedContentLength > 0L && lastReportedBytes >= lastReportedContentLength)
            )

        val now = System.currentTimeMillis()
        when {
            isComplete -> {
                store.update(record.downloadId) {
                    it.copy(
                        state = DownloadState.COMPLETED,
                        bytesDownloaded = finalBytes,
                        totalBytes = finalBytes,
                        reportedPercent = 100f,
                        speedBytesPerSec = 0L,
                        localSubtitleUri = localSubUri ?: it.localSubtitleUri,
                        completedAtMs = now,
                        updatedAtMs = now,
                        isFileMissing = false,
                        errorMessage = null
                    )
                }
                postCompleteNotification(record, "Offline stream ready")
            }
            !meetsSizeSanity -> {
                store.update(record.downloadId) {
                    it.copy(
                        state = DownloadState.FAILED,
                        bytesDownloaded = finalBytes,
                        totalBytes = if (lastReportedContentLength > 0L) lastReportedContentLength else -1L,
                        reportedPercent = -1f,
                        speedBytesPerSec = 0L,
                        localSubtitleUri = localSubUri ?: it.localSubtitleUri,
                        updatedAtMs = now,
                        errorMessage = "Download returned incomplete media data. Try another server or source."
                    )
                }
                postCompleteNotification(record, "Download incomplete")
            }
            else -> {
                store.update(record.downloadId) {
                    it.copy(
                        state = DownloadState.PAUSED,
                        bytesDownloaded = finalBytes,
                        totalBytes = if (lastReportedContentLength > 0L) lastReportedContentLength else finalBytes,
                        reportedPercent = lastReportedPercent,
                        speedBytesPerSec = 0L,
                        localSubtitleUri = localSubUri ?: it.localSubtitleUri,
                        updatedAtMs = now,
                        errorMessage = "Download incomplete — tap Resume to finish."
                    )
                }
                postCompleteNotification(record, "Download paused (incomplete)")
            }
        }
    }

    private suspend fun runWithTransientRetry(downloadId: String, block: () -> Unit) {
        var attempt = 0
        while (true) {
            try {
                block()
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val isTransient = e is java.net.SocketTimeoutException || e is java.io.InterruptedIOException
                if (isTransient && attempt < MAX_TRANSIENT_RETRIES) {
                    attempt++
                    val backoffMs = 1500L * attempt
                    store.update(downloadId) {
                        it.copy(
                            state = DownloadState.PREPARING,
                            speedBytesPerSec = 0L,
                            errorMessage = "Connection timed out — retrying ($attempt/$MAX_TRANSIENT_RETRIES)…",
                            updatedAtMs = System.currentTimeMillis()
                        )
                    }
                    kotlinx.coroutines.delay(backoffMs)
                    continue
                }
                throw e
            }
        }
    }

    private fun friendlyDownloadError(e: Exception): String {
        val msg = e.message.orEmpty().lowercase()
        return when {
            e is java.net.SocketTimeoutException || e is java.io.InterruptedIOException || msg.contains("timeout") ->
                "Connection timed out. Tap Retry to resume."
            e is java.net.UnknownHostException || msg.contains("unable to resolve host") ->
                "Check your internet connection and try again."
            msg.contains("enospc") || msg.contains("no space") ->
                "Not enough free storage space."
            msg.contains("403") || msg.contains("forbidden") ->
                "This server doesn't allow downloading this stream. Try another available server or source."
            else -> e.message?.takeIf { it.isNotBlank() && !it.contains("Exception") } ?: "Download couldn't be completed."
        }
    }

    /**
     * Downloads an external subtitle track (`.vtt`/`.srt`) into app-managed offline storage
     * so offline playback never depends on the remote subtitle URL.
     */
    private fun downloadSubtitleLocally(record: DownloadRecord): String? {
        val subUrl = record.subtitleUrl?.takeIf { it.isNotBlank() } ?: return null
        val lower = subUrl.lowercase().substringBefore('?').substringBefore('#')
        val ext = when {
            lower.endsWith(".srt") -> "srt"
            lower.endsWith(".ass") -> "ass"
            lower.endsWith(".ssa") -> "ssa"
            else -> "vtt"
        }
        val outFile = File(offlineSubsDir, "${record.downloadId}.$ext")
        if (outFile.exists() && outFile.length() > 0L) {
            return Uri.fromFile(outFile).toString()
        }
        return runCatching {
            val reqBuilder = Request.Builder().url(subUrl)
            record.headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
            }
            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body.bytes()
                if (bytes.isEmpty()) return@runCatching null
                outFile.writeBytes(bytes)
                Uri.fromFile(outFile).toString()
            }
        }.getOrNull()
    }

    private fun markFailed(downloadId: String, message: String) {
        store.update(downloadId) {
            it.copy(
                state = DownloadState.FAILED,
                errorMessage = message,
                updatedAtMs = System.currentTimeMillis()
            )
        }
        store.findById(downloadId)?.let { postCompleteNotification(it, "Download failed") }
    }

    private fun ensureNotificationChannel() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Downloads",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Offline episode download progress and completion"
        }
        nm.createNotificationChannel(channel)
    }

    private fun postNotification(record: DownloadRecord, progressPercent: Int?, statusText: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = NotificationManagerCompat.from(appContext)
        if (!nm.areNotificationsEnabled()) return
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("${record.animeTitle} · ${record.episodeName}")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progressPercent ?: 0, progressPercent == null)
        try {
            nm.notify(record.downloadId.hashCode(), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and notify; keep download running safely.
        }
    }

    private fun postCompleteNotification(record: DownloadRecord, statusText: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = NotificationManagerCompat.from(appContext)
        if (!nm.areNotificationsEnabled()) return
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("${record.animeTitle} · ${record.episodeName}")
            .setContentText(statusText)
            .setAutoCancel(true)
            .setOngoing(false)
        try {
            nm.notify(record.downloadId.hashCode(), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and notify; ignore cleanly.
        }
    }

    private fun dismissNotification(downloadId: String) {
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(downloadId.hashCode())
        }
    }

    /**
     * Runs a single logical episode download with bounded automatic same-quality server fallback.
     * Never silently downgrades quality and never retries the same failed candidate URL in a loop.
     */
    private suspend fun runWithAutomaticFallback(downloadId: String) {
        while (true) {
            val current = store.findById(downloadId) ?: return
            if (current.state == DownloadState.PAUSED || current.state == DownloadState.CANCELLED) return
            val tried = triedUrlsByDownloadId.getOrPut(downloadId) { mutableSetOf() }
            tried.add(current.streamUrl)

            try {
                if (current.format.isAdaptive) {
                    runWithTransientRetry(downloadId) {
                        runAdaptiveDownload(store.findById(downloadId) ?: current)
                    }
                } else {
                    runWithTransientRetry(downloadId) {
                        runProgressiveDownload(store.findById(downloadId) ?: current)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                markFailed(downloadId, friendlyDownloadError(e))
            }

            val after = store.findById(downloadId) ?: return
            if (after.state == DownloadState.COMPLETED) {
                recordServerSuccess(after)
                fallbackCandidatesByDownloadId.remove(downloadId)
                triedUrlsByDownloadId.remove(downloadId)
                return
            }
            if (after.state != DownloadState.FAILED) {
                // Paused or cancelled — respect user intent without falling back.
                return
            }

            recordServerFailure(after.streamUrl)
            val backups = fallbackCandidatesByDownloadId[downloadId]
            val nextCandidate = backups?.let { list ->
                synchronized(list) {
                    val idx = list.indexOfFirst { it.url !in tried }
                    if (idx >= 0) list.removeAt(idx) else null
                }
            } ?: return // All same-quality candidates exhausted; leave as FAILED.

            val nextFormat = DownloadLogic.detectFormat(nextCandidate) ?: continue
            val (nextMime, nextExt) = DownloadLogic.guessMimeTypeAndExt(nextCandidate.url, nextFormat)
            val prefs = store.preferences.value
            if (!after.format.isAdaptive && !after.localUri.isNullOrBlank()) {
                storage.deleteFile(after)
            }
            android.util.Log.i(DIAG_TAG, "fallback id=$downloadId nextFmt=$nextFormat q=${after.quality}")
            store.update(downloadId) {
                it.copy(
                    streamUrl = nextCandidate.url,
                    streamType = nextCandidate.streamType,
                    format = nextFormat,
                    headers = nextCandidate.headers,
                    storageLocation = if (nextFormat.isAdaptive) DownloadStorageLocation.APP_STORAGE else prefs.storageLocation,
                    localUri = if (nextFormat.isAdaptive) nextCandidate.url else null,
                    relativePath = if (nextFormat.isAdaptive) {
                        "offline_cache/${DownloadLogic.sanitizeFileName(it.animeTitle)}"
                    } else {
                        "${DownloadLogic.buildPublicRelativeDir(prefs.storageLocation, it.animeTitle)}/" +
                            DownloadLogic.buildEpisodeFileName(it.episodeNumber, it.episodeName, it.dubStatus, nextExt)
                    },
                    mimeType = nextMime,
                    state = DownloadState.PREPARING,
                    bytesDownloaded = 0L,
                    totalBytes = -1L,
                    reportedPercent = -1f,
                    speedBytesPerSec = 0L,
                    errorMessage = "Trying another download server…",
                    updatedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "otaku_downloads"
        private const val DIAG_TAG = "OtakuDownload"
        private const val MIN_VALID_VIDEO_BYTES = 1L * 1024L * 1024L // 1 MB sanity floor
        private const val MAX_TRANSIENT_RETRIES = 2
        private const val FAILED_URL_TTL_MS = 15L * 60_000L
    }
}
