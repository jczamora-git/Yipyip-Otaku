package com.jeiziproductions.yipyip.otaku.core.extension

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.model.DiscoveredExtension
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionInstallScope
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionLoadStatus
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionScanSummary
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionType
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Discovers already-installed shared/system anime & manga extension APKs via [PackageManager],
 * validates metadata/API/signature/runtime compatibility, enforces explicit user approval before
 * loading, and registers working providers with [SourceRegistry].
 *
 * Does NOT access private app-internal extension storage belonging to other applications.
 */
class ExtensionManager(
    private val context: Context,
    private val registry: SourceRegistry,
    private val router: SourceRouter,
    private val checker: ExtensionCompatibilityChecker = ExtensionCompatibilityChecker(),
    private val loader: ExtensionLoader = ExtensionLoader()
) {
    private val mutex = Mutex()
    private val approvedPackages = LinkedHashSet<String>()
    private val packageInfoCache = LinkedHashMap<String, PackageInfo>()

    private val _extensions = MutableStateFlow<List<DiscoveredExtension>>(emptyList())
    val extensions: StateFlow<List<DiscoveredExtension>> = _extensions.asStateFlow()

    private val _scanSummary = MutableStateFlow(ExtensionScanSummary())
    val scanSummary: StateFlow<ExtensionScanSummary> = _scanSummary.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    suspend fun discoverInstalledExtensions() = mutex.withLock {
        _isScanning.value = true
        val startMs = System.currentTimeMillis()
        try {
            val scanResult = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val packages = queryInstalledPackages(pm)
                packageInfoCache.clear()

                val list = packages.mapNotNull { pkgInfo ->
                    val detection = detectExtension(pkgInfo) ?: return@mapNotNull null

                    packageInfoCache[pkgInfo.packageName] = pkgInfo
                    val appInfo = pkgInfo.applicationInfo
                    val appName = if (appInfo != null) {
                        pm.getApplicationLabel(appInfo).toString()
                    } else {
                        pkgInfo.packageName
                    }

                    val meta = appInfo?.metaData
                    val classNames = splitMetaList(
                        meta?.getString(
                            when (detection.type) {
                                ExtensionType.ANIME -> ExtensionCompatibilityChecker.META_ANIME_CLASS
                                ExtensionType.MANGA -> ExtensionCompatibilityChecker.META_MANGA_CLASS
                                ExtensionType.UNKNOWN -> ""
                            }
                        )
                    )
                    val factoryClassNames = splitMetaList(
                        meta?.getString(
                            when (detection.type) {
                                ExtensionType.ANIME -> ExtensionCompatibilityChecker.META_ANIME_FACTORY
                                ExtensionType.MANGA -> ExtensionCompatibilityChecker.META_MANGA_FACTORY
                                ExtensionType.UNKNOWN -> ""
                            }
                        )
                    )
                    val explicitLib = meta?.get(
                        when (detection.type) {
                            ExtensionType.ANIME -> ExtensionCompatibilityChecker.META_ANIME_LIB_VERSION
                            ExtensionType.MANGA -> ExtensionCompatibilityChecker.META_MANGA_LIB_VERSION
                            ExtensionType.UNKNOWN -> ""
                        }
                    )?.toString()

                    val isNsfw = when (detection.type) {
                        ExtensionType.ANIME -> meta?.getInt(ExtensionCompatibilityChecker.META_ANIME_NSFW, 0) == 1
                        ExtensionType.MANGA -> meta?.getInt(ExtensionCompatibilityChecker.META_MANGA_NSFW, 0) == 1
                        ExtensionType.UNKNOWN -> false
                    }

                    val versionName = pkgInfo.versionName.orEmpty()
                    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pkgInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pkgInfo.versionCode.toLong()
                    }

                    val certSha = extractSigningCertSha256(pkgInfo)
                    val isApproved = approvedPackages.contains(pkgInfo.packageName)
                    val compat = checker.check(
                        extensionType = detection.type,
                        versionName = versionName,
                        classNames = classNames,
                        signingCertSha256 = certSha,
                        factoryClassNames = factoryClassNames,
                        explicitLibVersion = explicitLib
                    )

                    val existing = _extensions.value.firstOrNull { it.packageName == pkgInfo.packageName }
                    val loadStatus = when {
                        existing?.loadStatus == ExtensionLoadStatus.LOADED -> ExtensionLoadStatus.LOADED
                        !compat.isCompatible -> ExtensionLoadStatus.INCOMPATIBLE
                        else -> ExtensionLoadStatus.DISCOVERED_AWAITING_APPROVAL
                    }

                    DiscoveredExtension(
                        packageName = pkgInfo.packageName,
                        appName = appName,
                        extensionType = detection.type,
                        versionName = versionName,
                        versionCode = versionCode,
                        classNames = classNames,
                        factoryClassNames = factoryClassNames,
                        detectionBasis = detection.basis,
                        installScope = ExtensionInstallScope.SHARED_SYSTEM_APK,
                        isNsfw = isNsfw,
                        signingCertSha256 = certSha,
                        isUserApproved = isApproved,
                        compatibility = compat,
                        loadStatus = loadStatus,
                        loadedSourceNames = existing?.loadedSourceNames.orEmpty(),
                        lastError = existing?.lastError ?: if (!compat.isCompatible) compat.reason else null
                    )
                }.sortedWith(compareBy({ it.extensionType.name }, { it.appName.lowercase() }))

                Pair(packages.size, list)
            }

            val totalScanned = scanResult.first
            val discovered = scanResult.second
            _extensions.value = discovered

            val visibilityNote = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && totalScanned < MIN_EXPECTED_VISIBLE_PACKAGES -> {
                    "Package visibility may be restricted (only $totalScanned packages visible on Android ${Build.VERSION.RELEASE}). " +
                        "Verify QUERY_ALL_PACKAGES is permitted by the OS/launcher."
                }
                discovered.isEmpty() -> {
                    "Scanned $totalScanned installed packages; no shared Tachiyomi/Mihon/Aniyomi/Anikku APKs matched. " +
                        "Extensions stored privately inside another app's sandbox are not visible to PackageManager."
                }
                else -> null
            }

            publishSummary(totalScanned, discovered, visibilityNote)

            router.recordExternalDiagnostic(
                DiagnosticRecord(
                    timestampMs = startMs,
                    sourceId = null,
                    sourceName = null,
                    extensionPackage = null,
                    apiVersion = null,
                    operation = "discoverInstalledExtensions (scanned=$totalScanned)",
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    resultCount = discovered.size,
                    failureReason = visibilityNote,
                    succeeded = true
                )
            )
        } catch (t: Throwable) {
            router.recordExternalDiagnostic(
                DiagnosticRecord(
                    timestampMs = startMs,
                    sourceId = null,
                    sourceName = null,
                    extensionPackage = null,
                    apiVersion = null,
                    operation = "discoverInstalledExtensions",
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    errorCategory = t::class.java.simpleName,
                    failureReason = t.message ?: "Failed to scan installed packages",
                    succeeded = false
                )
            )
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun approveAndLoad(packageName: String) = mutex.withLock {
        val current = _extensions.value.firstOrNull { it.packageName == packageName } ?: return@withLock
        val pkgInfo = packageInfoCache[packageName] ?: return@withLock

        approvedPackages.add(packageName)
        val approvedExt = current.copy(
            isUserApproved = true,
            loadStatus = ExtensionLoadStatus.LOADING,
            lastError = null
        )
        replaceExtension(approvedExt)

        val startMs = System.currentTimeMillis()
        val appInfo = pkgInfo.applicationInfo
        if (appInfo == null) {
            replaceExtension(
                approvedExt.copy(
                    loadStatus = ExtensionLoadStatus.FAILED,
                    lastError = "ApplicationInfo missing for $packageName"
                )
            )
            publishSummary(_scanSummary.value.totalPackagesScanned, _extensions.value, _scanSummary.value.packageVisibilityNote)
            return@withLock
        }

        val result = withContext(Dispatchers.IO) {
            loader.load(
                extension = approvedExt,
                apkPath = appInfo.sourceDir,
                nativeLibDir = appInfo.nativeLibraryDir
            )
        }

        when (result) {
            is SourceResult.Success -> {
                registry.unregisterByPackage(packageName)
                val loadedNames = mutableListOf<String>()
                for (animeProvider in result.data.animeProviders) {
                    if (registry.registerAnime(animeProvider)) {
                        loadedNames += animeProvider.descriptor.name
                    }
                }
                for (mangaProvider in result.data.mangaProviders) {
                    if (registry.registerManga(mangaProvider)) {
                        loadedNames += mangaProvider.descriptor.name
                    }
                }
                replaceExtension(
                    approvedExt.copy(
                        loadStatus = ExtensionLoadStatus.LOADED,
                        loadedSourceNames = loadedNames,
                        lastError = null
                    )
                )
                router.recordExternalDiagnostic(
                    DiagnosticRecord(
                        timestampMs = startMs,
                        sourceId = null,
                        sourceName = loadedNames.joinToString(", "),
                        extensionPackage = packageName,
                        apiVersion = approvedExt.compatibility.parsedLibVersion,
                        operation = "loadExtension",
                        durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                        resultCount = loadedNames.size,
                        succeeded = true
                    )
                )
            }
            is SourceResult.Failure -> {
                replaceExtension(
                    approvedExt.copy(
                        loadStatus = if (approvedExt.compatibility.isCompatible) {
                            ExtensionLoadStatus.FAILED
                        } else {
                            ExtensionLoadStatus.INCOMPATIBLE
                        },
                        lastError = result.error.message
                    )
                )
                router.recordExternalDiagnostic(
                    DiagnosticRecord(
                        timestampMs = startMs,
                        sourceId = null,
                        sourceName = null,
                        extensionPackage = packageName,
                        apiVersion = approvedExt.compatibility.parsedLibVersion,
                        operation = "loadExtension",
                        durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                        errorCategory = result.error.category.name,
                        failureReason = result.error.message,
                        succeeded = false
                    )
                )
            }
        }
        publishSummary(_scanSummary.value.totalPackagesScanned, _extensions.value, _scanSummary.value.packageVisibilityNote)
    }

    suspend fun unload(packageName: String) = mutex.withLock {
        approvedPackages.remove(packageName)
        registry.unregisterByPackage(packageName)
        val existing = _extensions.value.firstOrNull { it.packageName == packageName } ?: return@withLock
        replaceExtension(
            existing.copy(
                isUserApproved = false,
                loadStatus = if (existing.compatibility.isCompatible) {
                    ExtensionLoadStatus.DISCOVERED_AWAITING_APPROVAL
                } else {
                    ExtensionLoadStatus.INCOMPATIBLE
                },
                loadedSourceNames = emptyList()
            )
        )
        publishSummary(_scanSummary.value.totalPackagesScanned, _extensions.value, _scanSummary.value.packageVisibilityNote)
    }

    private fun publishSummary(
        totalPackagesScanned: Int,
        extensions: List<DiscoveredExtension>,
        visibilityNote: String?
    ) {
        val registeredCount = registry.snapshot.value.allDescriptors.size
        _scanSummary.value = ExtensionScanSummary(
            totalPackagesScanned = totalPackagesScanned,
            detectedPackages = extensions.size,
            compatibleExtensions = extensions.count { it.compatibility.isCompatible },
            loadedExtensions = extensions.count { it.loadStatus == ExtensionLoadStatus.LOADED },
            registeredSources = registeredCount,
            packageVisibilityNote = visibilityNote
        )
    }

    private fun replaceExtension(updated: DiscoveredExtension) {
        _extensions.value = _extensions.value.map {
            if (it.packageName == updated.packageName) updated else it
        }
    }

    @Suppress("DEPRECATION")
    private fun queryInstalledPackages(pm: PackageManager): List<PackageInfo> {
        val flags = PackageManager.GET_META_DATA or
            PackageManager.GET_CONFIGURATIONS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getInstalledPackages(flags)
        }
    }

    private data class DetectionMatch(
        val type: ExtensionType,
        val basis: String
    )

    /**
     * Checks ecosystem conventions separately for Aniyomi/Anikku anime extensions and
     * Mihon/Tachiyomi manga extensions:
     * 1. `<uses-feature>` (`tachiyomi.animeextension` / `tachiyomi.extension`)
     * 2. `<meta-data>` (`*.class` / `*.factory`)
     * 3. Known package-name prefixes (`eu.kanade.tachiyomi.animeextension.*`, `eu.kanade.tachiyomi.extension.*`, etc.)
     */
    private fun detectExtension(pkgInfo: PackageInfo): DetectionMatch? {
        val features = pkgInfo.reqFeatures.orEmpty()
        val meta = pkgInfo.applicationInfo?.metaData
        val pkgName = pkgInfo.packageName

        val hasAnimeFeature = features.any { it.name == ExtensionCompatibilityChecker.FEATURE_ANIME_EXTENSION }
        val hasMangaFeature = features.any { it.name == ExtensionCompatibilityChecker.FEATURE_MANGA_EXTENSION }
        if (hasAnimeFeature) {
            return DetectionMatch(ExtensionType.ANIME, "feature:${ExtensionCompatibilityChecker.FEATURE_ANIME_EXTENSION}")
        }
        if (hasMangaFeature) {
            return DetectionMatch(ExtensionType.MANGA, "feature:${ExtensionCompatibilityChecker.FEATURE_MANGA_EXTENSION}")
        }

        if (meta != null) {
            when {
                !meta.getString(ExtensionCompatibilityChecker.META_ANIME_CLASS).isNullOrBlank() ->
                    return DetectionMatch(ExtensionType.ANIME, "meta:${ExtensionCompatibilityChecker.META_ANIME_CLASS}")
                !meta.getString(ExtensionCompatibilityChecker.META_ANIME_FACTORY).isNullOrBlank() ->
                    return DetectionMatch(ExtensionType.ANIME, "meta:${ExtensionCompatibilityChecker.META_ANIME_FACTORY}")
                !meta.getString(ExtensionCompatibilityChecker.META_MANGA_CLASS).isNullOrBlank() ->
                    return DetectionMatch(ExtensionType.MANGA, "meta:${ExtensionCompatibilityChecker.META_MANGA_CLASS}")
                !meta.getString(ExtensionCompatibilityChecker.META_MANGA_FACTORY).isNullOrBlank() ->
                    return DetectionMatch(ExtensionType.MANGA, "meta:${ExtensionCompatibilityChecker.META_MANGA_FACTORY}")
            }
        }

        if (ExtensionCompatibilityChecker.ANIME_PACKAGE_PREFIXES.any { pkgName.startsWith(it) }) {
            return DetectionMatch(ExtensionType.ANIME, "pkg:$pkgName")
        }
        if (ExtensionCompatibilityChecker.MANGA_PACKAGE_PREFIXES.any { pkgName.startsWith(it) }) {
            return DetectionMatch(ExtensionType.MANGA, "pkg:$pkgName")
        }

        return null
    }

    private fun splitMetaList(raw: String?): List<String> =
        raw?.split(";")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    @Suppress("DEPRECATION")
    private fun extractSigningCertSha256(pkgInfo: PackageInfo): String? {
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo ?: return null
            val signers = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            signers.firstOrNull()?.toByteArray()
        } else {
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    companion object {
        private const val MIN_EXPECTED_VISIBLE_PACKAGES = 15
    }
}
