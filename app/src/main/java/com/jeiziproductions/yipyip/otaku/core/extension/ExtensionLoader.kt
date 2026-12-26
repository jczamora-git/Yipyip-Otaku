package com.jeiziproductions.yipyip.otaku.core.extension

import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.DiscoveredExtension
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionType
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.jeiziproductions.yipyip.otaku.core.provider.MangaSourceProvider
import dalvik.system.PathClassLoader

/**
 * Safely instantiates source implementations from explicitly user-approved, compatible extension APKs
 * using [PathClassLoader]. All reflection and JVM linkage errors are isolated and returned as
 * typed [SourceResult.Failure] values.
 */
class ExtensionLoader {

    data class LoadBundle(
        val animeProviders: List<AnimeSourceProvider> = emptyList(),
        val mangaProviders: List<MangaSourceProvider> = emptyList()
    )

    fun load(
        extension: DiscoveredExtension,
        apkPath: String,
        nativeLibDir: String?
    ): SourceResult<LoadBundle> {
        if (!extension.isUserApproved) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = "Extension '${extension.packageName}' has not been explicitly approved by the user."
                )
            )
        }

        if (!extension.compatibility.isCompatible) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = extension.compatibility.reason
                )
            )
        }

        return try {
            val classLoader = PathClassLoader(
                apkPath,
                nativeLibDir,
                ExtensionLoader::class.java.classLoader
            )

            val animeProviders = mutableListOf<AnimeSourceProvider>()
            val mangaProviders = mutableListOf<MangaSourceProvider>()

            for (rawName in extension.allEntryClasses) {
                val resolvedName = if (rawName.startsWith(".")) {
                    extension.packageName + rawName
                } else {
                    rawName
                }

                val clazz = Class.forName(resolvedName, false, classLoader)
                val instance = clazz.getDeclaredConstructor().newInstance()

                when (extension.extensionType) {
                    ExtensionType.ANIME -> {
                        val instances = expandFactory(instance, "createSources")
                        for (src in instances) {
                            animeProviders += AniyomiAnimeExtensionAdapter(
                                delegate = src,
                                extensionPackage = extension.packageName,
                                apiVersion = extension.compatibility.parsedLibVersion ?: extension.versionName
                            )
                        }
                    }
                    ExtensionType.MANGA -> {
                        val instances = expandFactory(instance, "createSources")
                        for (src in instances) {
                            mangaProviders += MihonMangaExtensionAdapter(
                                delegate = src,
                                extensionPackage = extension.packageName,
                                apiVersion = extension.compatibility.parsedLibVersion ?: extension.versionName
                            )
                        }
                    }
                    ExtensionType.UNKNOWN -> Unit
                }
            }

            if (animeProviders.isEmpty() && mangaProviders.isEmpty()) {
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                        message = "No source instances were produced by '${extension.packageName}'."
                    )
                )
            }

            SourceResult.Success(
                LoadBundle(
                    animeProviders = animeProviders,
                    mangaProviders = mangaProviders
                )
            )
        } catch (t: Throwable) {
            SourceResult.Failure(SourceErrorMapper.map(t))
        }
    }

    private fun expandFactory(instance: Any, methodName: String): List<Any> {
        val factoryMethod = instance::class.java.methods.firstOrNull {
            it.name == methodName && it.parameterCount == 0
        }
        return if (factoryMethod != null) {
            val result = factoryMethod.invoke(instance)
            if (result is Collection<*>) result.filterNotNull() else listOf(instance)
        } else {
            listOf(instance)
        }
    }
}
