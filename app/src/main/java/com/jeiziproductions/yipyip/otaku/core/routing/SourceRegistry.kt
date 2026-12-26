package com.jeiziproductions.yipyip.otaku.core.routing

import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.jeiziproductions.yipyip.otaku.core.provider.MangaSourceProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Concurrency-safe registry separating anime and manga providers.
 * Uses a [Mutex] for mutations and publishes immutable snapshots via [StateFlow]
 * to eliminate concurrent modification crashes.
 */
class SourceRegistry {

    data class Snapshot(
        val animeDescriptors: List<SourceDescriptor> = emptyList(),
        val mangaDescriptors: List<SourceDescriptor> = emptyList()
    ) {
        val allDescriptors: List<SourceDescriptor>
            get() = animeDescriptors + mangaDescriptors
    }

    private val mutex = Mutex()
    private val animeProviders = LinkedHashMap<String, AnimeSourceProvider>()
    private val mangaProviders = LinkedHashMap<String, MangaSourceProvider>()

    private val _snapshot = MutableStateFlow(Snapshot())
    val snapshot: StateFlow<Snapshot> = _snapshot.asStateFlow()

    suspend fun registerAnime(provider: AnimeSourceProvider): Boolean = mutex.withLock {
        val id = provider.descriptor.id
        if (id.isBlank() || animeProviders.containsKey(id) || mangaProviders.containsKey(id)) {
            return@withLock false
        }
        animeProviders[id] = provider
        publishLocked()
        true
    }

    suspend fun registerManga(provider: MangaSourceProvider): Boolean = mutex.withLock {
        val id = provider.descriptor.id
        if (id.isBlank() || mangaProviders.containsKey(id) || animeProviders.containsKey(id)) {
            return@withLock false
        }
        mangaProviders[id] = provider
        publishLocked()
        true
    }

    suspend fun unregisterByPackage(packageName: String): Int = mutex.withLock {
        var removed = 0
        val animeKeys = animeProviders.filterValues { it.descriptor.extensionPackage == packageName }.keys.toList()
        animeKeys.forEach {
            animeProviders.remove(it)
            removed++
        }
        val mangaKeys = mangaProviders.filterValues { it.descriptor.extensionPackage == packageName }.keys.toList()
        mangaKeys.forEach {
            mangaProviders.remove(it)
            removed++
        }
        if (removed > 0) {
            publishLocked()
        }
        removed
    }

    suspend fun setAvailability(sourceId: String, available: Boolean, reason: String? = null) = mutex.withLock {
        val current = _snapshot.value
        val updatedAnime = current.animeDescriptors.map {
            if (it.id == sourceId) it.copy(isAvailable = available, unavailableReason = reason) else it
        }
        val updatedManga = current.mangaDescriptors.map {
            if (it.id == sourceId) it.copy(isAvailable = available, unavailableReason = reason) else it
        }
        _snapshot.value = Snapshot(
            animeDescriptors = updatedAnime,
            mangaDescriptors = updatedManga
        )
    }

    suspend fun getAnimeProvider(sourceId: String): AnimeSourceProvider? = mutex.withLock {
        animeProviders[sourceId]
    }

    suspend fun getMangaProvider(sourceId: String): MangaSourceProvider? = mutex.withLock {
        mangaProviders[sourceId]
    }

    suspend fun findDescriptor(sourceId: String): SourceDescriptor? = mutex.withLock {
        _snapshot.value.allDescriptors.firstOrNull { it.id == sourceId }
    }

    suspend fun listByKind(kind: SourceKind): List<SourceDescriptor> = mutex.withLock {
        when (kind) {
            SourceKind.ANIME -> _snapshot.value.animeDescriptors
            SourceKind.MANGA -> _snapshot.value.mangaDescriptors
        }
    }

    suspend fun clear() = mutex.withLock {
        animeProviders.clear()
        mangaProviders.clear()
        publishLocked()
    }

    private fun publishLocked() {
        _snapshot.value = Snapshot(
            animeDescriptors = animeProviders.values.map { it.descriptor }.toList(),
            mangaDescriptors = mangaProviders.values.map { it.descriptor }.toList()
        )
    }
}
