package com.jeiziproductions.yipyip.otaku.core.cloudstream

import android.content.Context
import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import dalvik.system.PathClassLoader
import java.io.File
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Isolated host engine adapter modeled after upstream CloudStream's `PluginManager` lifecycle
 * (`recloudstream/cloudstream`, GPL-3.0) without importing CloudStream UI, navigation, or player screens.
 *
 * Lifecycle fidelity:
 * - Copies `.cs3` archive to a read-only file before `DexClassLoader` (Android 14+ requirement).
 * - Sets `__filename` on the plugin instance prior to `load(...)`, matching upstream `PluginManager`.
 * - Verifies `APIHolder.INSTANCE.allProviders` as a live `MutableList` before reporting loader readiness.
 * - Tracks registered `MainAPI` instances by object identity (`===`), not `equals`/`hashCode`.
 * - Cleans up via `beforeUnload()`, synchronized removal from `APIHolder.allProviders`, and cache deletion.
 */
class CloudStreamEngineAdapter(
    private val context: Context
) {
    data class LoadedPluginHandle(
        val internalName: String,
        val pluginInstance: Any,
        val rawProviders: List<Any>,
        val providers: List<AnimeSourceProvider>,
        val readOnlyArchive: File
    )

    private val handles = LinkedHashMap<String, LoadedPluginHandle>()

    @Volatile private var selfTestCompleted = false
    @Volatile private var cachedLoaderVerified = false
    @Volatile private var cachedReflectionOk = false
    @Volatile private var cachedMainApiOk = false
    @Volatile private var cachedNotes: List<String> = emptyList()

    private val readonlyDir: File by lazy {
        File(context.cacheDir, "cs3_readonly").apply { mkdirs() }
    }

    /**
     * Reports real engine readiness rather than relying solely on `Class.forName`.
     * `pluginLoaderInitialized` is `true` only when `APIHolder.INSTANCE.allProviders` resolves
     * to a live mutable list on the current classpath.
     */
    fun getEngineStatus(registeredProviderCount: Int): CloudStreamEngineStatus {
        val missing = REQUIRED_ENGINE_CLASSES.filterNot { classExists(it) }
        val runtimeAvailable = missing.isEmpty()

        // Run one-time initialization checks so a poisoned <clinit> is never retried repeatedly.
        if (!selfTestCompleted) {
            synchronized(this) {
                if (!selfTestCompleted) {
                    val notes = mutableListOf<String>()
                    if (runtimeAvailable) {
                        try {
                            val apiHolder = getApiHolderInstance()
                            cachedLoaderVerified = getAllProvidersMutableList(apiHolder) != null
                            if (!cachedLoaderVerified) {
                                notes += "APIHolder.INSTANCE.allProviders did not resolve to a MutableList."
                            }
                        } catch (t: Throwable) {
                            cachedLoaderVerified = false
                            notes += "APIHolder init failed: ${describeFailure(t)}"
                        }

                        // Exercise real kotlin-reflect behavior (not just Class.forName)
                        try {
                            val memberCount = LoadedPluginHandle::class.members.size
                            cachedReflectionOk = memberCount > 0
                            if (!cachedReflectionOk) {
                                notes += "kotlin-reflect returned 0 members for LoadedPluginHandle."
                            }
                        } catch (t: Throwable) {
                            cachedReflectionOk = false
                            notes += "kotlin-reflect self-test FAILED (cl=${javaClass.classLoader?.javaClass?.simpleName}): ${describeFailure(t)}"
                        }

                        // Initialize MainAPIKt once (initialize=true) to capture FIRST <clinit> failure directly
                        try {
                            Class.forName("com.lagradost.cloudstream3.MainAPIKt", true, javaClass.classLoader)
                            cachedMainApiOk = true
                        } catch (t: Throwable) {
                            cachedMainApiOk = false
                            notes += "MainAPIKt <clinit> FAILED (cl=${javaClass.classLoader?.javaClass?.simpleName}): ${describeFailure(t)}"
                        }
                    } else {
                        notes += "CloudStream runtime classes are absent from the compiled APK classpath. " +
                            "Verify Gradle/JitPack synced com.github.recloudstream.cloudstream:library-android:4.9.1."
                    }
                    cachedNotes = notes
                    selfTestCompleted = true
                }
            }
        }

        val hint = cachedNotes.joinToString("\n").takeIf { it.isNotBlank() }
        return CloudStreamEngineStatus(
            hostRuntimeAvailable = runtimeAvailable,
            kotlinReflectionFunctional = cachedReflectionOk,
            pluginLoaderInitialized = cachedLoaderVerified,
            mainApiInitialized = cachedMainApiOk,
            registeredProviders = registeredProviderCount,
            missingComponents = missing,
            diagnosticHint = hint
        )
    }

    fun isHostRuntimeAvailable(): Boolean = REQUIRED_ENGINE_CLASSES.all { classExists(it) }

    fun loadPlugin(
        plugin: CloudStreamPluginEntry,
        userApproved: Boolean
    ): SourceResult<LoadedPluginHandle> {
        if (!userApproved) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = "Plugin '${plugin.internalName}' requires explicit user approval before loading."
                )
            )
        }

        val compat = plugin.compatibility
        if (compat == null || !compat.isCompatible) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = compat?.reason ?: "Plugin '${plugin.internalName}' has not passed compatibility checks."
                )
            )
        }

        val manifest = plugin.manifest
        val pluginClassName = manifest?.pluginClassName
        if (pluginClassName.isNullOrBlank()) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = "Plugin manifest is missing pluginClassName."
                )
            )
        }

        if (manifest.requiresResources) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = "Plugin '${plugin.name}' requires Android resources (requiresResources=true), " +
                        "which are not yet mounted by CloudStreamEngineAdapter."
                )
            )
        }

        val localPath = plugin.localFilePath
        if (localPath.isNullOrBlank()) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.NOT_FOUND,
                    message = "Downloaded .cs3 file missing for '${plugin.internalName}'."
                )
            )
        }

        val sourceFile = File(localPath)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.NOT_FOUND,
                    message = "Downloaded .cs3 file does not exist or is empty: ${sourceFile.name}"
                )
            )
        }

        val readOnlyFile = File(readonlyDir, sourceFile.name)
        return try {
            if (readOnlyFile.exists()) {
                readOnlyFile.setWritable(true)
                readOnlyFile.delete()
            }
            sourceFile.copyTo(readOnlyFile, overwrite = true)
            readOnlyFile.setReadOnly()

            // Mirror official CloudStream PluginManager: PathClassLoader(pluginFilePath, context.classLoader)
            val classLoader = PathClassLoader(
                readOnlyFile.absolutePath,
                context.classLoader
            )

            val apiHolderObj = getApiHolderInstance()
            val allProvidersList = getAllProvidersMutableList(apiHolderObj)
                ?: return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.RUNTIME_LINKAGE,
                        message = "APIHolder.INSTANCE.allProviders is unavailable."
                    )
                )

            val beforeSet = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
            synchronized(allProvidersList) {
                beforeSet.addAll(allProvidersList)
            }

            val pluginClass = Class.forName(pluginClassName, true, classLoader)
            val pluginInstance = pluginClass.getDeclaredConstructor().newInstance()

            // Mirror upstream PluginManager: assign __filename before calling load(...)
            assignPluginFilename(pluginInstance, sourceFile.absolutePath)

            invokePluginLoad(pluginInstance)

            val registered = synchronized(allProvidersList) {
                allProvidersList.filter { it !in beforeSet }
            }

            if (registered.isEmpty()) {
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.PROVIDER_CRASH,
                        message = "Plugin '${plugin.name}' initialized ($pluginClassName) but registered 0 MainAPI providers in APIHolder."
                    )
                )
            }

            val adapted = registered.map { raw ->
                CloudStreamAnimeAdapter(
                    delegate = raw,
                    pluginInternalName = plugin.internalName,
                    apiVersion = plugin.apiVersion
                )
            }

            val handle = LoadedPluginHandle(
                internalName = plugin.internalName,
                pluginInstance = pluginInstance,
                rawProviders = registered,
                providers = adapted,
                readOnlyArchive = readOnlyFile
            )
            handles[plugin.internalName] = handle
            SourceResult.Success(handle)
        } catch (t: Throwable) {
            runCatching {
                readOnlyFile.setWritable(true)
                readOnlyFile.delete()
            }
            SourceResult.Failure(SourceErrorMapper.map(t))
        }
    }

    fun unloadPlugin(internalName: String): Boolean {
        val handle = handles.remove(internalName) ?: return false
        runCatching {
            val beforeUnload = handle.pluginInstance::class.java.methods.firstOrNull {
                it.name == "beforeUnload" && it.parameterCount == 0
            }
            beforeUnload?.invoke(handle.pluginInstance)
        }
        runCatching {
            val apiHolderObj = getApiHolderInstance()
            val list = getAllProvidersMutableList(apiHolderObj)
            if (list != null) {
                synchronized(list) {
                    list.removeAll { existing -> handle.rawProviders.any { it === existing } }
                }
            }
        }
        runCatching {
            handle.readOnlyArchive.setWritable(true)
            handle.readOnlyArchive.delete()
        }
        return true
    }

    private fun assignPluginFilename(pluginInstance: Any, path: String) {
        var current: Class<*>? = pluginInstance::class.java
        while (current != null && current != Any::class.java) {
            try {
                val field = current.getDeclaredField("__filename")
                field.isAccessible = true
                field.set(pluginInstance, path)
                return
            } catch (_: NoSuchFieldException) {
                current = current.superclass
            }
        }
    }

    private fun invokePluginLoad(pluginInstance: Any) {
        val cls = pluginInstance::class.java
        val loadWithContext = cls.methods.firstOrNull {
            it.name == "load" && it.parameterCount == 1 &&
                Context::class.java.isAssignableFrom(it.parameterTypes[0])
        }
        if (loadWithContext != null) {
            loadWithContext.invoke(pluginInstance, context)
            return
        }
        val loadNoArg = cls.methods.firstOrNull {
            it.name == "load" && it.parameterCount == 0
        }
        if (loadNoArg != null) {
            loadNoArg.invoke(pluginInstance)
            return
        }
        throw NoSuchMethodException("Neither load(Context) nor load() found on ${cls.name}")
    }

    private fun getApiHolderInstance(): Any {
        val holderClass = Class.forName("com.lagradost.cloudstream3.APIHolder", false, javaClass.classLoader)
        return holderClass.getField("INSTANCE").get(null)
            ?: throw IllegalStateException("APIHolder.INSTANCE is null")
    }

    @Suppress("UNCHECKED_CAST")
    private fun getAllProvidersMutableList(apiHolder: Any): MutableList<Any>? {
        val method = apiHolder::class.java.methods.firstOrNull {
            it.name == "getAllProviders" && it.parameterCount == 0
        }
        return method?.invoke(apiHolder) as? MutableList<Any>
    }

    private fun describeFailure(t: Throwable): String {
        val parts = mutableListOf<String>()
        var cur: Throwable? = t
        while (cur != null && parts.size < 4) {
            parts += "${cur::class.java.simpleName}: ${cur.message ?: "no message"}"
            cur = when (cur) {
                is ExceptionInInitializerError -> cur.exception
                else -> cur.cause
            }?.takeIf { next -> next !== cur }
        }
        val frame = t.stackTrace.firstOrNull()?.let { " @ ${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }.orEmpty()
        return parts.joinToString(" -> ") + frame
    }

    private fun classExists(className: String): Boolean = try {
        Class.forName(className, false, javaClass.classLoader)
        true
    } catch (_: Throwable) {
        false
    }

    companion object {
        val REQUIRED_ENGINE_CLASSES = listOf(
            "com.lagradost.cloudstream3.MainAPI",
            "com.lagradost.cloudstream3.MainAPIKt",
            "com.lagradost.cloudstream3.APIHolder",
            "com.lagradost.cloudstream3.plugins.BasePlugin",
            "com.lagradost.cloudstream3.plugins.Plugin",
            "com.lagradost.cloudstream3.plugins.CloudstreamPlugin",
            "com.lagradost.cloudstream3.utils.ExtractorLink",
            "kotlin.reflect.jvm.internal.ReflectionFactoryImpl",
            "org.mozilla.javascript.Context"
        )
    }
}
