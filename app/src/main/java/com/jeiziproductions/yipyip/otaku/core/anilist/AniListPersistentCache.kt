package com.jeiziproductions.yipyip.otaku.core.anilist

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Versioned, bounded, atomic disk + memory cache for public AniList GraphQL responses.
 * - Uses private app storage (`filesDir/anilist_cache/`) with atomic temp-file rename writes.
 * - Survives tab switches, recreations, and app restarts.
 * - Safely discards corrupt or outdated-schema entries without crashing.
 */
class AniListPersistentCache(context: Context) {

    data class Entry(
        val cacheKey: String,
        val queryType: String,
        val queryParams: String,
        val body: String,
        val fetchedAtMs: Long,
        val schemaVersion: Int = SCHEMA_VERSION
    )

    private val cacheDir = File((context.applicationContext ?: context).filesDir, DIR_NAME).apply {
        if (!exists()) mkdirs()
    }
    private val memory = ConcurrentHashMap<String, Entry>()

    fun get(cacheKey: String, maxAgeMs: Long): Entry? {
        val now = System.currentTimeMillis()
        memory[cacheKey]?.let { entry ->
            if (entry.schemaVersion == SCHEMA_VERSION && (now - entry.fetchedAtMs) <= maxAgeMs) {
                return entry
            }
        }
        val disk = readFromDisk(cacheKey) ?: return null
        if (disk.schemaVersion != SCHEMA_VERSION) {
            delete(cacheKey)
            return null
        }
        memory[cacheKey] = disk
        return if ((now - disk.fetchedAtMs) <= maxAgeMs) disk else null
    }

    /** Returns cached data even if expired, for offline / 429 fallback display. */
    fun getStale(cacheKey: String): Entry? {
        memory[cacheKey]?.let { if (it.schemaVersion == SCHEMA_VERSION) return it }
        val disk = readFromDisk(cacheKey) ?: return null
        if (disk.schemaVersion != SCHEMA_VERSION) return null
        memory[cacheKey] = disk
        return disk
    }

    fun put(cacheKey: String, queryType: String, queryParams: String, body: String) {
        val entry = Entry(
            cacheKey = cacheKey,
            queryType = queryType,
            queryParams = queryParams,
            body = body,
            fetchedAtMs = System.currentTimeMillis(),
            schemaVersion = SCHEMA_VERSION
        )
        memory[cacheKey] = entry
        writeToDiskAtomic(entry)
        evictIfNeeded()
    }

    fun delete(cacheKey: String) {
        memory.remove(cacheKey)
        runCatching { fileFor(cacheKey).delete() }
    }

    /** Clears only cached AniList API responses; never touches user library or mappings. */
    fun clearAll() {
        memory.clear()
        runCatching {
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    private fun fileFor(cacheKey: String): File {
        val hash = sha256Hex(cacheKey).take(32)
        return File(cacheDir, "$hash.json")
    }

    private fun readFromDisk(cacheKey: String): Entry? {
        val file = fileFor(cacheKey)
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val o = JSONObject(raw)
            val key = o.optString("cacheKey")
            val body = o.optString("body")
            if (key != cacheKey || body.isBlank()) {
                file.delete()
                return null
            }
            Entry(
                cacheKey = key,
                queryType = o.optString("queryType"),
                queryParams = o.optString("queryParams"),
                body = body,
                fetchedAtMs = o.optLong("fetchedAtMs", 0L),
                schemaVersion = o.optInt("schemaVersion", 0)
            )
        }.getOrElse {
            runCatching { file.delete() }
            null
        }
    }

    private fun writeToDiskAtomic(entry: Entry) {
        runCatching {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val target = fileFor(entry.cacheKey)
            val tmp = File(cacheDir, "${target.name}.tmp")
            val json = JSONObject().apply {
                put("schemaVersion", entry.schemaVersion)
                put("cacheKey", entry.cacheKey)
                put("queryType", entry.queryType)
                put("queryParams", entry.queryParams)
                put("body", entry.body)
                put("fetchedAtMs", entry.fetchedAtMs)
            }
            tmp.writeText(json.toString(), Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun evictIfNeeded() {
        runCatching {
            val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
            if (files.size <= MAX_DISK_ENTRIES) return
            files.sortBy { it.lastModified() }
            val toRemove = files.size - MAX_DISK_ENTRIES
            for (i in 0 until toRemove) {
                files[i].delete()
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val DIR_NAME = "anilist_cache"
        private const val SCHEMA_VERSION = 1
        private const val MAX_DISK_ENTRIES = 120
    }
}
