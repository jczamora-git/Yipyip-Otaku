package com.jeiziproductions.yipyip.otaku.core.model

enum class ExtensionType {
    ANIME,
    MANGA,
    UNKNOWN
}

enum class CompatibilityStatus {
    COMPATIBLE,
    INCOMPATIBLE_API_VERSION,
    MISSING_METADATA,
    MISSING_RUNTIME_DEPENDENCY,
    UNSUPPORTED_ECOSYSTEM,
    SIGNATURE_UNVERIFIED
}

enum class ExtensionLoadStatus {
    DISCOVERED_AWAITING_APPROVAL,
    INCOMPATIBLE,
    LOADING,
    LOADED,
    FAILED
}

data class ExtensionCompatibilityReport(
    val status: CompatibilityStatus,
    val isCompatible: Boolean,
    val reason: String,
    val parsedLibVersion: String?,
    val supportedVersionRange: String,
    val missingRuntimeClasses: List<String> = emptyList()
)

enum class ExtensionInstallScope {
    SHARED_SYSTEM_APK,
    PRIVATE_APP_INTERNAL
}

data class ExtensionScanSummary(
    val totalPackagesScanned: Int = 0,
    val detectedPackages: Int = 0,
    val compatibleExtensions: Int = 0,
    val loadedExtensions: Int = 0,
    val registeredSources: Int = 0,
    val packageVisibilityNote: String? = null
)

data class DiscoveredExtension(
    val packageName: String,
    val appName: String,
    val extensionType: ExtensionType,
    val versionName: String,
    val versionCode: Long,
    val classNames: List<String>,
    val factoryClassNames: List<String> = emptyList(),
    val detectionBasis: String = "",
    val installScope: ExtensionInstallScope = ExtensionInstallScope.SHARED_SYSTEM_APK,
    val isNsfw: Boolean,
    val signingCertSha256: String?,
    val isUserApproved: Boolean,
    val compatibility: ExtensionCompatibilityReport,
    val loadStatus: ExtensionLoadStatus,
    val loadedSourceNames: List<String> = emptyList(),
    val lastError: String? = null
) {
    val allEntryClasses: List<String>
        get() = (classNames + factoryClassNames).distinct()
}
