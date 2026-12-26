package com.jeiziproductions.yipyip.otaku.ui.player

import android.content.Context
import android.net.Uri
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Track-aware real subtitle timing offset helper compatible with Media3 1.7.1
 * (which does NOT expose `MediaItem.SubtitleConfiguration.Builder.setTimeOffsetUs`).
 *
 * Shifts cue timestamps in external SRT/WebVTT files and writes a cached local file:
 * - Positive offset (+ms): subtitles appear later.
 * - Negative offset (-ms): subtitles appear earlier.
 * - Embedded / HLS in-manifest subtitles are cleanly reported as unsupported.
 */
object SubtitleSyncHelper {

    const val MIN_OFFSET_MS = -10_000L
    const val MAX_OFFSET_MS = 10_000L

    private val rawTextCache = ConcurrentHashMap<String, String>()
    private val TIMESTAMP_REGEX = Regex(
        "(\\d{1,2}:)?(\\d{2}):(\\d{2})([,.])(\\d{3})\\s*-->\\s*(\\d{1,2}:)?(\\d{2}):(\\d{2})([,.])(\\d{3})"
    )

    fun isOffsetSupported(track: SubtitleTrack?): Boolean {
        if (track == null || track.url.isBlank()) return false
        val path = track.url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        return path.endsWith(".srt") || path.endsWith(".vtt") || path.endsWith(".webvtt")
    }

    fun formatOffsetSeconds(offsetMs: Long): String {
        val sec = offsetMs / 1000.0
        val sign = if (offsetMs > 0L) "+" else ""
        return String.format(Locale.US, "%s%.2fs", sign, sec)
    }

    fun describeOffset(offsetMs: Long): String = when {
        offsetMs == 0L -> "Subtitles are in sync (no delay applied)."
        offsetMs > 0L -> "Subtitles appear ${String.format(Locale.US, "%.2f", offsetMs / 1000.0)} seconds later."
        else -> "Subtitles appear ${String.format(Locale.US, "%.2f", -offsetMs / 1000.0)} seconds earlier."
    }

    suspend fun buildOffsetSubtitleUri(
        context: Context,
        okHttpClient: OkHttpClient,
        track: SubtitleTrack,
        headers: Map<String, String>,
        offsetMs: Long
    ): Uri? = withContext(Dispatchers.IO) {
        if (!isOffsetSupported(track)) return@withContext null
        val clamped = offsetMs.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
        if (clamped == 0L) return@withContext Uri.parse(track.url)

        val lowerPath = track.url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
        val isVtt = lowerPath.endsWith(".vtt") || lowerPath.endsWith(".webvtt")
        val ext = if (isVtt) "vtt" else "srt"
        val dir = File(context.cacheDir, "sub_sync").apply { if (!exists()) mkdirs() }
        val hash = sha256Hex(track.url).take(20)
        val outFile = File(dir, "${hash}_${clamped}.$ext")
        if (outFile.exists() && outFile.length() > 0L) {
            return@withContext Uri.fromFile(outFile)
        }

        val raw = rawTextCache[track.url] ?: run {
            val reqBuilder = Request.Builder().url(track.url)
            headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v) }
            runCatching {
                okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
            }.getOrNull() ?: return@withContext null
        }.also { rawTextCache[track.url] = it }

        val shifted = shiftTimestamps(raw, clamped)
        val tmp = File(dir, "${outFile.name}.tmp")
        val ok = runCatching {
            tmp.writeText(shifted, Charsets.UTF_8)
            if (outFile.exists()) outFile.delete()
            if (!tmp.renameTo(outFile)) {
                tmp.copyTo(outFile, overwrite = true)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
        if (ok) Uri.fromFile(outFile) else null
    }

    internal fun shiftTimestamps(content: String, offsetMs: Long): String {
        return TIMESTAMP_REGEX.replace(content) { m ->
            val startH = m.groupValues[1].removeSuffix(":").toLongOrNull() ?: 0L
            val startM = m.groupValues[2].toLong()
            val startS = m.groupValues[3].toLong()
            val startSep = m.groupValues[4]
            val startMs = m.groupValues[5].toLong()

            val endH = m.groupValues[6].removeSuffix(":").toLongOrNull() ?: 0L
            val endM = m.groupValues[7].toLong()
            val endS = m.groupValues[8].toLong()
            val endSep = m.groupValues[9]
            val endMs = m.groupValues[10].toLong()

            val newStart = (toMillis(startH, startM, startS, startMs) + offsetMs).coerceAtLeast(0L)
            val newEnd = (toMillis(endH, endM, endS, endMs) + offsetMs).coerceAtLeast(newStart)

            "${formatTime(newStart, startSep, includeHours = m.groupValues[1].isNotEmpty())} --> " +
                formatTime(newEnd, endSep, includeHours = m.groupValues[6].isNotEmpty())
        }
    }

    private fun toMillis(h: Long, m: Long, s: Long, ms: Long): Long =
        (((h * 60L) + m) * 60L + s) * 1000L + ms

    private fun formatTime(totalMs: Long, sep: String, includeHours: Boolean): String {
        val h = totalMs / 3_600_000L
        val m = (totalMs % 3_600_000L) / 60_000L
        val s = (totalMs % 60_000L) / 1000L
        val ms = totalMs % 1000L
        return if (includeHours || h > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d%s%03d", h, m, s, sep, ms)
        } else {
            String.format(Locale.US, "%02d:%02d%s%03d", m, s, sep, ms)
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
