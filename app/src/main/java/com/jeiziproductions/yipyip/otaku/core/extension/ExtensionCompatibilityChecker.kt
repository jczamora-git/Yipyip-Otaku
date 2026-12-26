package com.jeiziproductions.yipyip.otaku.core.extension

import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionCompatibilityReport
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionType

/**
 * Validates extension manifest metadata, library API version compatibility, signing certificate
 * presence, and whether required host runtime ABI classes are actually available.
 */
class ExtensionCompatibilityChecker(
    private val classExists: (String) -> Boolean = ::defaultClassExists
) {
    fun check(
        extensionType: ExtensionType,
        versionName: String,
        classNames: List<String>,
        signingCertSha256: String?,
        factoryClassNames: List<String> = emptyList(),
        explicitLibVersion: String? = null
    ): ExtensionCompatibilityReport {
        val supportedRange = when (extensionType) {
            ExtensionType.ANIME -> "$ANIME_LIB_VERSION_MIN..$ANIME_LIB_VERSION_MAX"
            ExtensionType.MANGA -> "$MANGA_LIB_VERSION_MIN..$MANGA_LIB_VERSION_MAX"
            ExtensionType.UNKNOWN -> "unsupported"
        }

        if (extensionType == ExtensionType.UNKNOWN) {
            return ExtensionCompatibilityReport(
                status = CompatibilityStatus.UNSUPPORTED_ECOSYSTEM,
                isCompatible = false,
                reason = "Package does not declare tachiyomi.animeextension or tachiyomi.extension feature or metadata.",
                parsedLibVersion = null,
                supportedVersionRange = supportedRange
            )
        }

        val parsedVersion = explicitLibVersion?.takeIf { it.isNotBlank() }
            ?: parseLibVersion(extensionType, versionName)

        if (classNames.isEmpty() && factoryClassNames.isEmpty()) {
            return ExtensionCompatibilityReport(
                status = CompatibilityStatus.MISSING_METADATA,
                isCompatible = false,
                reason = "Missing extension entry-point metadata (expected .class or .factory).",
                parsedLibVersion = parsedVersion,
                supportedVersionRange = supportedRange
            )
        }

        if (signingCertSha256.isNullOrBlank()) {
            return ExtensionCompatibilityReport(
                status = CompatibilityStatus.SIGNATURE_UNVERIFIED,
                isCompatible = false,
                reason = "APK signing certificate could not be verified.",
                parsedLibVersion = parsedVersion,
                supportedVersionRange = supportedRange
            )
        }

        if (!isLibVersionSupported(extensionType, parsedVersion)) {
            return ExtensionCompatibilityReport(
                status = CompatibilityStatus.INCOMPATIBLE_API_VERSION,
                isCompatible = false,
                reason = "Extension API version '${parsedVersion ?: "unknown"}' (from '$versionName') is outside supported range $supportedRange.",
                parsedLibVersion = parsedVersion,
                supportedVersionRange = supportedRange
            )
        }

        val requiredClasses = when (extensionType) {
            ExtensionType.ANIME -> REQUIRED_ANIME_RUNTIME_CLASSES
            ExtensionType.MANGA -> REQUIRED_MANGA_RUNTIME_CLASSES
            ExtensionType.UNKNOWN -> emptyList()
        }

        val missing = requiredClasses.filterNot { classExists(it) }
        if (missing.isNotEmpty()) {
            return ExtensionCompatibilityReport(
                status = CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY,
                isCompatible = false,
                reason = "Host runtime does not yet provide required extension ABI classes: ${missing.joinToString(", ")}.",
                parsedLibVersion = parsedVersion,
                supportedVersionRange = supportedRange,
                missingRuntimeClasses = missing
            )
        }

        return ExtensionCompatibilityReport(
            status = CompatibilityStatus.COMPATIBLE,
            isCompatible = true,
            reason = "Compatible metadata, API version ($parsedVersion), signing cert, and runtime ABI.",
            parsedLibVersion = parsedVersion,
            supportedVersionRange = supportedRange
        )
    }

    fun parseLibVersion(extensionType: ExtensionType, versionName: String): String? {
        val trimmed = versionName.trim()
        if (trimmed.isEmpty()) return null
        return when (extensionType) {
            ExtensionType.ANIME -> {
                // Aniyomi/Anikku format: "<libVersion>.<extVersion>", e.g. "16.3" -> "16"
                val candidate = trimmed.substringBefore('.')
                candidate.takeIf { it.toIntOrNull() != null }
            }
            ExtensionType.MANGA -> {
                // Mihon/Tachiyomi format: "<major>.<minor>.<patch>", e.g. "1.4.25" -> "1.4"
                val parts = trimmed.split('.')
                if (parts.size >= 2 && parts[0].toIntOrNull() != null && parts[1].toIntOrNull() != null) {
                    "${parts[0]}.${parts[1]}"
                } else {
                    null
                }
            }
            ExtensionType.UNKNOWN -> null
        }
    }

    private fun isLibVersionSupported(extensionType: ExtensionType, parsed: String?): Boolean {
        if (parsed == null) return false
        return when (extensionType) {
            ExtensionType.ANIME -> {
                val major = parsed.toIntOrNull() ?: return false
                major in ANIME_LIB_VERSION_MIN..ANIME_LIB_VERSION_MAX
            }
            ExtensionType.MANGA -> {
                val numeric = parsed.toDoubleOrNull() ?: return false
                numeric >= MANGA_LIB_VERSION_MIN && numeric <= MANGA_LIB_VERSION_MAX
            }
            ExtensionType.UNKNOWN -> false
        }
    }

    companion object {
        const val FEATURE_ANIME_EXTENSION = "tachiyomi.animeextension"
        const val FEATURE_MANGA_EXTENSION = "tachiyomi.extension"

        const val META_ANIME_CLASS = "tachiyomi.animeextension.class"
        const val META_ANIME_FACTORY = "tachiyomi.animeextension.factory"
        const val META_ANIME_LIB_VERSION = "tachiyomi.animeextension.lib"
        const val META_ANIME_NSFW = "tachiyomi.animeextension.nsfw"

        const val META_MANGA_CLASS = "tachiyomi.extension.class"
        const val META_MANGA_FACTORY = "tachiyomi.extension.factory"
        const val META_MANGA_LIB_VERSION = "tachiyomi.extension.lib"
        const val META_MANGA_NSFW = "tachiyomi.extension.nsfw"

        val ANIME_PACKAGE_PREFIXES = listOf(
            "eu.kanade.tachiyomi.animeextension.",
            "tachiyomi.animeextension."
        )

        val MANGA_PACKAGE_PREFIXES = listOf(
            "eu.kanade.tachiyomi.extension.",
            "tachiyomi.extension."
        )

        // Anikku targets ext-lib 16; upstream Aniyomi v0.18.2+ targets ext-lib 17.
        const val ANIME_LIB_VERSION_MIN = 12
        const val ANIME_LIB_VERSION_MAX = 16

        // Mihon/Tachiyomi manga ext-lib bounds.
        const val MANGA_LIB_VERSION_MIN = 1.3
        const val MANGA_LIB_VERSION_MAX = 1.6

        val REQUIRED_ANIME_RUNTIME_CLASSES = listOf(
            "eu.kanade.tachiyomi.animesource.AnimeSource",
            "eu.kanade.tachiyomi.animesource.AnimeCatalogueSource",
            "eu.kanade.tachiyomi.network.NetworkHelper",
            "uy.kohesive.injekt.Injekt"
        )

        val REQUIRED_MANGA_RUNTIME_CLASSES = listOf(
            "eu.kanade.tachiyomi.source.Source",
            "eu.kanade.tachiyomi.source.CatalogueSource",
            "eu.kanade.tachiyomi.network.NetworkHelper",
            "uy.kohesive.injekt.Injekt"
        )

        private fun defaultClassExists(className: String): Boolean {
            return try {
                Class.forName(className, false, ExtensionCompatibilityChecker::class.java.classLoader)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
