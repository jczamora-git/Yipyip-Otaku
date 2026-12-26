package com.jeiziproductions.yipyip.otaku.core.cloudstream

import android.content.Context
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Manages user-provided CloudStream repositories, metadata fetching, explicit `.cs3` downloads
 * into Yipyip Otaku's own sandbox (`filesDir/cloudstream_plugins`), archive inspection, and
 * honest compatibility diagnostics.
 *
 * NEVER reads CloudStream's private app storage. NEVER executes downloaded untrusted code.
 */
class CloudStreamRepositoryManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val registry: SourceRegistry,
    private val router: SourceRouter,
    private val checker: CloudStreamCompatibilityChecker = CloudStreamCompatibilityChecker(),
    private val engineAdapter: CloudStreamEngineAdapter = CloudStreamEngineAdapter(context)
) {
    private val mutex = Mutex()
    private val pluginsDir: File by lazy {
        File(context.filesDir, "cloudstream_plugins").apply { mkdirs() }
    }

    private val _repositories = MutableStateFlow<List<CloudStreamRepo>>(emptyList())
    val repositories: StateFlow<List<CloudStreamRepo>> = _repositories.asStateFlow()

    private val _plugins = MutableStateFlow<List<CloudStreamPluginEntry>>(emptyList())
    val plugins: StateFlow<List<CloudStreamPluginEntry>> = _plugins.asStateFlow()

    private val _engineStatus = MutableStateFlow(engineAdapter.getEngineStatus(0))
    val engineStatus: StateFlow<CloudStreamEngineStatus> = _engineStatus.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun refreshEngineStatus() {
        val count = registry.snapshot.value.animeDescriptors.count {
            it.extensionPackage.startsWith("cloudstream.")
        }
        _engineStatus.value = engineAdapter.getEngineStatus(count)
    }

    suspend fun addAndFetchRepository(rawUrl: String) = mutex.withLock {
        val url = rawUrl.trim()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            recordDiag("cloudstream.addRepo", 0L, null, "INVALID_URL", "Repository URL must start with https:// or http://", false)
            return@withLock
        }

        _isBusy.value = true
        val startMs = System.currentTimeMillis()
        try {
            val (repo, fetchedPlugins) = withContext(Dispatchers.IO) {
                val repoJsonText = fetchText(url)
                val repoObj = JSONObject(repoJsonText)
                val name = repoObj.optString("name").ifBlank { url }
                val desc = repoObj.optString("description").takeIf { it.isNotBlank() }
                val manifestVersion = repoObj.optInt("manifestVersion", 1)
                val pluginListUrls = buildList {
                    val arr = repoObj.optJSONArray("pluginLists")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i).trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                }

                val entries = mutableListOf<CloudStreamPluginEntry>()
                for (listUrl in pluginListUrls) {
                    val listText = fetchText(listUrl)
                    val listArr = JSONArray(listText)
                    for (i in 0 until listArr.length()) {
                        val obj = listArr.optJSONObject(i) ?: continue
                        val internalName = obj.optString("internalName").ifBlank { obj.optString("name") }
                        if (internalName.isBlank()) continue
                        val downloadUrl = obj.optString("url")
                        val apiVersion = obj.optInt("apiVersion", 0)
                        val localFile = File(pluginsDir, sanitizeFileName(internalName) + ".cs3")
                        val downloaded = localFile.exists() && localFile.length() > 0L

                        val inspection = if (downloaded) {
                            inspectArchiveInternal(localFile, apiVersion)
                        } else {
                            Pair(null, checker.checkMetadataOnly(apiVersion))
                        }

                        val expectedHash = obj.optString("fileHash").takeIf { it.isNotBlank() }
                        val actualHash = if (downloaded) computeSha256Hex(localFile) else null
                        val hashOk = if (actualHash != null && expectedHash != null) {
                            actualHash.equals(expectedHash.removePrefix("sha256-"), ignoreCase = true)
                        } else {
                            null
                        }

                        entries += CloudStreamPluginEntry(
                            internalName = internalName,
                            name = obj.optString("name").ifBlank { internalName },
                            version = obj.optInt("version", 0),
                            apiVersion = apiVersion,
                            downloadUrl = downloadUrl,
                            repoUrl = url,
                            tvTypes = jsonArrayToList(obj.optJSONArray("tvTypes")),
                            language = obj.optString("language").takeIf { it.isNotBlank() },
                            description = obj.optString("description").takeIf { it.isNotBlank() },
                            authors = jsonArrayToList(obj.optJSONArray("authors")),
                            status = obj.optInt("status", 1),
                            expectedFileHash = expectedHash,
                            actualSha256 = actualHash,
                            hashVerified = hashOk,
                            isDownloaded = downloaded,
                            localFilePath = if (downloaded) localFile.absolutePath else null,
                            manifest = inspection.first,
                            compatibility = inspection.second,
                            loadState = when {
                                !downloaded -> CloudStreamPluginLoadState.NOT_DOWNLOADED
                                inspection.second.isCompatible -> CloudStreamPluginLoadState.DOWNLOADED
                                else -> CloudStreamPluginLoadState.INCOMPATIBLE
                            },
                            lastError = if (!inspection.second.isCompatible) inspection.second.reason else null
                        )
                    }
                }

                val parsedRepo = CloudStreamRepo(
                    url = url,
                    name = name,
                    description = desc,
                    manifestVersion = manifestVersion,
                    pluginListUrls = pluginListUrls,
                    pluginCount = entries.size,
                    fetchedAtMs = System.currentTimeMillis()
                )
                Pair(parsedRepo, entries)
            }

            _repositories.value = (_repositories.value.filterNot { it.url == repo.url } + repo)
            _plugins.value = (_plugins.value.filterNot { it.repoUrl == repo.url } + fetchedPlugins)
                .sortedBy { it.name.lowercase() }
            refreshEngineStatus()

            recordDiag(
                operation = "cloudstream.fetchRepo",
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                resultCount = fetchedPlugins.size,
                errorCategory = null,
                failureReason = null,
                succeeded = true,
                extensionPkg = repo.name
            )
        } catch (t: Throwable) {
            val mapped = SourceErrorMapper.map(t)
            val failedRepo = CloudStreamRepo(
                url = url,
                name = url,
                fetchedAtMs = System.currentTimeMillis(),
                lastError = mapped.message
            )
            _repositories.value = (_repositories.value.filterNot { it.url == url } + failedRepo)
            recordDiag(
                operation = "cloudstream.fetchRepo",
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                resultCount = null,
                errorCategory = mapped.category.name,
                failureReason = mapped.message,
                succeeded = false,
                httpStatus = mapped.httpStatus
            )
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun downloadAndInspectPlugin(internalName: String) = mutex.withLock {
        val plugin = _plugins.value.firstOrNull { it.internalName == internalName } ?: return@withLock
        if (plugin.downloadUrl.isBlank()) {
            replacePlugin(plugin.copy(loadState = CloudStreamPluginLoadState.FAILED, lastError = "Plugin entry has no download URL"))
            return@withLock
        }

        _isBusy.value = true
        val startMs = System.currentTimeMillis()
        try {
            val (localFile, meta, _) = withContext(Dispatchers.IO) {
                val target = File(pluginsDir, sanitizeFileName(plugin.internalName) + ".cs3")
                val request = Request.Builder().url(plugin.downloadUrl).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} downloading plugin")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    target.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                val (parsedManifest, compatReport) = inspectArchiveInternal(target, plugin.apiVersion)
                val sha256Hex = computeSha256Hex(target)
                Triple(target, Triple(parsedManifest, compatReport, sha256Hex), Unit)
            }

            val manifest = meta.first
            val report = meta.second
            val actualSha = meta.third
            val expectedHex = plugin.expectedFileHash?.removePrefix("sha256-")
            val hashMatches = if (!expectedHex.isNullOrBlank()) {
                actualSha.equals(expectedHex, ignoreCase = true)
            } else {
                null
            }

            val validArchive = hashMatches != false &&
                report.hasClassesDex && report.hasManifestJson && !manifest?.pluginClassName.isNullOrBlank()
            val runtimeOk = report.missingRuntimeClasses.isEmpty()
            val updatedStages = CloudStreamPluginStages(
                downloadSuccessful = CloudStreamStageStatus.PASS,
                fileValidated = if (validArchive) CloudStreamStageStatus.PASS else CloudStreamStageStatus.FAIL,
                runtimeAvailable = if (runtimeOk) CloudStreamStageStatus.PASS else CloudStreamStageStatus.BLOCKED,
                pluginInitialized = if (runtimeOk && validArchive) CloudStreamStageStatus.PENDING else CloudStreamStageStatus.BLOCKED,
                providerRegistered = if (runtimeOk && validArchive) CloudStreamStageStatus.PENDING else CloudStreamStageStatus.BLOCKED
            )

            val hashError = if (hashMatches == false) {
                "SHA-256 mismatch: expected=$expectedHex actual=$actualSha"
            } else {
                null
            }

            replacePlugin(
                plugin.copy(
                    actualSha256 = actualSha,
                    hashVerified = hashMatches,
                    isDownloaded = true,
                    localFilePath = localFile.absolutePath,
                    manifest = manifest,
                    compatibility = report,
                    stages = updatedStages,
                    loadState = when {
                        hashMatches == false -> CloudStreamPluginLoadState.FAILED
                        report.isCompatible -> CloudStreamPluginLoadState.ARCHIVE_VALID
                        else -> CloudStreamPluginLoadState.INCOMPATIBLE
                    },
                    lastError = hashError ?: if (!report.isCompatible) report.reason else null
                )
            )
            refreshEngineStatus()

            recordDiag(
                operation = "cloudstream.downloadAndInspect",
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                resultCount = 1,
                errorCategory = if (report.isCompatible) null else report.status.name,
                failureReason = if (report.isCompatible) null else report.reason,
                succeeded = report.isCompatible,
                extensionPkg = plugin.internalName,
                apiVersion = plugin.apiVersion.toString()
            )
        } catch (t: Throwable) {
            val mapped = SourceErrorMapper.map(t)
            replacePlugin(
                plugin.copy(
                    loadState = CloudStreamPluginLoadState.FAILED,
                    stages = CloudStreamPluginStages(
                        downloadSuccessful = CloudStreamStageStatus.FAIL,
                        fileValidated = CloudStreamStageStatus.PENDING,
                        runtimeAvailable = if (engineAdapter.isHostRuntimeAvailable()) CloudStreamStageStatus.PASS else CloudStreamStageStatus.BLOCKED
                    ),
                    lastError = mapped.message
                )
            )
            refreshEngineStatus()
            recordDiag(
                operation = "cloudstream.downloadAndInspect",
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                resultCount = null,
                errorCategory = mapped.category.name,
                failureReason = mapped.message,
                succeeded = false,
                extensionPkg = plugin.internalName,
                apiVersion = plugin.apiVersion.toString(),
                httpStatus = mapped.httpStatus
            )
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun approveAndLoadPlugin(internalName: String) = mutex.withLock {
        val plugin = _plugins.value.firstOrNull { it.internalName == internalName } ?: return@withLock
        _isBusy.value = true
        val startMs = System.currentTimeMillis()
        try {
            val result = withContext(Dispatchers.IO) {
                engineAdapter.loadPlugin(plugin = plugin, userApproved = true)
            }
            when (result) {
                is SourceResult.Success -> {
                    val registeredNames = mutableListOf<String>()
                    val pkgKey = "cloudstream.${plugin.internalName}"
                    registry.unregisterByPackage(pkgKey)
                    for (provider in result.data.providers) {
                        if (registry.registerAnime(provider)) {
                            registeredNames += provider.descriptor.name
                        }
                    }
                    replacePlugin(
                        plugin.copy(
                            loadState = CloudStreamPluginLoadState.LOADED,
                            stages = plugin.stages.copy(
                                runtimeAvailable = CloudStreamStageStatus.PASS,
                                pluginInitialized = CloudStreamStageStatus.PASS,
                                providerRegistered = if (registeredNames.isNotEmpty()) CloudStreamStageStatus.PASS else CloudStreamStageStatus.FAIL
                            ),
                            lastError = null
                        )
                    )
                    refreshEngineStatus()
                    recordDiag(
                        operation = "cloudstream.loadPlugin",
                        durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                        resultCount = registeredNames.size,
                        errorCategory = null,
                        failureReason = if (registeredNames.isEmpty()) "No providers registered" else null,
                        succeeded = registeredNames.isNotEmpty(),
                        extensionPkg = plugin.internalName,
                        apiVersion = plugin.apiVersion.toString()
                    )
                }
                is SourceResult.Failure -> {
                    replacePlugin(
                        plugin.copy(
                            loadState = CloudStreamPluginLoadState.FAILED,
                            stages = plugin.stages.copy(
                                pluginInitialized = CloudStreamStageStatus.FAIL,
                                providerRegistered = CloudStreamStageStatus.FAIL
                            ),
                            lastError = result.error.message
                        )
                    )
                    refreshEngineStatus()
                    recordDiag(
                        operation = "cloudstream.loadPlugin",
                        durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                        resultCount = 0,
                        errorCategory = result.error.category.name,
                        failureReason = result.error.message,
                        succeeded = false,
                        extensionPkg = plugin.internalName,
                        apiVersion = plugin.apiVersion.toString()
                    )
                }
            }
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun unloadPlugin(internalName: String) = mutex.withLock {
        engineAdapter.unloadPlugin(internalName)
        registry.unregisterByPackage("cloudstream.$internalName")
        val plugin = _plugins.value.firstOrNull { it.internalName == internalName } ?: return@withLock
        replacePlugin(
            plugin.copy(
                loadState = if (plugin.isDownloaded && plugin.compatibility?.isCompatible == true) {
                    CloudStreamPluginLoadState.DOWNLOADED
                } else if (plugin.isDownloaded) {
                    CloudStreamPluginLoadState.INCOMPATIBLE
                } else {
                    CloudStreamPluginLoadState.NOT_DOWNLOADED
                }
            )
        )
    }

    suspend fun removeDownloadedPlugin(internalName: String) = mutex.withLock {
        engineAdapter.unloadPlugin(internalName)
        registry.unregisterByPackage("cloudstream.$internalName")
        val plugin = _plugins.value.firstOrNull { it.internalName == internalName } ?: return@withLock
        withContext(Dispatchers.IO) {
            plugin.localFilePath?.let { File(it).delete() }
        }
        replacePlugin(
            plugin.copy(
                isDownloaded = false,
                localFilePath = null,
                manifest = null,
                compatibility = checker.checkMetadataOnly(plugin.apiVersion),
                loadState = CloudStreamPluginLoadState.NOT_DOWNLOADED,
                lastError = null
            )
        )
    }

    private fun inspectArchiveInternal(file: File, apiVersion: Int): Pair<CloudStreamManifest?, CloudStreamCompatibilityReport> {
        return try {
            ZipFile(file).use { zip ->
                val dexEntry = zip.getEntry("classes.dex")
                val hasDex = dexEntry != null
                val dexInspection = if (dexEntry != null) {
                    val dexBytes = zip.getInputStream(dexEntry).use { it.readBytes() }
                    CloudStreamDexInspector.inspect(dexBytes)
                } else {
                    null
                }
                val manifestEntry = zip.getEntry("manifest.json")
                val hasManifest = manifestEntry != null
                val manifest = if (manifestEntry != null) {
                    val jsonText = zip.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
                    val obj = JSONObject(jsonText)
                    CloudStreamManifest(
                        name = obj.optString("name").takeIf { it.isNotBlank() },
                        pluginClassName = obj.optString("pluginClassName").takeIf { it.isNotBlank() },
                        version = if (obj.has("version")) obj.optInt("version") else null,
                        requiresResources = obj.optBoolean("requiresResources", false)
                    )
                } else {
                    null
                }
                val report = checker.checkArchive(apiVersion, hasDex, hasManifest, manifest, dexInspection)
                Pair(manifest, report)
            }
        } catch (t: Throwable) {
            Pair(
                null,
                CloudStreamCompatibilityReport(
                    status = com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus.MISSING_METADATA,
                    isCompatible = false,
                    reason = "Failed to inspect .cs3 archive: ${t.message ?: t::class.java.simpleName}",
                    apiVersion = apiVersion
                )
            )
        }
    }

    private fun fetchText(url: String): String {
        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} fetching $url")
            }
            return response.body?.string() ?: throw IllegalStateException("Empty body from $url")
        }
    }

    private fun replacePlugin(updated: CloudStreamPluginEntry) {
        _plugins.value = _plugins.value.map {
            if (it.internalName == updated.internalName && it.repoUrl == updated.repoUrl) updated else it
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)

    private fun recordDiag(
        operation: String,
        durationMs: Long,
        resultCount: Int?,
        errorCategory: String?,
        failureReason: String?,
        succeeded: Boolean,
        extensionPkg: String? = null,
        apiVersion: String? = null,
        httpStatus: Int? = null
    ) {
        router.recordExternalDiagnostic(
            DiagnosticRecord(
                timestampMs = System.currentTimeMillis(),
                sourceId = null,
                sourceName = null,
                extensionPackage = extensionPkg,
                apiVersion = apiVersion,
                operation = operation,
                durationMs = durationMs,
                resultCount = resultCount,
                errorCategory = errorCategory,
                httpStatus = httpStatus,
                failureReason = failureReason,
                succeeded = succeeded
            )
        )
    }
}
