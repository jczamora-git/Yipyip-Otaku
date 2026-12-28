package com.jeiziproductions.yipyip.otaku.core.cloudstream

import android.content.Context
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import kotlinx.coroutines.CancellationException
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
import java.util.concurrent.atomic.AtomicBoolean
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
    private val engineAdapter: CloudStreamEngineAdapter = CloudStreamEngineAdapter(context),
    private val persistence: CloudStreamPersistence = CloudStreamPersistence(context)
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

    private val _restoreState = MutableStateFlow(ExtensionRestoreState.IDLE)
    val restoreState: StateFlow<ExtensionRestoreState> = _restoreState.asStateFlow()

    private val _sourceInstallOrderIds = MutableStateFlow(persistence.loadSourceInstallOrder())
    val sourceInstallOrderIds: StateFlow<List<String>> = _sourceInstallOrderIds.asStateFlow()

    fun recordSourceActivatedOrder(sourceIds: List<String>) {
        if (sourceIds.isEmpty()) return
        val current = _sourceInstallOrderIds.value
        val merged = (current + sourceIds.filter { it.isNotBlank() }).distinct()
        if (merged != current) {
            _sourceInstallOrderIds.value = merged
            persistence.saveSourceInstallOrder(merged)
        }
    }

    private val restoreAttempted = AtomicBoolean(false)

    companion object {
        const val DEFAULT_RAGHAV_REPO_URL =
            "https://raw.githubusercontent.com/KSHITIJ8473/raghav/builds/repo.json"
    }

    /**
     * Restores persisted repositories/plugins, automatically re-loads previously approved &
     * enabled extensions, and ensures the default Raghav repository is registered without
     * duplicates. Fetches the catalog asynchronously on first launch and gracefully preserves
     * cached state when offline. NEVER auto-downloads or auto-approves untrusted plugins.
     */
    suspend fun ensureDefaultRepositoryInitialized() {
        restorePersistedState()
        autoRestoreApprovedPlugins(forceRetry = false)
        val hasDefault = _repositories.value.any { it.url == DEFAULT_RAGHAV_REPO_URL }
        if (!hasDefault) {
            persistence.saveRepoUrls(
                (_repositories.value.map { it.url } + DEFAULT_RAGHAV_REPO_URL).distinct()
            )
            addAndFetchRepository(DEFAULT_RAGHAV_REPO_URL)
        } else {
            val defaultRepo = _repositories.value.firstOrNull { it.url == DEFAULT_RAGHAV_REPO_URL }
            if (defaultRepo != null && defaultRepo.pluginCount == 0) {
                addAndFetchRepository(DEFAULT_RAGHAV_REPO_URL)
            }
        }
    }

    /**
     * Safely restores previously approved, auto-restore-enabled, compatible plugins whose
     * providers are not yet registered in SourceRegistry.
     * - Safe against repeated startup calls (guarded by [restoreAttempted] unless [forceRetry]).
     * - Respects manually disabled/unloaded extensions (`autoRestoreEnabled == false`).
     * - Never approves untrusted extensions (`userApproved == false`).
     * - Isolates individual failures so one corrupt/incompatible extension never blocks others.
     */
    suspend fun autoRestoreApprovedPlugins(forceRetry: Boolean = false) {
        if (!forceRetry && !restoreAttempted.compareAndSet(false, true)) return
        if (forceRetry) restoreAttempted.set(true)

        val snapshot = _plugins.value
        val registeredPackages = registry.snapshot.value.animeDescriptors
            .map { it.extensionPackage }
            .toSet()

        val candidates = snapshot.filter { plugin ->
            ExtensionRestoreDecision.shouldRestore(
                isDownloaded = plugin.isDownloaded,
                userApproved = plugin.userApproved,
                autoRestoreEnabled = plugin.autoRestoreEnabled,
                isCompatible = plugin.compatibility?.isCompatible == true,
                alreadyRegistered = "cloudstream.${plugin.stableKey}" in registeredPackages
            )
        }

        if (candidates.isEmpty()) {
            _restoreState.value = ExtensionRestoreState.COMPLETE
            return
        }

        _restoreState.value = ExtensionRestoreState.RESTORING
        var anyFailed = false
        for (plugin in candidates) {
            try {
                approveAndLoadPlugin(plugin.stableKey)
                val updated = _plugins.value.firstOrNull { it.stableKey == plugin.stableKey }
                if (updated?.loadState != CloudStreamPluginLoadState.LOADED &&
                    updated?.loadState != CloudStreamPluginLoadState.FUNCTIONAL
                ) {
                    anyFailed = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                anyFailed = true
                replacePlugin(
                    plugin.copy(
                        loadState = CloudStreamPluginLoadState.FAILED,
                        lastError = "Auto-restore failed: ${t.message ?: t::class.java.simpleName}"
                    )
                )
            }
        }
        _restoreState.value = if (anyFailed) {
            ExtensionRestoreState.PARTIAL_FAILURE
        } else {
            ExtensionRestoreState.COMPLETE
        }
        refreshEngineStatus()
    }

    suspend fun refreshRepository(rawUrl: String) {
        addAndFetchRepository(rawUrl)
    }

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
                val existingByKey = _plugins.value.associateBy { it.stableKey }
                for (listUrl in pluginListUrls) {
                    val listText = fetchText(listUrl)
                    val listArr = JSONArray(listText)
                    for (i in 0 until listArr.length()) {
                        val obj = listArr.optJSONObject(i) ?: continue
                        val internalName = obj.optString("internalName").ifBlank { obj.optString("name") }
                        if (internalName.isBlank()) continue
                        val pluginKey = CloudStreamPluginIdentity.stableKey(url, internalName)
                        val existing = existingByKey[pluginKey]
                        val downloadUrl = obj.optString("url")
                        val apiVersion = obj.optInt("apiVersion", 0)
                        val remoteVersion = obj.optInt("version", 0)
                        val localFile = File(pluginsDir, "$pluginKey.cs3")
                        val legacyFile = File(pluginsDir, "${CloudStreamPluginIdentity.sanitizeSegment(internalName)}.cs3")
                        val resolvedFile = when {
                            localFile.exists() && localFile.length() > 0L -> localFile
                            legacyFile.exists() && legacyFile.length() > 0L -> legacyFile
                            else -> localFile
                        }
                        val downloaded = resolvedFile.exists() && resolvedFile.length() > 0L

                        val inspection = if (downloaded) {
                            inspectArchiveInternal(resolvedFile, apiVersion)
                        } else {
                            Pair(null, checker.checkMetadataOnly(apiVersion))
                        }

                        val expectedHash = obj.optString("fileHash").takeIf { it.isNotBlank() }
                        val actualHash = if (downloaded) computeSha256Hex(resolvedFile) else null
                        val installedVersion = if (downloaded) {
                            inspection.first?.version ?: existing?.installedVersion ?: existing?.version
                        } else {
                            null
                        }
                        val hasUpdate = downloaded && installedVersion != null && remoteVersion > installedVersion
                        // When a newer version is advertised in the repo, do not mark the OLD local
                        // archive as a SHA-256 mismatch against the NEW version's expected hash.
                        val hashOk = if (actualHash != null && expectedHash != null && !hasUpdate) {
                            CloudStreamPluginIdentity.verifySha256(actualHash, expectedHash)
                        } else if (hasUpdate) {
                            existing?.hashVerified
                        } else {
                            null
                        }
                        val currentlyLoaded = engineAdapter.isPluginLoaded(pluginKey)
                        val computedState = when {
                            currentlyLoaded && existing?.loadState == CloudStreamPluginLoadState.FUNCTIONAL ->
                                CloudStreamPluginLoadState.FUNCTIONAL
                            currentlyLoaded -> CloudStreamPluginLoadState.LOADED
                            !downloaded -> CloudStreamPluginLoadState.NOT_DOWNLOADED
                            hashOk == false -> CloudStreamPluginLoadState.FAILED
                            inspection.second.isCompatible -> CloudStreamPluginLoadState.ARCHIVE_VALID
                            else -> CloudStreamPluginLoadState.INCOMPATIBLE
                        }
                        val computedError = when {
                            hashOk == false -> "SHA-256 mismatch against repository hash."
                            !inspection.second.isCompatible -> inspection.second.reason
                            else -> null
                        }

                        entries += CloudStreamPluginEntry(
                            internalName = internalName,
                            name = obj.optString("name").ifBlank { internalName },
                            version = remoteVersion,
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
                            localFilePath = if (downloaded) resolvedFile.absolutePath else null,
                            manifest = inspection.first,
                            compatibility = inspection.second,
                            loadState = computedState,
                            stages = existing?.stages ?: CloudStreamPluginStages(),
                            userApproved = existing?.userApproved ?: false,
                            autoRestoreEnabled = existing?.autoRestoreEnabled ?: false,
                            installedVersion = installedVersion,
                            hasUpdate = hasUpdate,
                            lastError = computedError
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
            persistence.saveRepoUrls(_repositories.value.map { it.url })
            persistDownloadedPlugins()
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

    suspend fun downloadAndInspectPlugin(pluginIdentifier: String) = mutex.withLock {
        val plugin = findPluginLocked(pluginIdentifier) ?: return@withLock
        if (plugin.downloadUrl.isBlank()) {
            replacePlugin(plugin.copy(loadState = CloudStreamPluginLoadState.FAILED, lastError = "Plugin entry has no download URL"))
            return@withLock
        }

        val pluginKey = plugin.stableKey
        _isBusy.value = true
        val startMs = System.currentTimeMillis()
        try {
            val (localFile, meta, _) = withContext(Dispatchers.IO) {
                val target = File(pluginsDir, "$pluginKey.cs3")
                val tmpFile = File(pluginsDir, "$pluginKey.cs3.tmp")
                val request = Request.Builder().url(plugin.downloadUrl).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} downloading plugin")
                    }
                    val body = response.body
                    tmpFile.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                val sha256Hex = computeSha256Hex(tmpFile)
                val verified = CloudStreamPluginIdentity.verifySha256(sha256Hex, plugin.expectedFileHash)
                if (verified == false) {
                    val expectedHex = CloudStreamPluginIdentity.normalizeHash(plugin.expectedFileHash)
                    tmpFile.delete()
                    throw SecurityException("SHA-256 checksum mismatch for ${plugin.internalName}: expected=$expectedHex actual=$sha256Hex")
                }
                // Atomic replace once checksum passes
                if (target.exists()) target.delete()
                if (!tmpFile.renameTo(target)) {
                    tmpFile.copyTo(target, overwrite = true)
                    tmpFile.delete()
                }
                val (parsedManifest, compatReport) = inspectArchiveInternal(target, plugin.apiVersion)
                Triple(target, Triple(parsedManifest, compatReport, sha256Hex), Unit)
            }

            val manifest = meta.first
            val report = meta.second
            val actualSha = meta.third
            val hashMatches = CloudStreamPluginIdentity.verifySha256(actualSha, plugin.expectedFileHash)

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
                val expectedHex = CloudStreamPluginIdentity.normalizeHash(plugin.expectedFileHash)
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
                    installedVersion = manifest?.version ?: plugin.version,
                    hasUpdate = false,
                    loadState = when {
                        hashMatches == false -> CloudStreamPluginLoadState.FAILED
                        report.isCompatible -> CloudStreamPluginLoadState.ARCHIVE_VALID
                        else -> CloudStreamPluginLoadState.INCOMPATIBLE
                    },
                    lastError = hashError ?: if (!report.isCompatible) report.reason else null
                )
            )
            persistDownloadedPlugins()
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
            val isHashMismatch = t is SecurityException && mapped.message.contains("SHA-256", ignoreCase = true)
            replacePlugin(
                plugin.copy(
                    hashVerified = if (isHashMismatch) false else plugin.hashVerified,
                    loadState = CloudStreamPluginLoadState.FAILED,
                    stages = CloudStreamPluginStages(
                        downloadSuccessful = if (isHashMismatch) CloudStreamStageStatus.PASS else CloudStreamStageStatus.FAIL,
                        fileValidated = if (isHashMismatch) CloudStreamStageStatus.FAIL else CloudStreamStageStatus.PENDING,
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

    /**
     * Convenience flow triggered only after explicit user trust approval in the UI:
     * 1. Downloads and inspects the archive (SHA-256 verification, manifest, DEX compatibility).
     * 2. Only if download succeeds, checksum did not fail, and compatibility passes, activates the plugin.
     * 3. If activation fails, keeps the plugin downloaded with a recorded error so the user can retry.
     */
    suspend fun installAndLoadPlugin(pluginIdentifier: String) {
        downloadAndInspectPlugin(pluginIdentifier)
        val afterDownload = _plugins.value.firstOrNull {
            it.stableKey == pluginIdentifier || it.internalName == pluginIdentifier
        } ?: return
        val hashOk = afterDownload.hashVerified != false
        val compatOk = afterDownload.compatibility?.isCompatible == true
        if (afterDownload.isDownloaded && hashOk && compatOk) {
            approveAndLoadPlugin(afterDownload.stableKey)
        }
    }

    suspend fun approveAndLoadPlugin(pluginIdentifier: String) = mutex.withLock {
        val plugin = findPluginLocked(pluginIdentifier) ?: return@withLock
        val pluginKey = plugin.stableKey
        _isBusy.value = true
        val startMs = System.currentTimeMillis()
        try {
            val result = withContext(Dispatchers.IO) {
                engineAdapter.loadPlugin(plugin = plugin, userApproved = true)
            }
            when (result) {
                is SourceResult.Success -> {
                    val registeredNames = mutableListOf<String>()
                    val pkgKey = "cloudstream.$pluginKey"
                    registry.unregisterByPackage(pkgKey)
                    for (provider in result.data.providers) {
                        if (registry.registerAnime(provider)) {
                            registeredNames += provider.descriptor.name
                        }
                    }
                    replacePlugin(
                        plugin.copy(
                            loadState = CloudStreamPluginLoadState.LOADED,
                            userApproved = true,
                            autoRestoreEnabled = true,
                            stages = plugin.stages.copy(
                                runtimeAvailable = CloudStreamStageStatus.PASS,
                                pluginInitialized = CloudStreamStageStatus.PASS,
                                providerRegistered = if (registeredNames.isNotEmpty()) CloudStreamStageStatus.PASS else CloudStreamStageStatus.FAIL
                            ),
                            lastError = null
                        )
                    )
                    persistDownloadedPlugins()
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

    /**
     * Safely restores an installed, compatible, previously approved plugin that owns [sourceId]
     * (format: `cloudstream:<stableKey>:<providerName>`).
     * Never auto-downloads, never executes unapproved code unless [allowUnapproved] is set by an
     * explicit user tap on "Load Extension", and never alters library/history data.
     */
    suspend fun tryRestoreProviderForSource(
        sourceId: String,
        allowUnapproved: Boolean = false
    ): Boolean {
        if (registry.getAnimeProvider(sourceId) != null) return true
        if (!sourceId.startsWith("cloudstream:")) return false
        val keyPart = sourceId.removePrefix("cloudstream:").substringBefore(':')
        if (keyPart.isBlank()) return false

        val candidate = _plugins.value.firstOrNull {
            it.isDownloaded && (it.stableKey == keyPart || it.internalName == keyPart)
        } ?: return false

        if (candidate.compatibility?.isCompatible != true) return false
        if (!allowUnapproved && !candidate.userApproved) return false

        approveAndLoadPlugin(candidate.stableKey)
        return registry.getAnimeProvider(sourceId) != null
    }

    /**
     * Finds the plugin display name (if installed or known) associated with a `cloudstream:` sourceId.
     */
    fun findPluginDisplayName(sourceId: String): String? {
        if (!sourceId.startsWith("cloudstream:")) return null
        val keyPart = sourceId.removePrefix("cloudstream:").substringBefore(':')
        return _plugins.value.firstOrNull {
            it.stableKey == keyPart || it.internalName == keyPart
        }?.name ?: keyPart.substringAfter('_').takeIf { it.isNotBlank() }
    }

    suspend fun markSourceFunctional(sourceId: String) = mutex.withLock {
        val parts = sourceId.split(":")
        if (parts.size < 3 || parts[0] != "cloudstream") return@withLock
        val pluginKey = parts[1]
        val plugin = _plugins.value.firstOrNull { it.stableKey == pluginKey || it.internalName == pluginKey } ?: return@withLock
        if (plugin.loadState == CloudStreamPluginLoadState.LOADED) {
            replacePlugin(plugin.copy(loadState = CloudStreamPluginLoadState.FUNCTIONAL))
        }
    }

    suspend fun unloadPlugin(pluginIdentifier: String) = mutex.withLock {
        val plugin = findPluginLocked(pluginIdentifier)
        val pluginKey = plugin?.stableKey ?: pluginIdentifier
        engineAdapter.unloadPlugin(pluginKey)
        registry.unregisterByPackage("cloudstream.$pluginKey")
        if (plugin == null) return@withLock
        replacePlugin(
            plugin.copy(
                autoRestoreEnabled = false,
                loadState = if (plugin.isDownloaded && plugin.compatibility?.isCompatible == true) {
                    CloudStreamPluginLoadState.ARCHIVE_VALID
                } else if (plugin.isDownloaded) {
                    CloudStreamPluginLoadState.INCOMPATIBLE
                } else {
                    CloudStreamPluginLoadState.NOT_DOWNLOADED
                },
                stages = plugin.stages.copy(
                    pluginInitialized = CloudStreamStageStatus.PENDING,
                    providerRegistered = CloudStreamStageStatus.PENDING
                )
            )
        )
        persistDownloadedPlugins()
        refreshEngineStatus()
    }

    suspend fun removeDownloadedPlugin(pluginIdentifier: String) = mutex.withLock {
        val plugin = findPluginLocked(pluginIdentifier)
        val pluginKey = plugin?.stableKey ?: pluginIdentifier
        engineAdapter.unloadPlugin(pluginKey)
        registry.unregisterByPackage("cloudstream.$pluginKey")
        if (plugin == null) return@withLock
        withContext(Dispatchers.IO) {
            plugin.localFilePath?.let { File(it).delete() }
        }
        replacePlugin(
            plugin.copy(
                isDownloaded = false,
                localFilePath = null,
                manifest = null,
                actualSha256 = null,
                hashVerified = null,
                userApproved = false,
                autoRestoreEnabled = false,
                installedVersion = null,
                hasUpdate = false,
                compatibility = checker.checkMetadataOnly(plugin.apiVersion),
                stages = CloudStreamPluginStages(),
                loadState = CloudStreamPluginLoadState.NOT_DOWNLOADED,
                lastError = null
            )
        )
        persistDownloadedPlugins()
        refreshEngineStatus()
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

    private fun findPluginLocked(identifier: String): CloudStreamPluginEntry? {
        return _plugins.value.firstOrNull { it.stableKey == identifier }
            ?: _plugins.value.firstOrNull { it.internalName == identifier }
    }

    private fun replacePlugin(updated: CloudStreamPluginEntry) {
        _plugins.value = _plugins.value.map {
            if (it.stableKey == updated.stableKey) updated else it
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

    suspend fun restorePersistedState() = mutex.withLock {
        val savedUrls = persistence.loadRepoUrls()
        val savedPlugins = persistence.loadPlugins()
        if (_repositories.value.isEmpty() && savedUrls.isNotEmpty()) {
            _repositories.value = savedUrls.map { url ->
                CloudStreamRepo(url = url, name = url, lastError = "Tap Add & Fetch Repo to refresh index")
            }
        }
        if (_plugins.value.isEmpty() && savedPlugins.isNotEmpty()) {
            _plugins.value = savedPlugins.mapNotNull { sp ->
                val file = File(sp.localFilePath)
                if (!file.exists() || file.length() == 0L) return@mapNotNull null
                val (manifest, report) = inspectArchiveInternal(file, sp.apiVersion)
                val actualSha = computeSha256Hex(file)
                val hashOk = CloudStreamPluginIdentity.verifySha256(actualSha, sp.sha256)
                CloudStreamPluginEntry(
                    internalName = sp.internalName,
                    name = manifest?.name ?: sp.internalName,
                    version = sp.version,
                    apiVersion = sp.apiVersion,
                    downloadUrl = "",
                    repoUrl = sp.repoUrl,
                    expectedFileHash = sp.sha256?.let { "sha256-$it" },
                    actualSha256 = actualSha,
                    hashVerified = hashOk,
                    isDownloaded = true,
                    localFilePath = file.absolutePath,
                    manifest = manifest,
                    compatibility = report,
                    userApproved = sp.userApproved,
                    autoRestoreEnabled = sp.autoRestoreEnabled,
                    installedVersion = manifest?.version ?: sp.version,
                    loadState = if (hashOk != false && report.isCompatible) {
                        CloudStreamPluginLoadState.ARCHIVE_VALID
                    } else if (hashOk == false) {
                        CloudStreamPluginLoadState.FAILED
                    } else {
                        CloudStreamPluginLoadState.INCOMPATIBLE
                    },
                    lastError = if (hashOk == false) "Persisted plugin SHA-256 mismatch." else null
                )
            }
        }
        refreshEngineStatus()
    }

    private fun persistDownloadedPlugins() {
        val existingByKey = persistence.loadPlugins().associateBy { "${it.repoUrl}|${it.internalName}" }
        val now = System.currentTimeMillis()
        val persisted = _plugins.value.filter { it.isDownloaded && !it.localFilePath.isNullOrBlank() }.mapIndexed { idx, it ->
            val prev = existingByKey["${it.repoUrl}|${it.internalName}"]
            val stableInstallTs = prev?.installedAtMs?.takeIf { ts -> ts > 0L } ?: (now + idx)
            CloudStreamPersistence.PersistedPlugin(
                internalName = it.internalName,
                repoUrl = it.repoUrl,
                version = it.installedVersion ?: it.version,
                apiVersion = it.apiVersion,
                localFilePath = it.localFilePath!!,
                sha256 = it.actualSha256,
                userApproved = it.userApproved ||
                    it.loadState == CloudStreamPluginLoadState.LOADED ||
                    it.loadState == CloudStreamPluginLoadState.FUNCTIONAL,
                autoRestoreEnabled = it.autoRestoreEnabled ||
                    it.loadState == CloudStreamPluginLoadState.LOADED ||
                    it.loadState == CloudStreamPluginLoadState.FUNCTIONAL,
                installedAtMs = stableInstallTs
            )
        }
        persistence.savePlugins(persisted)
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
