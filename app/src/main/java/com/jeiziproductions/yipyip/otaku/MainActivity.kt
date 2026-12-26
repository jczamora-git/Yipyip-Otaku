package com.jeiziproductions.yipyip.otaku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeiziproductions.yipyip.otaku.ui.diagnostic.DiagnosticScreen
import com.jeiziproductions.yipyip.otaku.ui.diagnostic.DiagnosticViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as YipyipOtakuApplication

        setContent {
            val vm: DiagnosticViewModel = viewModel(
                factory = DiagnosticViewModel.Factory(
                    extensionManager = app.extensionManager,
                    cloudStreamManager = app.cloudStreamRepositoryManager,
                    router = app.sourceRouter
                )
            )
            val state by vm.uiState.collectAsStateWithLifecycle()

            MaterialTheme(colorScheme = darkColorScheme()) {
                DiagnosticScreen(
                    state = state,
                    okHttpClient = app.okHttpClient,
                    onScanExtensions = vm::scanExtensions,
                    onApproveAndLoad = vm::approveAndLoadExtension,
                    onUnload = vm::unloadExtension,
                    onCloudStreamRepoUrlChange = vm::updateCloudStreamRepoUrl,
                    onAddCloudStreamRepo = vm::addCloudStreamRepo,
                    onDownloadCloudStreamPlugin = vm::downloadCloudStreamPlugin,
                    onApproveAndLoadCloudStreamPlugin = vm::approveAndLoadCloudStreamPlugin,
                    onUnloadCloudStreamPlugin = vm::unloadCloudStreamPlugin,
                    onRemoveCloudStreamPlugin = vm::removeCloudStreamPlugin,
                    onSelectSource = vm::selectSource,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onSearch = vm::runSearch,
                    onLoadPopular = vm::loadPopular,
                    onLoadLatest = vm::loadLatest,
                    onOpenAnime = vm::openAnime,
                    onLoadEpisodes = vm::loadEpisodes,
                    onResolveEpisode = vm::resolveEpisode,
                    onPlayStream = vm::togglePlayer,
                    onMedia3State = vm::onMedia3State,
                    onOpenManga = vm::openManga,
                    onLoadChapters = vm::loadChapters,
                    onLoadPages = vm::loadPages,
                    onMangaImageState = vm::onMangaImageState,
                    onClearDiagnostics = vm::clearDiagnostics
                )
            }
        }
    }
}
