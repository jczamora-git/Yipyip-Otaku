package com.jeiziproductions.yipyip.otaku

import android.app.Application
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListClient
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListPersistentCache
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamEngineAdapter
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepositoryManager
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageManager
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStore
import com.jeiziproductions.yipyip.otaku.core.downloads.OtakuDownloadManager
import com.jeiziproductions.yipyip.otaku.core.extension.ExtensionManager
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionStore
import com.jeiziproductions.yipyip.otaku.core.library.OtakuLibraryStore
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingStore
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationStore
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderStore
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.CommonActivity
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class YipyipOtakuApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Provide Yipyip Otaku's real Application context to the CloudStream host bridge
        // (CloudStreamApp / DataStore) without replacing YipyipOtakuApplication.
        CloudStreamApp.attachHostContext(this)
        // Track the active Yipyip Otaku Activity for plugins referencing CommonActivity.activity.
        CommonActivity.registerLifecycleCallbacks(this)
        // Register cryptography-kotlin JDK provider early so CloudStream's ExtractorApiKt
        // initializes cleanly even when ServiceLoader cannot read META-INF/services (Kodok fast-deploy).
        CloudStreamEngineAdapter.ensureCryptographyProviderRegistered(classLoader)
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    val sourceRegistry: SourceRegistry by lazy { SourceRegistry() }
    val sourceRouter: SourceRouter by lazy { SourceRouter(sourceRegistry) }
    val libraryStore: OtakuLibraryStore by lazy { OtakuLibraryStore(this) }
    val collectionStore: CustomCollectionStore by lazy { CustomCollectionStore(this) }
    val downloadStore: DownloadStore by lazy { DownloadStore(this) }
    val downloadStorageManager: DownloadStorageManager by lazy { DownloadStorageManager(this) }
    val downloadManager: OtakuDownloadManager by lazy {
        OtakuDownloadManager(
            context = this,
            okHttpClient = okHttpClient,
            store = downloadStore,
            storage = downloadStorageManager
        )
    }
    val recommendationStore: RecommendationStore by lazy { RecommendationStore(this) }
    val reminderStore: WatchlistReminderStore by lazy { WatchlistReminderStore(this) }
    val onboardingStore: OnboardingStore by lazy { OnboardingStore(this) }
    val aniListCache: AniListPersistentCache by lazy { AniListPersistentCache(this) }
    val aniListClient: AniListClient by lazy { AniListClient(okHttpClient, aniListCache) }
    val extensionManager: ExtensionManager by lazy {
        ExtensionManager(
            context = this,
            registry = sourceRegistry,
            router = sourceRouter
        )
    }
    val cloudStreamRepositoryManager: CloudStreamRepositoryManager by lazy {
        CloudStreamRepositoryManager(
            context = this,
            okHttpClient = okHttpClient,
            registry = sourceRegistry,
            router = sourceRouter
        )
    }
}
