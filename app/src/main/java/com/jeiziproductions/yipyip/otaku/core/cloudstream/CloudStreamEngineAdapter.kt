package com.jeiziproductions.yipyip.otaku.core.cloudstream

import android.content.Context
import android.os.Build
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.utils.ExtractorApi
import com.lagradost.cloudstream3.utils.extractorApis
import dalvik.system.PathClassLoader
import java.io.File
import java.util.Collections
import java.util.IdentityHashMap
import java.util.ServiceLoader

/**
 * Typed host engine adapter modeled after upstream CloudStream's `PluginManager`
 * (`recloudstream/cloudstream`, GPL-3.0) without importing CloudStream UI or player screens.
 *
 * - Uses direct typed `APIHolder`, `BasePlugin`/`Plugin`, `MainAPI`, and `extractorApis` calls.
 * - Uses reflection ONLY where dynamic `.cs3` entry-class instantiation genuinely requires it.
 * - Performs transactional loading with rollback of partial `MainAPI` and `ExtractorApi` registrations.
 * - Prevents duplicate plugin initialization and cleans up via `beforeUnload()` and identity removal.
 */
class CloudStreamEngineAdapter(
    private val context: Context
) {
    data class LoadedPluginHandle(
        val pluginKey: String,
        val internalName: String,
        val pluginInstance: BasePlugin,
        val rawProviders: List<MainAPI>,
        val rawExtractors: List<ExtractorApi>,
        val providers: List<AnimeSourceProvider>,
        val readOnlyArchive: File
    )

    private val handlesLock = Any()
    private val handles = LinkedHashMap<String, LoadedPluginHandle>()

    @Volatile private var selfTestCompleted = false
    @Volatile private var cachedCryptoDepOk = false
    @Volatile private var cachedCryptoProviderOk = false
    @Volatile private var cachedCryptoSelfTestOk = false
    @Volatile private var cachedLoaderVerified = false
    @Volatile private var cachedReflectionOk = false
    @Volatile private var cachedMainApiOk = false
    @Volatile private var cachedExtractorOk = false
    @Volatile private var cachedNotes: List<String> = emptyList()

    private val readonlyDir: File by lazy {
        File(context.cacheDir, "cs3_readonly").apply { mkdirs() }
    }

    fun getEngineStatus(registeredProviderCount: Int): CloudStreamEngineStatus {
        val missing = REQUIRED_ENGINE_CLASSES.filterNot { classExists(it) }
        val missingKotlin = REQUIRED_KOTLIN_RUNTIME_CLASSES.filterNot { classExists(it) }
        val kotlinRuntimePresent = missingKotlin.isEmpty()
        val runtimeAvailable = missing.isEmpty()

        // One-time initialization checks so a poisoned <clinit> is never retried repeatedly.
        if (!selfTestCompleted) {
            synchronized(this) {
                if (!selfTestCompleted) {
                    val notes = mutableListOf<String>()
                    if (runtimeAvailable) {
                        // 1. Register cryptography-kotlin JDK provider explicitly when ServiceLoader
                        // cannot read META-INF/services (e.g. Kodok InMemoryDexClassLoader).
                        val cryptoResult = ensureCryptographyProviderRegistered(javaClass.classLoader)
                        cachedCryptoDepOk = cryptoResult.dependencyAvailable
                        cachedCryptoProviderOk = cryptoResult.providerRegistered
                        cachedCryptoSelfTestOk = cryptoResult.selfTestPassed
                        cryptoResult.note?.let { notes += it }

                        try {
                            APIHolder.allProviders.size
                            cachedLoaderVerified = true
                        } catch (t: Throwable) {
                            cachedLoaderVerified = false
                            notes += "APIHolder init failed: ${describeFailure(t)}"
                        }

                        try {
                            extractorApis.size
                            cachedExtractorOk = true
                        } catch (t: Throwable) {
                            cachedExtractorOk = false
                            notes += "extractorApis init failed: ${describeFailure(t)}"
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

                        // Initialize MainAPIKt once to capture FIRST <clinit> failure directly
                        try {
                            Class.forName("com.lagradost.cloudstream3.MainAPIKt", true, javaClass.classLoader)
                            cachedMainApiOk = true
                        } catch (t: Throwable) {
                            cachedMainApiOk = false
                            notes += "MainAPIKt <clinit> FAILED (cl=${javaClass.classLoader?.javaClass?.simpleName}): ${describeFailure(t)}"
                        }
                    } else {
                        notes += "Required CloudStream or Kotlin runtime classes are absent: ${missing.joinToString(", ")}. " +
                            "If this is a release build, verify isMinifyEnabled = false (R8 strips dynamic plugin symbols such as kotlin.collections.SetsKt)."
                    }
                    cachedNotes = notes
                    selfTestCompleted = true
                }
            }
        }

        val extractorCount = if (cachedExtractorOk) {
            synchronized(handlesLock) { handles.values.sumOf { it.rawExtractors.size } }
        } else {
            0
        }

        val clName = javaClass.classLoader?.javaClass?.simpleName ?: "unknown"
        val clChain = buildClassLoaderChain(javaClass.classLoader)
        val isInMemory = clName.contains("InMemoryDexClassLoader", ignoreCase = true)

        val health = when {
            !runtimeAvailable || !kotlinRuntimePresent -> EngineHealth.BLOCKED
            !cachedCryptoProviderOk || !cachedExtractorOk -> EngineHealth.BLOCKED
            !cachedReflectionOk || !cachedMainApiOk -> EngineHealth.BLOCKED
            !cachedLoaderVerified || !cachedCryptoSelfTestOk -> EngineHealth.DEGRADED
            else -> EngineHealth.READY
        }

        val hintText = buildList {
            if (!kotlinRuntimePresent) {
                add("Missing Kotlin runtime classes (${missingKotlin.joinToString(", ")}). Rebuild with non-minified packaging.")
            }
            if (isInMemory && (!cachedReflectionOk || !cachedMainApiOk)) {
                add("Kodok fast-deploy (InMemoryDexClassLoader) omits kotlin-reflect metadata resources. Use a non-minified standard debug APK to test CloudStream source operations.")
            }
            addAll(cachedNotes)
        }.joinToString("\n").takeIf { it.isNotBlank() }

        return CloudStreamEngineStatus(
            hostRuntimeAvailable = runtimeAvailable,
            kotlinRuntimeClassesPresent = kotlinRuntimePresent,
            cryptographyDependencyAvailable = cachedCryptoDepOk,
            cryptographyProviderRegistered = cachedCryptoProviderOk,
            cryptographySelfTestPassed = cachedCryptoSelfTestOk,
            kotlinReflectionFunctional = cachedReflectionOk,
            pluginLoaderInitialized = cachedLoaderVerified,
            mainApiInitialized = cachedMainApiOk,
            extractorRegistryInitialized = cachedExtractorOk,
            classLoaderName = clName,
            classLoaderChain = clChain,
            buildType = BuildConfig.BUILD_TYPE,
            isDebugBuild = BuildConfig.DEBUG,
            isInMemoryFastDeploy = isInMemory,
            health = health,
            registeredProviders = registeredProviderCount,
            registeredExtractors = extractorCount,
            missingComponents = missing,
            diagnosticHint = hintText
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

        if (plugin.hashVerified == false) {
            return SourceResult.Failure(
                SourceError(
                    category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                    message = "Plugin '${plugin.internalName}' failed SHA-256 verification and is blocked from loading."
                )
            )
        }

        val pluginKey = plugin.stableKey
        synchronized(handlesLock) {
            if (handles.containsKey(pluginKey)) {
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                        message = "Plugin '${plugin.internalName}' is already loaded."
                    )
                )
            }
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

        val readOnlyFile = File(readonlyDir, "$pluginKey.cs3")
        var pluginInstance: BasePlugin? = null
        val beforeProviders = Collections.newSetFromMap(IdentityHashMap<MainAPI, Boolean>())
        val beforeExtractors = Collections.newSetFromMap(IdentityHashMap<ExtractorApi, Boolean>())

        return try {
            if (readOnlyFile.exists()) {
                readOnlyFile.setWritable(true)
                readOnlyFile.delete()
            }
            sourceFile.copyTo(readOnlyFile, overwrite = true)
            val markedReadOnly = readOnlyFile.setReadOnly()
            if (!markedReadOnly && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                cleanupReadOnly(readOnlyFile)
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.PROVIDER_CRASH,
                        message = "Android 14+ requires read-only .cs3 archive before DEX loading, but setReadOnly() failed."
                    )
                )
            }

            // Use the adapter's own classloader as parent so dynamically loaded .cs3 plugins
            // share exact MainAPI/BasePlugin/Plugin/ExtractorApi class identities with the host
            // (both in standard APKs and under Kodok overlay classloaders).
            val parentClassLoader = javaClass.classLoader ?: context.classLoader

            // Attach real host Application context for plugins referencing CloudStreamApp/DataStore.
            CloudStreamApp.attachHostContext(context)

            // Ensure cryptography-kotlin provider is registered before any plugin initializes ExtractorApiKt.
            ensureCryptographyProviderRegistered(parentClassLoader)

            val classLoader = PathClassLoader(readOnlyFile.absolutePath, parentClassLoader)

            synchronized(APIHolder.allProviders) {
                beforeProviders.addAll(APIHolder.allProviders)
            }
            synchronized(extractorApis) {
                beforeExtractors.addAll(extractorApis)
            }

            val pluginClass = Class.forName(pluginClassName, true, classLoader)
            if (!BasePlugin::class.java.isAssignableFrom(pluginClass)) {
                cleanupReadOnly(readOnlyFile)
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                        message = "Entry class '$pluginClassName' does not extend BasePlugin or Plugin."
                    )
                )
            }
            val instance = pluginClass.getDeclaredConstructor().newInstance() as BasePlugin
            pluginInstance = instance
            instance.filename = readOnlyFile.absolutePath

            when (instance) {
                is Plugin -> instance.load(context)
                else -> instance.load()
            }

            val registeredProviders = synchronized(APIHolder.allProviders) {
                APIHolder.allProviders.filter { it !in beforeProviders }
            }
            val registeredExtractors = synchronized(extractorApis) {
                extractorApis.filter { it !in beforeExtractors }
            }

            if (registeredProviders.isEmpty() && registeredExtractors.isEmpty()) {
                runCatching { instance.beforeUnload() }
                cleanupReadOnly(readOnlyFile)
                return SourceResult.Failure(
                    SourceError(
                        category = SourceErrorCategory.PROVIDER_CRASH,
                        message = "Plugin '${plugin.name}' initialized ($pluginClassName) but registered 0 MainAPI providers or extractors."
                    )
                )
            }

            val adapted = registeredProviders.map { api ->
                CloudStreamAnimeAdapter(
                    delegate = api,
                    pluginInternalName = pluginKey,
                    apiVersion = plugin.apiVersion
                )
            }

            val handle = LoadedPluginHandle(
                pluginKey = pluginKey,
                internalName = plugin.internalName,
                pluginInstance = instance,
                rawProviders = registeredProviders,
                rawExtractors = registeredExtractors,
                providers = adapted,
                readOnlyArchive = readOnlyFile
            )
            synchronized(handlesLock) {
                if (handles.containsKey(pluginKey)) {
                    rollbackPartialRegistrations(instance, beforeProviders, beforeExtractors)
                    cleanupReadOnly(readOnlyFile)
                    return SourceResult.Failure(
                        SourceError(
                            category = SourceErrorCategory.INCOMPATIBLE_EXTENSION,
                            message = "Plugin '${plugin.internalName}' was concurrently loaded."
                        )
                    )
                }
                handles[pluginKey] = handle
            }
            SourceResult.Success(handle)
        } catch (t: Throwable) {
            // Transactional rollback of any partial provider/extractor registrations
            rollbackPartialRegistrations(pluginInstance, beforeProviders, beforeExtractors)
            cleanupReadOnly(readOnlyFile)
            SourceResult.Failure(SourceErrorMapper.map(t))
        }
    }

    fun unloadPlugin(pluginKey: String): Boolean {
        val handle = synchronized(handlesLock) { handles.remove(pluginKey) } ?: return false
        runCatching { handle.pluginInstance.beforeUnload() }
        synchronized(APIHolder.allProviders) {
            handle.rawProviders.forEach { api ->
                runCatching { APIHolder.removePluginMapping(api) }
            }
            APIHolder.allProviders.removeAll { existing ->
                handle.rawProviders.any { it === existing }
            }
        }
        synchronized(extractorApis) {
            extractorApis.removeAll { existing ->
                handle.rawExtractors.any { it === existing }
            }
        }
        cleanupReadOnly(handle.readOnlyArchive)
        return true
    }

    fun isPluginLoaded(pluginKey: String): Boolean =
        synchronized(handlesLock) { handles.containsKey(pluginKey) }

    fun getLoadedHandle(pluginKey: String): LoadedPluginHandle? =
        synchronized(handlesLock) { handles[pluginKey] }

    private fun rollbackPartialRegistrations(
        pluginInstance: BasePlugin?,
        beforeProviders: Set<MainAPI>,
        beforeExtractors: Set<ExtractorApi>
    ) {
        pluginInstance?.let { runCatching { it.beforeUnload() } }
        runCatching {
            synchronized(APIHolder.allProviders) {
                val added = APIHolder.allProviders.filter { it !in beforeProviders }
                added.forEach { runCatching { APIHolder.removePluginMapping(it) } }
                APIHolder.allProviders.removeAll { existing -> added.any { it === existing } }
            }
        }
        runCatching {
            synchronized(extractorApis) {
                extractorApis.removeAll { it !in beforeExtractors }
            }
        }
    }

    private fun cleanupReadOnly(file: File) {
        runCatching {
            if (file.exists()) {
                file.setWritable(true)
                file.delete()
            }
        }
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
        val frame = t.stackTrace.firstOrNull()?.let {
            " @ ${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}"
        }.orEmpty()
        return parts.joinToString(" -> ") + frame
    }

    private fun buildClassLoaderChain(start: ClassLoader?): String {
        val names = mutableListOf<String>()
        var cur = start
        var depth = 0
        while (cur != null && depth < 6) {
            names += cur.javaClass.simpleName.ifBlank { cur.javaClass.name }
            cur = cur.parent
            depth++
        }
        return names.joinToString(" -> ")
    }

    private fun classExists(className: String): Boolean = try {
        Class.forName(className, false, javaClass.classLoader)
        true
    } catch (_: Throwable) {
        false
    }

    companion object {
        private const val SHA256_ABC_HEX = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        private val cryptoInitLock = Any()
        @Volatile private var cachedCryptoInitResult: CryptoInitResult? = null

        data class CryptoInitResult(
            val dependencyAvailable: Boolean,
            val providerRegistered: Boolean,
            val selfTestPassed: Boolean,
            val note: String? = null
        )

        /**
         * Ensures `cryptography-kotlin` 0.6.0 has a registered provider before CloudStream's
         * `ExtractorApiKt` / `AesHelper` / `CryptoJS` classes invoke `CryptographyProvider.Default`.
         *
         * - Thread-safe and idempotent across the process lifetime (prevents duplicate registration).
         * - Prefers automatic `ServiceLoader` discovery when `META-INF/services/` resources are
         *   accessible (standard APKs).
         * - Falls back to registering `dev.whyoleg.cryptography.providers.jdk.JdkCryptographyProviderContainer`
         *   explicitly ONLY when `ServiceLoader` yields no provider containers (e.g. Kodok's
         *   `InMemoryDexClassLoader`). Does NOT create any fake cryptography provider.
         */
        @JvmStatic
        fun ensureCryptographyProviderRegistered(classLoader: ClassLoader?): CryptoInitResult {
            cachedCryptoInitResult?.let { return it }
            synchronized(cryptoInitLock) {
                cachedCryptoInitResult?.let { return it }
                val result = performCryptographyInit(classLoader)
                if (result.providerRegistered) {
                    cachedCryptoInitResult = result
                }
                return result
            }
        }

        private fun performCryptographyInit(classLoader: ClassLoader?): CryptoInitResult {
            val cl = classLoader ?: CloudStreamEngineAdapter::class.java.classLoader
            return try {
                val systemCls = Class.forName("dev.whyoleg.cryptography.CryptographySystem", true, cl)
                val systemInstance = systemCls.getField("INSTANCE").get(null)
                    ?: return CryptoInitResult(false, false, false, "CryptographySystem.INSTANCE is null")

                val serviceDiscovered = runCatching {
                    val containerIface = Class.forName("dev.whyoleg.cryptography.CryptographyProviderContainer", false, cl)
                    ServiceLoader.load(containerIface, cl).iterator().hasNext()
                }.getOrDefault(false)

                if (!serviceDiscovered) {
                    // ServiceLoader cannot see META-INF/services (e.g. Kodok InMemoryDexClassLoader).
                    // Register BEFORE calling getRegisteredProviders(), which locks further registrations.
                    try {
                        val containerCls = Class.forName(
                            "dev.whyoleg.cryptography.providers.jdk.JdkCryptographyProviderContainer",
                            true,
                            cl
                        )
                        val container = containerCls.getDeclaredConstructor().newInstance()
                        val lazyProvider = containerCls.getMethod("getProvider").invoke(container)
                        val priority = containerCls.getMethod("getPriority").invoke(container) as Int
                        val registerMethod = systemCls.getMethod(
                            "registerProvider",
                            Lazy::class.java,
                            Int::class.javaPrimitiveType
                        )
                        registerMethod.invoke(systemInstance, lazyProvider, priority)
                    } catch (_: Throwable) {
                        // Already registered by a prior caller or priority already bound.
                    }
                }

                val getRegistered = systemCls.getMethod("getRegisteredProviders")
                val registered = getRegistered.invoke(systemInstance) as? List<*> ?: emptyList<Any>()
                if (registered.isEmpty()) {
                    return CryptoInitResult(true, false, false, "Cryptography provider registration left registry empty.")
                }

                // Known-input SHA-256 self-test against NIST vector for "abc"
                val defaultProvider = systemCls.getMethod("getDefaultProvider").invoke(systemInstance)
                val sha256Cls = Class.forName("dev.whyoleg.cryptography.algorithms.SHA256", true, cl)
                val sha256Id = sha256Cls.getField("INSTANCE").get(null)
                val algIdCls = Class.forName("dev.whyoleg.cryptography.CryptographyAlgorithmId", false, cl)
                val hashAlg = defaultProvider!!.javaClass.getMethod("get", algIdCls).invoke(defaultProvider, sha256Id)
                val hasher = hashAlg!!.javaClass.getMethod("hasher").invoke(hashAlg)
                val digest = hasher!!.javaClass.getMethod("hashBlocking", ByteArray::class.java)
                    .invoke(hasher, "abc".toByteArray(Charsets.UTF_8)) as ByteArray
                val hex = digest.joinToString("") { "%02x".format(it) }
                val ok = hex.equals(SHA256_ABC_HEX, ignoreCase = true)
                CryptoInitResult(
                    dependencyAvailable = true,
                    providerRegistered = true,
                    selfTestPassed = ok,
                    note = if (ok) null else "Cryptography SHA-256 self-test mismatch: got $hex"
                )
            } catch (t: Throwable) {
                val root = when (t) {
                    is java.lang.reflect.InvocationTargetException -> t.targetException ?: t
                    else -> t
                }
                val depExists = try {
                    Class.forName("dev.whyoleg.cryptography.CryptographySystem", false, cl)
                    true
                } catch (_: Throwable) {
                    false
                }
                CryptoInitResult(
                    dependencyAvailable = depExists,
                    providerRegistered = false,
                    selfTestPassed = false,
                    note = "Cryptography provider init failed: ${root.javaClass.simpleName}: ${root.message}"
                )
            }
        }

        val REQUIRED_KOTLIN_RUNTIME_CLASSES = listOf(
            "kotlin.collections.SetsKt",
            "kotlin.collections.CollectionsKt",
            "kotlin.jvm.internal.Intrinsics",
            "kotlin.jvm.internal.Reflection",
            "kotlin.reflect.jvm.internal.ReflectionFactoryImpl"
        )

        val REQUIRED_ENGINE_CLASSES = REQUIRED_KOTLIN_RUNTIME_CLASSES + listOf(
            "com.lagradost.cloudstream3.MainAPI",
            "com.lagradost.cloudstream3.MainAPIKt",
            "com.lagradost.cloudstream3.APIHolder",
            "com.lagradost.cloudstream3.plugins.BasePlugin",
            "com.lagradost.cloudstream3.plugins.Plugin",
            "com.lagradost.cloudstream3.plugins.CloudstreamPlugin",
            "com.lagradost.cloudstream3.utils.ExtractorLink",
            "dev.whyoleg.cryptography.CryptographySystem",
            "org.mozilla.javascript.Context"
        )
    }
}
