package com.jeiziproductions.yipyip.otaku

import android.app.Application
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepositoryManager
import com.jeiziproductions.yipyip.otaku.core.extension.ExtensionManager
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class YipyipOtakuApplication : Application() {

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    val sourceRegistry: SourceRegistry by lazy { SourceRegistry() }
    val sourceRouter: SourceRouter by lazy { SourceRouter(sourceRegistry) }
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
