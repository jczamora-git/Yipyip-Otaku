package com.jeiziproductions.yipyip.otaku

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingLogic
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationItem
import com.jeiziproductions.yipyip.otaku.core.recommendations.SurpriseRecommendationPolicy
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderConstants
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderScheduler
import com.jeiziproductions.yipyip.otaku.core.share.ShareAnimeItem
import com.jeiziproductions.yipyip.otaku.core.share.ShelfSourceType
import com.jeiziproductions.yipyip.otaku.core.update.UpdatePreferencesStore
import com.jeiziproductions.yipyip.otaku.core.update.UpdateReminderNotifier
import com.jeiziproductions.yipyip.otaku.core.update.UpdateRepository
import com.jeiziproductions.yipyip.otaku.core.update.UpdateState
import com.jeiziproductions.yipyip.otaku.core.update.UpdateViewModel
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuOverlay
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuViewModel
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBottomNavBar
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuStartupSplashOverlay
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTab
import com.jeiziproductions.yipyip.otaku.ui.diagnostic.DiagnosticScreen
import com.jeiziproductions.yipyip.otaku.ui.diagnostic.DiagnosticViewModel
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuOrientationPolicy
import com.jeiziproductions.yipyip.otaku.ui.screens.AboutOtakuScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.AiringCalendarScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.AnimeDetailsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.BrowseResultsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.CollectionDetailsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.DataDashboardScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.DiscoverySeeAllScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.ExtensionsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.GenresScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.HelpGuideScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.HomeScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.LibraryCategory
import com.jeiziproductions.yipyip.otaku.ui.screens.LibraryCategoryScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.LibraryScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.OnboardingScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.OtakuPlayerScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.SearchScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.SettingsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.SubtitleSettingsScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.SurpriseRecommendationSheet
import com.jeiziproductions.yipyip.otaku.ui.screens.UpdateBottomSheet
import com.jeiziproductions.yipyip.otaku.ui.screens.WatchlistRemindersScreen
import com.jeiziproductions.yipyip.otaku.ui.screens.WhatsNewSheet
import com.jeiziproductions.yipyip.otaku.ui.screens.YipyipScreen
import com.jeiziproductions.yipyip.otaku.ui.share.MyAnimeShelfSheet
import com.jeiziproductions.yipyip.otaku.ui.share.SingleAnimeShareSheet
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuTheme
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingReminderLink = MutableStateFlow<Pair<String?, Int?>?>(null)
    private val pendingOpenUpdate = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as YipyipOtakuApplication
        captureReminderIntent(intent)

        setContent {
            OtakuTheme {
                OtakuAppRoot(
                    app = app,
                    pendingReminderLink = pendingReminderLink,
                    pendingOpenUpdate = pendingOpenUpdate
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureReminderIntent(intent)
    }

    private fun captureReminderIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(UpdateReminderNotifier.EXTRA_OPEN_UPDATE, false)) {
            pendingOpenUpdate.value = true
            intent.removeExtra(UpdateReminderNotifier.EXTRA_OPEN_UPDATE)
        }
        val animeId = intent.getStringExtra(WatchlistReminderConstants.EXTRA_ANIME_ID)
        val anilistId = if (intent.hasExtra(WatchlistReminderConstants.EXTRA_ANILIST_ID)) {
            intent.getIntExtra(WatchlistReminderConstants.EXTRA_ANILIST_ID, 0).takeIf { it > 0 }
        } else {
            null
        }
        if (!animeId.isNullOrBlank() || anilistId != null) {
            pendingReminderLink.value = animeId to anilistId
            intent.removeExtra(WatchlistReminderConstants.EXTRA_ANIME_ID)
            intent.removeExtra(WatchlistReminderConstants.EXTRA_ANILIST_ID)
        }
    }
}

@Composable
fun OtakuAppRoot(
    app: YipyipOtakuApplication,
    pendingReminderLink: MutableStateFlow<Pair<String?, Int?>?> = remember { MutableStateFlow(null) },
    pendingOpenUpdate: MutableStateFlow<Boolean> = remember { MutableStateFlow(false) }
) {
    val vm: OtakuViewModel = viewModel(
        factory = OtakuViewModel.Factory(
            cloudStreamManager = app.cloudStreamRepositoryManager,
            router = app.sourceRouter,
            libraryStore = app.libraryStore,
            aniListClient = app.aniListClient,
            recommendationStore = app.recommendationStore,
            reminderStore = app.reminderStore,
            collectionStore = app.collectionStore
        )
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val onboardingState by app.onboardingStore.state.collectAsStateWithLifecycle()

    // Detect existing v1.0.0 user data synchronously once so established users are never forced into onboarding
    val hasExistingUserData = remember {
        app.libraryStore.savedAnime.value.isNotEmpty() ||
            app.libraryStore.watchHistory.value.isNotEmpty() ||
            app.libraryStore.episodeProgress.value.isNotEmpty() ||
            app.libraryStore.searchHistory.value.isNotEmpty() ||
            app.cloudStreamRepositoryManager.plugins.value.any { it.isDownloaded }
    }

    LaunchedEffect(hasExistingUserData) {
        if (hasExistingUserData && !onboardingState.isFinished) {
            app.onboardingStore.grandfatherExistingUser(BuildConfig.VERSION_NAME)
        }
    }

    var reopenedOnboarding by remember { mutableStateOf(false) }
    var reopenedOnboardingStep by remember { mutableStateOf(0) }
    var showWhatsNewSheet by remember { mutableStateOf(false) }

    val showOnboarding = reopenedOnboarding ||
        OnboardingLogic.shouldShowOnLaunch(onboardingState, hasExistingUserData)

    LaunchedEffect(onboardingState.isFinished, onboardingState.lastAcknowledgedVersion, hasExistingUserData) {
        val established = hasExistingUserData || onboardingState.isFinished
        if (OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = BuildConfig.VERSION_NAME,
                lastAcknowledgedVersion = onboardingState.lastAcknowledgedVersion,
                isEstablishedUser = established
            )
        ) {
            showWhatsNewSheet = true
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.setReminderNotificationsEnabled(true)
            WatchlistReminderScheduler.syncSchedule(app, enabled = true)
        } else {
            vm.setReminderNotificationsEnabled(false)
            WatchlistReminderScheduler.syncSchedule(app, enabled = false)
            Toast.makeText(
                app,
                "Notification permission denied. Passive reminders stay available in Data.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val toggleReminderNotifications: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            vm.setReminderNotificationsEnabled(false)
            WatchlistReminderScheduler.syncSchedule(app, enabled = false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WatchlistReminderScheduler.hasNotificationPermission(app)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminderNotificationsEnabled(true)
            WatchlistReminderScheduler.syncSchedule(app, enabled = true)
        }
    }

    val deepLink by pendingReminderLink.collectAsStateWithLifecycle()
    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        pendingReminderLink.value = null
        vm.handleReminderDeepLink(link.first, link.second)
    }

    LaunchedEffect(state.reminderPrefs.notificationsEnabled) {
        WatchlistReminderScheduler.syncSchedule(app, state.reminderPrefs.notificationsEnabled)
    }

    val updateVm: UpdateViewModel = viewModel(
        factory = UpdateViewModel.Factory(
            repository = remember(app.okHttpClient) { UpdateRepository(app.okHttpClient) },
            preferencesStore = remember(app) { UpdatePreferencesStore(app) }
        )
    )
    val updateState by updateVm.state.collectAsStateWithLifecycle()
    val updateSheetVisible by updateVm.isSheetVisible.collectAsStateWithLifecycle()
    val autoCheckUpdates by updateVm.autoCheckEnabled.collectAsStateWithLifecycle()
    val lastCheckMs by updateVm.lastCheckMs.collectAsStateWithLifecycle()
    val hasUpdateAvailable = updateState is UpdateState.UpdateAvailable ||
        updateState is UpdateState.Downloading ||
        updateState is UpdateState.DownloadFailed ||
        updateState is UpdateState.Downloaded ||
        updateState is UpdateState.ReadyToInstall ||
        updateState is UpdateState.InstallPermissionRequired

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, app) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updateVm.recheckInstallPermissionAndProceed(app)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(app) {
        updateVm.performAutomaticCheckIfDue(app)
    }

    val openUpdateRequest by pendingOpenUpdate.collectAsStateWithLifecycle()
    LaunchedEffect(openUpdateRequest) {
        if (openUpdateRequest) {
            pendingOpenUpdate.value = false
            updateVm.openUpdateSheet(app)
        }
    }

    val overlay = state.activeOverlay
    val hostActivity = LocalActivity.current

    // Centralized orientation safety net: whenever the user is NOT in the player,
    // guarantee normal app orientation policy and visible system bars (including after
    // unexpected player exits, process recreation, or resuming from background).
    LaunchedEffect(overlay, hostActivity) {
        if (overlay != OtakuOverlay.PlayerRoute) {
            OtakuOrientationPolicy.restoreNormalAppOrientation(hostActivity)
        }
    }

    DisposableEffect(lifecycleOwner, hostActivity, overlay) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && overlay != OtakuOverlay.PlayerRoute) {
                OtakuOrientationPolicy.restoreNormalAppOrientation(hostActivity)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var isHomeScrolling by remember { mutableStateOf(false) }
    var surpriseAttemptedThisSession by remember { mutableStateOf(false) }
    var activeSurpriseItem by remember { mutableStateOf<RecommendationItem?>(null) }

    // One-shot startup logo handoff: never replays after tab switch, player return, or recreation
    val reducedMotion = rememberReducedMotionEnabled()
    var hasPlayedStartupSplash by rememberSaveable { mutableStateOf(false) }
    var homeLogoBounds by remember { mutableStateOf<Rect?>(null) }
    val showStartupSplash = !hasPlayedStartupSplash &&
        !reducedMotion &&
        !showOnboarding &&
        overlay == null &&
        state.selectedTab == OtakuTab.HOME
    val tabSaveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(overlay, state.selectedTab, showOnboarding, reducedMotion) {
        if (!hasPlayedStartupSplash && (reducedMotion || showOnboarding || overlay != null || state.selectedTab != OtakuTab.HOME)) {
            hasPlayedStartupSplash = true
        }
    }

    LaunchedEffect(overlay, state.selectedTab, state.showStreamPicker, updateState) {
        if (overlay == null && state.selectedTab == OtakuTab.HOME && !state.showStreamPicker) {
            updateVm.tryPresentQueuedPrompt()
        }
    }

    LaunchedEffect(
        overlay,
        state.selectedTab,
        state.showStreamPicker,
        updateSheetVisible,
        showOnboarding,
        showWhatsNewSheet,
        isHomeScrolling,
        state.recommendationFeed.forYou,
        state.recommendationPrefs
    ) {
        if (overlay != null ||
            state.selectedTab != OtakuTab.HOME ||
            state.showStreamPicker ||
            updateSheetVisible ||
            showOnboarding ||
            showWhatsNewSheet ||
            isHomeScrolling ||
            surpriseAttemptedThisSession ||
            activeSurpriseItem != null
        ) {
            return@LaunchedEffect
        }
        val candidate = state.recommendationFeed.forYou.firstOrNull {
            it.media.id !in state.rejectedRecommendations
        } ?: return@LaunchedEffect

        kotlinx.coroutines.delay(SurpriseRecommendationPolicy.IDLE_DELAY_MS)
        val roll = kotlin.random.Random.nextDouble()
        val eligible = SurpriseRecommendationPolicy.isEligible(
            surpriseEnabled = state.recommendationPrefs.surpriseEnabled,
            personalizedEnabled = state.recommendationPrefs.personalizedEnabled,
            isFirstLaunch = !onboardingState.isFinished || showOnboarding,
            hasSufficientActivity = state.recommendationFeed.hasSufficientActivity,
            shownThisSession = surpriseAttemptedThisSession,
            lastShownAtMs = state.recommendationPrefs.lastSurpriseShownAtMs,
            nowMs = System.currentTimeMillis(),
            isIdleOnHome = state.selectedTab == OtakuTab.HOME,
            hasActiveOverlayOrDialog = state.activeOverlay != null || state.showStreamPicker || updateSheetVisible || showOnboarding || showWhatsNewSheet,
            isScrolling = isHomeScrolling,
            randomRoll = roll,
            hasCandidate = true
        )
        surpriseAttemptedThisSession = true
        if (eligible) {
            activeSurpriseItem = candidate
            vm.recordSurpriseRecommendationShown()
        }
    }

    if (showOnboarding) {
        OnboardingScreen(
            currentStep = if (reopenedOnboarding) reopenedOnboardingStep else onboardingState.currentStep,
            plugins = state.plugins,
            activeSources = state.animeSources,
            isBusy = state.isExtensionsBusy,
            isReopened = reopenedOnboarding,
            onStepChange = { step ->
                if (reopenedOnboarding) {
                    reopenedOnboardingStep = step
                } else {
                    app.onboardingStore.setCurrentStep(step)
                }
            },
            onInstallAndLoadPlugin = vm::installAndLoadPluginSuspending,
            onRetryActivatePlugin = vm::approveAndLoadPluginSuspending,
            onComplete = {
                if (reopenedOnboarding) {
                    reopenedOnboarding = false
                    reopenedOnboardingStep = 0
                } else {
                    app.onboardingStore.markCompleted(BuildConfig.VERSION_NAME)
                }
            },
            onSkip = {
                if (reopenedOnboarding) {
                    reopenedOnboarding = false
                    reopenedOnboardingStep = 0
                } else {
                    app.onboardingStore.markSkipped(BuildConfig.VERSION_NAME)
                }
            }
        )
        return
    }

    BackHandler(enabled = state.activeOverlay != null || state.selectedTab != OtakuTab.HOME || state.showStreamPicker) {
        vm.navigateBack()
    }

    if (overlay == OtakuOverlay.PlayerRoute) {
        OtakuPlayerScreen(
            state = state,
            okHttpClient = app.okHttpClient,
            onSaveProgress = vm::savePlaybackProgress,
            onSwitchStream = vm::switchActiveStream,
            onSaveQualityPref = vm::saveAnimeQualityPref,
            onSaveSubtitlePref = vm::saveAnimeSubtitlePref,
            onSaveSubtitleOffset = vm::saveSubtitleOffset,
            onUpdateSubtitleAppearance = vm::updateSubtitleAppearance,
            onSelectEpisode = vm::playEpisodeDirect,
            onPlaybackReady = vm::onPlaybackStartedSuccessfully,
            onAttemptStreamFallback = vm::recoverFromPlaybackError,
            onRetryEpisode = vm::retryCurrentEpisode,
            onSwitchSource = vm::switchPlayerToSource,
            offlineDataSourceFactoryProvider = { headers ->
                app.downloadManager.createOfflineReadOnlyDataSourceFactory(headers)
            },
            onBack = { vm.navigateBack() }
        )
        return
    }

    if (overlay == OtakuOverlay.DiagnosticsRoute) {
        val diagVm: DiagnosticViewModel = viewModel(
            factory = DiagnosticViewModel.Factory(
                extensionManager = app.extensionManager,
                cloudStreamManager = app.cloudStreamRepositoryManager,
                router = app.sourceRouter
            )
        )
        val diagState by diagVm.uiState.collectAsStateWithLifecycle()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OtakuColors.Background)
        ) {
            OtakuPageHeader(
                title = "Developer Diagnostics",
                onBack = { vm.navigateBack() },
                backContentDescription = "Back to Settings"
            )
            Box(modifier = Modifier.weight(1f)) {
                DiagnosticScreen(
                    state = diagState,
                    okHttpClient = app.okHttpClient,
                    onScanExtensions = diagVm::scanExtensions,
                    onApproveAndLoad = diagVm::approveAndLoadExtension,
                    onUnload = diagVm::unloadExtension,
                    onCloudStreamRepoUrlChange = diagVm::updateCloudStreamRepoUrl,
                    onAddCloudStreamRepo = diagVm::addCloudStreamRepo,
                    onDownloadCloudStreamPlugin = diagVm::downloadCloudStreamPlugin,
                    onApproveAndLoadCloudStreamPlugin = diagVm::approveAndLoadCloudStreamPlugin,
                    onUnloadCloudStreamPlugin = diagVm::unloadCloudStreamPlugin,
                    onRemoveCloudStreamPlugin = diagVm::removeCloudStreamPlugin,
                    onSelectSource = diagVm::selectSource,
                    onSearchQueryChange = diagVm::updateSearchQuery,
                    onSearch = diagVm::runSearch,
                    onLoadPopular = diagVm::loadPopular,
                    onLoadLatest = diagVm::loadLatest,
                    onOpenAnime = diagVm::openAnime,
                    onLoadEpisodes = diagVm::loadEpisodes,
                    onResolveEpisode = diagVm::resolveEpisode,
                    onPlayStream = diagVm::togglePlayer,
                    onMedia3State = diagVm::onMedia3State,
                    onOpenManga = diagVm::openManga,
                    onLoadChapters = diagVm::loadChapters,
                    onLoadPages = diagVm::loadPages,
                    onMangaImageState = diagVm::onMangaImageState,
                    onClearDiagnostics = diagVm::clearDiagnostics
                )
            }
        }
        return
    }

    if (overlay == OtakuOverlay.BrowseResultsRoute) {
        BrowseResultsScreen(
            state = state,
            onBack = { vm.navigateBack() },
            onOpenAnime = { anime, sourceName -> vm.openAnime(anime, sourceNameHint = sourceName) },
            onLoadMore = vm::loadMoreBrowse
        )
        return
    }

    if (overlay == OtakuOverlay.DiscoverySeeAllRoute) {
        DiscoverySeeAllScreen(
            state = state,
            onBack = { vm.navigateBack() },
            onOpenAniListAnime = vm::openAniListAnime,
            onLoadMore = { vm.loadMoreSeeAll(reset = false) },
            onRetry = { vm.loadMoreSeeAll(reset = true) }
        )
        return
    }

    if (overlay == OtakuOverlay.GenresRoute) {
        GenresScreen(
            state = state,
            onBack = { vm.navigateBack() },
            onApplyGenreFilters = vm::applyGenreFilters,
            onOpenAniListAnime = vm::openAniListAnime,
            onLoadMore = vm::loadMoreGenre
        )
        return
    }

    if (overlay == OtakuOverlay.AiringCalendarRoute) {
        AiringCalendarScreen(
            state = state,
            onBack = { vm.navigateBack() },
            onRefresh = vm::loadAiringCalendar,
            onOpenAniListAnime = vm::openAniListAnime
        )
        return
    }

    if (overlay == OtakuOverlay.CollectionDetailsRoute) {
        val activeCollection = state.customCollections.firstOrNull { it.id == state.selectedCollectionId }
        if (activeCollection != null) {
            var showCollectionShareSheet by remember { mutableStateOf(false) }
            CollectionDetailsScreen(
                collection = activeCollection,
                onBack = { vm.navigateBack() },
                onOpenAnime = { item ->
                    vm.openAnime(item.toAnimeSummary(), sourceNameHint = item.sourceName)
                },
                onRemoveAnime = { animeKey ->
                    vm.removeAnimeFromCollection(activeCollection.id, animeKey)
                },
                onRename = { name, desc ->
                    vm.updateCollection(activeCollection.id, name, desc)
                },
                onDelete = {
                    vm.deleteCollection(activeCollection.id)
                },
                onShareCollection = { showCollectionShareSheet = true }
            )
            if (showCollectionShareSheet) {
                val favoriteItems = remember(state.savedAnime) {
                    state.savedAnime.filter { it.isFavorite }.map { entry ->
                        ShareAnimeItem(
                            canonicalKey = CustomCollectionLogic.canonicalItemKey(
                                anilistId = entry.anilistId,
                                sourceId = entry.sourceId,
                                animeId = entry.id
                            ),
                            anilistId = entry.anilistId,
                            title = entry.title,
                            posterUrl = entry.thumbnailUrl,
                            format = entry.mediaType
                        )
                    }
                }
                val watchlistItems = remember(state.savedAnime) {
                    state.savedAnime.filter { it.status != null }.map { entry ->
                        ShareAnimeItem(
                            canonicalKey = CustomCollectionLogic.canonicalItemKey(
                                anilistId = entry.anilistId,
                                sourceId = entry.sourceId,
                                animeId = entry.id
                            ),
                            anilistId = entry.anilistId,
                            title = entry.title,
                            posterUrl = entry.thumbnailUrl,
                            format = entry.mediaType
                        )
                    }
                }
                MyAnimeShelfSheet(
                    favorites = favoriteItems,
                    watchlist = watchlistItems,
                    collections = state.customCollections,
                    okHttpClient = app.okHttpClient,
                    initialSource = ShelfSourceType.COLLECTION,
                    initialCollectionId = activeCollection.id,
                    onDismiss = { showCollectionShareSheet = false }
                )
            }
            return
        }
    }

    if (overlay == OtakuOverlay.LibraryCategoryRoute) {
        LibraryCategoryScreen(
            category = state.selectedLibraryCategory,
            state = state,
            onBack = { vm.navigateBack() },
            onSelectCategory = vm::openLibraryCategory,
            onOpenSaved = { entry ->
                vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
            },
            onOpenHistoryDetails = { entry ->
                vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
            },
            onClearHistory = vm::clearWatchHistory,
            onRemoveHistoryEntry = vm::removeWatchHistoryEntry,
            onRestoreHistoryEntry = vm::restoreWatchHistoryEntry,
            onChangeWatchlistStatus = vm::changeWatchlistStatus,
            onRemoveFromWatchlist = vm::removeFromWatchlist,
            onRestoreWatchlistEntry = vm::restoreWatchlistEntry
        )
        return
    }

    if (overlay == OtakuOverlay.ExtensionsRoute) {
        ExtensionsScreen(
            state = state,
            onRepoUrlChange = vm::updateRepoUrlInput,
            onAddRepo = vm::addRepository,
            onRefreshRepo = vm::refreshRepository,
            onDownload = vm::downloadPlugin,
            onInstallAndLoad = vm::installAndLoadPlugin,
            onApproveAndLoad = vm::approveAndLoadPlugin,
            onUnload = vm::unloadPlugin,
            onRemove = vm::removePlugin,
            onBack = { vm.navigateBack() }
        )
        return
    }

    if (overlay == OtakuOverlay.SettingsRoute) {
        val dlPrefs by app.downloadStore.preferences.collectAsStateWithLifecycle()
        val dlRecords by app.downloadStore.records.collectAsStateWithLifecycle()
        val dlStats = remember(dlRecords) { app.downloadManager.getStats() }
        SettingsScreen(
            state = state,
            autoCheckUpdates = autoCheckUpdates,
            hasUpdateAvailable = hasUpdateAvailable,
            onSetAutoCheckUpdates = updateVm::setAutoCheckEnabled,
            onCheckForUpdates = { updateVm.checkForUpdates(app, manual = true) },
            onBack = { vm.navigateBack() },
            onUpdatePlayerPrefs = vm::updatePlayerPreferences,
            onOpenSubtitleSettings = vm::openSubtitleSettings,
            onOpenExtensions = vm::openExtensions,
            onRestoreActiveExtensions = vm::restoreActiveExtensions,
            onOpenLibrary = { vm.selectTab(OtakuTab.LIBRARY) },
            onOpenHelp = vm::openHelp,
            onOpenAbout = vm::openAbout,
            onOpenDiagnostics = vm::openDiagnostics,
            onDisableDeveloperMode = { vm.setDeveloperModeEnabled(false) },
            onClearSearchHistory = vm::clearSearchHistory,
            onClearWatchHistory = vm::clearWatchHistory,
            onClearMetadataCache = vm::clearMetadataCache,
            downloadPrefs = dlPrefs,
            downloadStats = dlStats,
            onUpdateDownloadPrefs = app.downloadManager::updatePreferences,
            onCustomDownloadFolderPicked = { uri ->
                app.downloadStorageManager.persistCustomFolderPermission(uri)
                app.downloadManager.updatePreferences(
                    dlPrefs.copy(
                        storageLocation = com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.CUSTOM_FOLDER,
                        customTreeUri = uri.toString()
                    )
                )
            },
            onSetPersonalizedRecs = vm::setPersonalizedRecommendationsEnabled,
            onSetSurpriseRecs = vm::setSurpriseRecommendationsEnabled,
            onUndoRejectedRec = vm::undoRecommendationNotForMe,
            onClearRecFeedback = vm::clearRecommendationFeedback,
            onRestoreHiddenGroup = vm::restoreRecommendationGroup,
            onOpenRecommendations = { vm.openRecommendations() },
            onSetReminderNotifications = toggleReminderNotifications,
            onSetReminderWatchingDays = vm::setReminderWatchingThresholdDays,
            onSetReminderPlanToWatchDays = vm::setReminderPlanToWatchThresholdDays,
            onSetReminderFrequencyDays = vm::setReminderFrequencyDays,
            onShowOnboarding = {
                reopenedOnboardingStep = 0
                reopenedOnboarding = true
            },
            onShowWhatsNew = { showWhatsNewSheet = true },
            initialCategoryName = state.settingsInitialCategory
        )
        if (showWhatsNewSheet) {
            WhatsNewSheet(
                installedVersionName = BuildConfig.VERSION_NAME,
                onDismiss = {
                    if (OnboardingLogic.compareSemver(
                            BuildConfig.VERSION_NAME,
                            OnboardingLogic.TARGET_HIGHLIGHTS_VERSION
                        ) >= 0
                    ) {
                        app.onboardingStore.acknowledgeWhatsNew(BuildConfig.VERSION_NAME)
                    }
                    showWhatsNewSheet = false
                }
            )
        }
        if (updateSheetVisible) {
            UpdateBottomSheet(
                state = updateState,
                lastCheckMs = lastCheckMs,
                onCheckAgain = { updateVm.checkForUpdates(app, manual = true) },
                onStartDownload = { updateVm.startDownload(app) },
                onCancelDownload = { updateVm.cancelDownload(app) },
                onInstallUpdate = { updateVm.installUpdate(app) },
                onOpenUnknownSourcesSettings = { updateVm.openUnknownSourcesSettings(app) },
                onRecheckPermission = { updateVm.recheckInstallPermissionAndProceed(app) },
                onDismiss = { updateVm.dismissSheet(app) }
            )
        }
        return
    }

    if (overlay == OtakuOverlay.SubtitleSettingsRoute) {
        SubtitleSettingsScreen(
            prefs = state.playerPrefs.subtitleAppearance,
            onUpdatePrefs = vm::updateSubtitleAppearance,
            onBack = { vm.navigateBack() }
        )
        return
    }

    if (overlay == OtakuOverlay.DownloadsRoute) {
        val dlRecords by app.downloadStore.records.collectAsStateWithLifecycle()
        val dlStats = remember(dlRecords) { app.downloadManager.getStats() }
        com.jeiziproductions.yipyip.otaku.ui.screens.DownloadsOverviewScreen(
            records = dlRecords,
            stats = dlStats,
            onBack = { vm.navigateBack() },
            onOpenSettings = { vm.openSettings() },
            onOpenAnimeDetails = vm::openAnimeDownloadDetails,
            onPause = app.downloadManager::pause,
            onResume = app.downloadManager::resume,
            onCancel = app.downloadManager::cancel,
            onRetry = app.downloadManager::retry,
            onRemove = app.downloadManager::delete,
            onChooseAnother = { record ->
                val summary = com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary(
                    id = record.animeId,
                    url = record.episodeUrl,
                    title = record.animeTitle,
                    thumbnailUrl = record.thumbnailUrl,
                    sourceId = record.sourceId
                )
                vm.openAnime(summary, sourceNameHint = record.sourceName)
            },
            onDiscoverAnime = {
                vm.navigateBack()
                vm.selectTab(OtakuTab.HOME)
            }
        )
        return
    }

    if (overlay is OtakuOverlay.AnimeDownloadDetailsRoute) {
        val dlRecords by app.downloadStore.records.collectAsStateWithLifecycle()
        com.jeiziproductions.yipyip.otaku.ui.screens.AnimeDownloadDetailsScreen(
            canonicalAnimeKey = overlay.canonicalAnimeKey,
            records = dlRecords,
            onBack = { vm.navigateBack() },
            onPlayOffline = { record ->
                val playable = app.downloadManager.resolvePlayableOfflineCandidate(
                    canonicalEpisodeKey = record.canonicalEpisodeKey,
                    dubStatus = record.dubStatus
                )
                if (playable != null) {
                    val ep = com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode(
                        id = record.episodeId,
                        url = record.episodeUrl,
                        name = record.episodeName,
                        episodeNumber = record.episodeNumber,
                        season = record.season,
                        dubStatus = record.dubStatus
                    )
                    vm.startPlayback(ep, playable)
                } else {
                    android.widget.Toast.makeText(
                        app,
                        "This downloaded episode is no longer available on your device.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDeleteDownload = app.downloadManager::delete,
            onDeleteAll = { ids -> ids.forEach(app.downloadManager::delete) },
            onRetry = app.downloadManager::retry
        )
        return
    }

    if (overlay == OtakuOverlay.DataRoute) {
        val viewingStats = remember(state.savedAnime, state.watchHistory, state.episodeProgress) {
            vm.computeViewingStats()
        }
        DataDashboardScreen(
            state = state,
            stats = viewingStats,
            onBack = { vm.navigateBack() },
            onOpenRecommendations = vm::openRecommendations,
            onOpenWatchlistReminders = vm::openWatchlistReminders,
            onOpenWatchHistory = { vm.openLibraryCategory(LibraryCategory.HISTORY) },
            onOpenLibrary = { vm.selectTab(OtakuTab.LIBRARY) },
            onOpenHistoryEntry = { entry ->
                vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
            },
            onClearSearchHistory = vm::clearSearchHistory,
            onClearWatchHistory = vm::clearWatchHistory,
            onClearMetadataCache = { app.aniListClient.clearCache() }
        )
        return
    }

    if (overlay == OtakuOverlay.RecommendationsRoute) {
        val savedAniListIds = remember(state.savedAnime) {
            state.savedAnime.mapNotNull { it.anilistId }.toSet()
        }
        RecommendationsScreen(
            feed = state.recommendationFeed,
            interested = state.interestedRecommendations,
            savedAniListIds = savedAniListIds,
            initialTab = state.recommendationsInitialTab,
            hiddenGroups = state.hiddenRecommendationGroups,
            personalizedEnabled = state.recommendationPrefs.personalizedEnabled,
            onBack = { vm.navigateBack() },
            onOpenAniListAnime = vm::openAniListAnime,
            onMarkInterested = vm::markRecommendationInterested,
            onRemoveInterested = vm::removeRecommendationInterested,
            onMarkNotForMe = vm::markRecommendationNotForMe,
            onSaveToWatchlist = vm::saveRecommendationToWatchlist,
            onHideGroup = vm::hideRecommendationGroup,
            onRestoreGroup = vm::restoreRecommendationGroup,
            onOpenSourceAnime = vm::openRecommendationAnchorAnime
        )
        return
    }

    if (overlay == OtakuOverlay.WatchlistRemindersRoute) {
        WatchlistRemindersScreen(
            snapshot = state.reminderSnapshot,
            preferences = state.reminderPrefs,
            suppressedCount = state.reminderSuppressedCount,
            onBack = { vm.navigateBack() },
            onOpenAnime = { entry -> vm.openAnime(entry.toAnimeSummary(), entry.sourceName) },
            onContinueWatching = { entry ->
                val hist = state.watchHistory.firstOrNull { it.animeId == entry.id }
                if (hist != null) vm.resumeHistoryEntry(hist) else vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
            },
            onSnooze = vm::snoozeReminder,
            onUnsnooze = vm::unsnoozeReminder,
            onDontRemind = vm::suppressReminder,
            onMarkOnHold = vm::markSavedAnimeOnHold,
            onClearSuppressed = vm::clearSuppressedReminders,
            onOpenReminderSettings = vm::openReminderSettings
        )
        return
    }

    if (overlay == OtakuOverlay.AboutRoute) {
        AboutOtakuScreen(
            developerModeEnabled = state.playerPrefs.developerModeEnabled,
            onEnableDeveloperMode = { vm.setDeveloperModeEnabled(true) },
            onBack = { vm.navigateBack() }
        )
        return
    }

    if (overlay == OtakuOverlay.HelpCenterRoute) {
        com.jeiziproductions.yipyip.otaku.ui.screens.HelpCenterScreen(
            onOpenHelp = vm::openHelp,
            onShowOnboarding = {
                reopenedOnboardingStep = 0
                reopenedOnboarding = true
            },
            onBack = { vm.navigateBack() }
        )
        return
    }

    if (overlay is OtakuOverlay.HelpRoute) {
        HelpGuideScreen(
            topic = overlay.topic,
            onOpenExtensions = vm::openExtensions,
            onBack = { vm.navigateBack() },
            onOpenSearch = {
                vm.navigateBack()
                vm.selectTab(OtakuTab.SEARCH)
            },
            onOpenHome = {
                vm.navigateBack()
                vm.selectTab(OtakuTab.HOME)
            },
            onOpenLibrary = {
                vm.selectTab(OtakuTab.LIBRARY)
            },
            onOpenPlayerGestures = {
                vm.openHelp(com.jeiziproductions.yipyip.otaku.ui.screens.HelpTopic.PLAYER_GESTURES)
            },
            onOpenDownloads = vm::openDownloads,
            onOpenSubtitleSettings = vm::openSubtitleSettings,
            onOpenSettings = vm::openSettings,
            onOpenUpdates = { updateVm.openUpdateSheet(app) },
            activeExtensionCount = state.animeSources.size,
            volumeBoostEnabled = state.playerPrefs.volumeBoostEnabled
        )
        return
    }

    if (overlay == OtakuOverlay.AnimeDetailsRoute) {
        val downloadRecords by app.downloadStore.records.collectAsStateWithLifecycle()
        val downloadPrefs by app.downloadStore.preferences.collectAsStateWithLifecycle()
        val dlScope = rememberCoroutineScope()
        var downloadTargetEpisode by remember { mutableStateOf<com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode?>(null) }
        var downloadCandidates by remember { mutableStateOf<List<com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate>>(emptyList()) }
        var isResolvingDownload by remember { mutableStateOf(false) }
        var downloadResolveError by remember { mutableStateOf<String?>(null) }
        var showSingleShareSheet by remember { mutableStateOf(false) }

        AnimeDetailsScreen(
            state = state,
            onBack = { vm.navigateBack() },
            onSetAutoLibraryStatus = vm::setAutoLibraryStatusForCurrentAnime,
            onSetLibraryStatus = vm::setLibraryStatusForCurrentAnime,
            onClearLibraryStatus = vm::clearLibraryStatusForCurrentAnime,
            onToggleFavorite = vm::toggleFavoriteCurrentAnime,
            onToggleCollection = vm::toggleCurrentAnimeInCollection,
            onCreateCollectionAndAdd = vm::createCollectionAndAddCurrentAnime,
            onOpenCorrectMatch = vm::openCorrectMatchSheet,
            onDismissCorrectMatch = vm::dismissCorrectMatchSheet,
            onSearchCorrectMatch = vm::searchAniListMatches,
            onSelectCorrectMatch = vm::applyAniListMatch,
            onOpenFindSources = vm::openFindSources,
            onUpdateFindSourceQuery = vm::updateFindSourceQuery,
            onClearSourceAndRetryAutoMatch = vm::clearSourceAndRetryAutoMatch,
            onDismissFindSources = vm::dismissFindSourcesSheet,
            onSelectFoundSource = vm::selectFoundProviderSource,
            onOpenSourceSwitcher = vm::openSourceSwitcher,
            onDismissSourceSwitcher = vm::dismissSourceSwitcher,
            onSearchAlternateSource = vm::searchAlternateSource,
            onSelectAlternateSourceMatch = vm::selectAlternateSourceMatch,
            onOpenRecommendation = { rec, sourceName -> vm.openAnime(rec, sourceNameHint = sourceName) },
            onSelectEpisode = { ep, dub, season ->
                vm.resolveEpisode(ep, dubFilter = dub, seasonFilter = season)
            },
            onSetEpisodeWatchedOverride = vm::setEpisodeWatchedOverride,
            downloadRecords = downloadRecords,
            onRequestDownload = { ep ->
                val curAnime = state.currentAnime ?: return@AnimeDetailsScreen
                downloadTargetEpisode = ep
                downloadCandidates = emptyList()
                downloadResolveError = null
                isResolvingDownload = true
                dlScope.launch {
                    when (val res = app.sourceRouter.resolveStreams(curAnime.sourceId, ep)) {
                        is com.jeiziproductions.yipyip.otaku.core.error.SourceResult.Success -> {
                            val supported = res.data.filter {
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.detectFormat(it) != null
                            }
                            downloadCandidates = supported
                            downloadResolveError = if (supported.isEmpty()) {
                                "No downloadable streams were returned for this episode."
                            } else null
                            isResolvingDownload = false
                        }
                        is com.jeiziproductions.yipyip.otaku.core.error.SourceResult.Failure -> {
                            downloadResolveError = res.error.message
                            isResolvingDownload = false
                        }
                    }
                }
            },
            onPlayOfflineEpisode = { ep, record ->
                val playable = app.downloadManager.resolvePlayableOfflineCandidate(
                    canonicalEpisodeKey = record.canonicalEpisodeKey,
                    dubStatus = record.dubStatus
                )
                if (playable != null) {
                    vm.startPlayback(ep, playable)
                } else {
                    android.widget.Toast.makeText(
                        app,
                        "Offline file is unavailable or missing.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onPauseDownload = app.downloadManager::pause,
            onResumeDownload = app.downloadManager::resume,
            onCancelDownload = app.downloadManager::cancel,
            onShowDownload = { canonicalAnimeKey ->
                vm.openAnimeDownloadDetails(canonicalAnimeKey)
            },
            onRetryEpisodes = vm::retryLoadEpisodes,
            onLoadExtension = vm::loadExtensionForCurrentAnime,
            onOpenExtensions = vm::openExtensionsFromDetails,
            onSelectStream = vm::startPlayback,
            onSetDefaultServer = vm::setPreferredServerHost,
            onDismissStreamPicker = vm::dismissStreamPicker,
            isPinned = state.currentAnime?.let { cur ->
                val alId = state.animeDetails?.anilistId ?: state.currentAniListMedia?.id
                val key = com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeLogic.canonicalKey(
                    anilistId = alId,
                    sourceId = cur.sourceId,
                    animeId = cur.id
                )
                com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeLogic.isPinned(state.pinnedAnime, key)
            } ?: false,
            onTogglePin = {
                val cur = state.currentAnime ?: return@AnimeDetailsScreen
                val details = state.animeDetails
                val alId = details?.anilistId ?: state.currentAniListMedia?.id
                val key = com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeLogic.canonicalKey(
                    anilistId = alId,
                    sourceId = cur.sourceId,
                    animeId = cur.id
                )
                vm.togglePinnedAnime(
                    com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeEntry(
                        canonicalKey = key,
                        anilistId = alId,
                        animeId = cur.id,
                        animeUrl = cur.url,
                        title = details?.title ?: cur.title,
                        thumbnailUrl = details?.thumbnailUrl ?: cur.thumbnailUrl,
                        sourceId = cur.sourceId,
                        sourceName = state.currentSourceName.ifBlank { cur.sourceId },
                        pinnedAtMs = System.currentTimeMillis()
                    )
                )
            },
            onShareAnime = { showSingleShareSheet = true }
        )

        if (showSingleShareSheet) {
            val cur = state.currentAnime
            if (cur != null) {
                val details = state.animeDetails
                val media = state.currentAniListMedia
                val shareItem = remember(cur, details, media) {
                    val alId = details?.anilistId ?: media?.id
                    val key = CustomCollectionLogic.canonicalItemKey(
                        anilistId = alId,
                        sourceId = cur.sourceId,
                        animeId = cur.id
                    )
                    val scoreInt = media?.averageScore ?: details?.score?.let {
                        if (it <= 10f) (it * 10f).toInt() else it.toInt()
                    }
                    ShareAnimeItem(
                        canonicalKey = key,
                        anilistId = alId,
                        title = details?.title ?: cur.title,
                        posterUrl = details?.thumbnailUrl ?: cur.thumbnailUrl ?: media?.coverImageUrl,
                        genres = details?.genres?.takeIf { it.isNotEmpty() } ?: media?.genres.orEmpty(),
                        seasonYear = details?.year ?: media?.seasonYear,
                        averageScore = scoreInt,
                        format = media?.format ?: details?.mediaType ?: cur.mediaType
                    )
                }
                SingleAnimeShareSheet(
                    anime = shareItem,
                    okHttpClient = app.okHttpClient,
                    onDismiss = { showSingleShareSheet = false }
                )
            }
        }

        downloadTargetEpisode?.let { targetEp ->
            val currentSourceId = state.currentAnime?.sourceId.orEmpty()
            val serverSuccessCounts = remember(downloadTargetEpisode) { app.downloadManager.getServerSuccessCounts() }
            val activeFailedUrls = remember(downloadTargetEpisode) { app.downloadManager.getActiveFailedUrls() }
            com.jeiziproductions.yipyip.otaku.ui.screens.DownloadEpisodeSheet(
                episode = targetEp,
                sourceId = currentSourceId,
                candidates = downloadCandidates,
                isLoading = isResolvingDownload,
                errorMessage = downloadResolveError,
                downloadPrefs = downloadPrefs,
                serverSuccessCounts = serverSuccessCounts,
                failedUrls = activeFailedUrls,
                onConfirmDownload = { candidate, fallbacks ->
                    val curAnime = state.currentAnime ?: return@DownloadEpisodeSheet
                    val alId = state.animeDetails?.anilistId ?: state.currentAniListMedia?.id
                    val canonAnimeKey = com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic.canonicalAnimeKey(
                        anilistId = alId,
                        sourceId = curAnime.sourceId,
                        animeId = curAnime.id
                    )
                    val canonEpKey = com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic.canonicalEpisodeKey(
                        animeKey = canonAnimeKey,
                        season = targetEp.season,
                        episodeNumber = targetEp.episodeNumber,
                        episodeId = targetEp.id
                    )
                    val subUrl = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.resolveBestSubtitleUrl(
                        subtitles = candidate.subtitles,
                        globalPreferredLang = state.playerPrefs.preferredSubtitleLanguage
                    )
                    val chosenSub = candidate.subtitles.firstOrNull { it.url == subUrl }
                    val result = app.downloadManager.enqueueChecked(
                        canonicalAnimeKey = canonAnimeKey,
                        canonicalEpisodeKey = canonEpKey,
                        anilistId = alId,
                        anime = curAnime,
                        sourceName = state.currentSourceName.ifBlank { curAnime.sourceId },
                        episode = targetEp,
                        stream = candidate,
                        subtitleTrack = chosenSub,
                        fallbackCandidates = fallbacks
                    )
                    downloadTargetEpisode = null
                    val toastMsg = when (result) {
                        is com.jeiziproductions.yipyip.otaku.core.downloads.OtakuDownloadManager.EnqueueResult.Enqueued ->
                            "Added ${targetEp.name} to downloads."
                        is com.jeiziproductions.yipyip.otaku.core.downloads.OtakuDownloadManager.EnqueueResult.AlreadyActive ->
                            "This episode is already downloading."
                        is com.jeiziproductions.yipyip.otaku.core.downloads.OtakuDownloadManager.EnqueueResult.AlreadyCompleted ->
                            "This episode is already downloaded."
                        is com.jeiziproductions.yipyip.otaku.core.downloads.OtakuDownloadManager.EnqueueResult.Unsupported ->
                            result.message
                    }
                    android.widget.Toast.makeText(app, toastMsg, android.widget.Toast.LENGTH_SHORT).show()
                },
                onDismiss = { downloadTargetEpisode = null }
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = OtakuColors.Background,
            bottomBar = {
                OtakuBottomNavBar(
                    selectedTab = state.selectedTab,
                    onSelectTab = vm::selectTab
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                val tabDensity = LocalDensity.current
                val enterOffsetPx = remember(tabDensity) {
                    with(tabDensity) { OtakuMotion.TabSlideOffsetDp.dp.roundToPx() }
                }
                val exitOffsetPx = remember(tabDensity) {
                    with(tabDensity) { OtakuMotion.TabExitSlideOffsetDp.dp.roundToPx() }
                }
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        if (reducedMotion) {
                            (EnterTransition.None togetherWith ExitTransition.None)
                                .using(SizeTransform(clip = false))
                        } else {
                            val tabs = OtakuTab.entries
                            val direction = if (tabs.indexOf(targetState) >= tabs.indexOf(initialState)) 1 else -1
                            val enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = OtakuMotion.IncomingMs,
                                    delayMillis = 40,
                                    easing = OtakuMotion.EmphasizedDecelerate
                                )
                            ) + slideInHorizontally(
                                animationSpec = tween(
                                    durationMillis = OtakuMotion.IncomingMs,
                                    easing = OtakuMotion.EmphasizedDecelerate
                                )
                            ) { direction * enterOffsetPx }
                            val exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = OtakuMotion.OutgoingMs,
                                    easing = OtakuMotion.AccelerateEasing
                                )
                            ) + slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = OtakuMotion.OutgoingMs,
                                    easing = OtakuMotion.AccelerateEasing
                                )
                            ) { -direction * exitOffsetPx }
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        }
                    },
                    label = "otaku_tab_transition"
                ) { tab ->
                    tabSaveableStateHolder.SaveableStateProvider(key = tab.name) {
                        when (tab) {
                            OtakuTab.HOME -> HomeScreen(
                                state = state,
                                hideHeaderLogo = showStartupSplash,
                                onHeaderLogoBounds = { homeLogoBounds = it },
                                onOpenSearch = { vm.selectTab(OtakuTab.SEARCH) },
                                onOpenLibrary = { _ -> vm.openLibraryCategory(LibraryCategory.HISTORY) },
                                onOpenExtensions = vm::openExtensions,
                                onResumeHistory = vm::resumeHistoryEntry,
                                onOpenHistoryDetails = { entry ->
                                    vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
                                },
                                onOpenAniListAnime = vm::openAniListAnime,
                                onOpenSeeAll = vm::openSeeAll,
                                onOpenGenre = vm::openGenres,
                                onOpenAiringCalendar = vm::openAiringCalendar,
                                onRefreshDiscovery = vm::refreshDiscovery,
                                onSaveHomeLayout = vm::saveHomeLayout,
                                onOpenRecommendations = vm::openRecommendations,
                                onScrollingChanged = { isHomeScrolling = it },
                                onDismissContinueWatching = vm::dismissFromContinueWatching,
                                onUndoDismissContinueWatching = vm::restoreToContinueWatching,
                                onOpenPinnedAnime = { entry ->
                                    vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
                                },
                                onUnpinAnime = vm::unpinAnime,
                                isHomeActive = state.selectedTab == OtakuTab.HOME &&
                                    state.activeOverlay == null &&
                                    !state.showStreamPicker &&
                                    !showStartupSplash,
                                onSelectHomeGenre = vm::selectHomeGenre,
                                onRetryHomeGenre = { vm.loadHomeGenreFeed(state.homeSelectedGenre, forceRefresh = true) },
                                onSelectHomeCalendarOption = vm::selectHomeCalendarOption
                            )
                    OtakuTab.SEARCH -> SearchScreen(
                        state = state,
                        onQueryChange = vm::updateSearchQuery,
                        onSearch = vm::runSearch,
                        onShuffle = vm::shuffleAnime,
                        onExitShuffle = vm::exitShuffleMode,
                        onApplyFilters = vm::applySearchFilters,
                        onClearFilters = vm::clearSearchFilters,
                        onOpenFilters = vm::ensureFilterMetadataLoaded,
                        onLoadCatalog = { vm.loadAniListCatalog(reset = true) },
                        onLoadMoreCatalog = { vm.loadAniListCatalog(reset = false) },
                        onOpenAniListAnime = vm::openAniListAnime,
                        onOpenBrowseGroup = vm::openBrowseForProvider,
                        onOpenAnime = { anime, sourceName -> vm.openAnime(anime, sourceNameHint = sourceName) },
                        onRemoveHistoryItem = vm::removeSearchHistoryItem,
                        onClearHistory = vm::clearSearchHistory,
                        onOpenExtensions = vm::openExtensions
                    )
                    OtakuTab.LIBRARY -> {
                        val libDlRecords by app.downloadStore.records.collectAsStateWithLifecycle()
                        val libDlStats = remember(libDlRecords) { app.downloadManager.getStats() }
                        var showLibraryShareSheet by remember { mutableStateOf(false) }
                        LibraryScreen(
                            state = state,
                            onOpenSearch = { vm.selectTab(OtakuTab.SEARCH) },
                            onOpenCategory = vm::openLibraryCategory,
                            onOpenSaved = { entry ->
                                vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
                            },
                            onOpenHistoryDetails = { entry ->
                                vm.openAnime(entry.toAnimeSummary(), entry.sourceName)
                            },
                            onOpenCollection = { col -> vm.openCollection(col.id) },
                            onCreateCollection = { name, desc -> vm.createCollection(name, desc) },
                            onOpenInterestedAll = {
                                vm.openRecommendations(com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab.INTERESTED)
                            },
                            onOpenAniListAnime = vm::openAniListAnime,
                            downloadCompletedCount = libDlStats.completedCount,
                            downloadActiveCount = libDlStats.activeCount,
                            downloadTotalBytes = libDlStats.totalDownloadedBytes,
                            onOpenDownloads = vm::openDownloads,
                            onShareLibrary = { showLibraryShareSheet = true },
                            onChangeWatchlistStatus = vm::changeWatchlistStatus,
                            onRemoveFromWatchlist = vm::removeFromWatchlist,
                            onRestoreWatchlistEntry = vm::restoreWatchlistEntry
                        )
                        if (showLibraryShareSheet) {
                            val favoriteItems = remember(state.savedAnime) {
                                state.savedAnime.filter { it.isFavorite }.map { entry ->
                                    ShareAnimeItem(
                                        canonicalKey = CustomCollectionLogic.canonicalItemKey(
                                            anilistId = entry.anilistId,
                                            sourceId = entry.sourceId,
                                            animeId = entry.id
                                        ),
                                        anilistId = entry.anilistId,
                                        title = entry.title,
                                        posterUrl = entry.thumbnailUrl,
                                        format = entry.mediaType
                                    )
                                }
                            }
                            val watchlistItems = remember(state.savedAnime) {
                                state.savedAnime.filter { it.status != null }.map { entry ->
                                    ShareAnimeItem(
                                        canonicalKey = CustomCollectionLogic.canonicalItemKey(
                                            anilistId = entry.anilistId,
                                            sourceId = entry.sourceId,
                                            animeId = entry.id
                                        ),
                                        anilistId = entry.anilistId,
                                        title = entry.title,
                                        posterUrl = entry.thumbnailUrl,
                                        format = entry.mediaType
                                    )
                                }
                            }
                            MyAnimeShelfSheet(
                                favorites = favoriteItems,
                                watchlist = watchlistItems,
                                collections = state.customCollections,
                                okHttpClient = app.okHttpClient,
                                initialSource = ShelfSourceType.FAVORITES,
                                onDismiss = { showLibraryShareSheet = false }
                            )
                        }
                    }
                    OtakuTab.YIPYIP -> {
                        var showQuickSourcePicker by remember { mutableStateOf(false) }
                        var showQuickSubtitleSheet by remember { mutableStateOf(false) }
                        var showQuickSubtitleLangPicker by remember { mutableStateOf(false) }
                        var showQuickRecsSheet by remember { mutableStateOf(false) }
                        var showChangelogSheet by remember { mutableStateOf(false) }

                        YipyipScreen(
                            state = state,
                            hasUpdateAvailable = hasUpdateAvailable,
                            onOpenExtensions = vm::openExtensions,
                            onOpenData = vm::openData,
                            onOpenUpdates = { updateVm.openUpdateSheet(app) },
                            onOpenAbout = vm::openAbout,
                            onOpenSettings = vm::openSettings,
                            onOpenHelpCenter = vm::openHelpCenter,
                            onOpenSourceQuickPicker = { showQuickSourcePicker = true },
                            onOpenSubtitleQuickSheet = { showQuickSubtitleSheet = true },
                            onOpenRecommendationsQuickSheet = { showQuickRecsSheet = true },
                            onOpenWatchlistReminders = vm::openReminderSettings,
                            onOpenChangelog = { showChangelogSheet = true }
                        )

                        if (showChangelogSheet) {
                            com.jeiziproductions.yipyip.otaku.ui.screens.ChangelogBottomSheet(
                                installedVersionName = BuildConfig.VERSION_NAME,
                                onDismiss = { showChangelogSheet = false }
                            )
                        }

                        if (showQuickSourcePicker) {
                            com.jeiziproductions.yipyip.otaku.ui.screens.PreferredStreamingSourcePickerSheet(
                                selectedSourceId = state.playerPrefs.preferredStreamingSourceId,
                                sources = state.animeSources,
                                onSelectSource = { sourceId ->
                                    vm.updatePlayerPreferences(
                                        state.playerPrefs.copy(preferredStreamingSourceId = sourceId)
                                    )
                                    showQuickSourcePicker = false
                                },
                                onDismiss = { showQuickSourcePicker = false }
                            )
                        }

                        if (showQuickSubtitleSheet) {
                            com.jeiziproductions.yipyip.otaku.ui.screens.SubtitleSettingsSheet(
                                selectedLanguageCode = state.playerPrefs.preferredSubtitleLanguage,
                                onOpenLanguagePicker = {
                                    showQuickSubtitleSheet = false
                                    showQuickSubtitleLangPicker = true
                                },
                                onOpenAppearanceSettings = {
                                    showQuickSubtitleSheet = false
                                    vm.openSubtitleSettings()
                                },
                                onDismiss = { showQuickSubtitleSheet = false }
                            )
                        }

                        if (showQuickSubtitleLangPicker) {
                            com.jeiziproductions.yipyip.otaku.ui.screens.SubtitleLanguagePickerSheet(
                                selectedLanguageCode = state.playerPrefs.preferredSubtitleLanguage,
                                onSelectLanguage = { code ->
                                    vm.updatePlayerPreferences(
                                        state.playerPrefs.copy(preferredSubtitleLanguage = code)
                                    )
                                    showQuickSubtitleLangPicker = false
                                },
                                onDismiss = { showQuickSubtitleLangPicker = false }
                            )
                        }

                        if (showQuickRecsSheet) {
                            com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal(
                                title = "Recommendations",
                                subtitle = "Preferences & feedback",
                                onDismiss = { showQuickRecsSheet = false }
                            ) {
                                androidx.compose.foundation.layout.Column(
                                    modifier = androidx.compose.ui.Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 8.dp),
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                                ) {
                                    com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow(
                                        title = "Personalized Recommendations",
                                        subtitle = "For You and Because You Watched on Home",
                                        selected = state.recommendationPrefs.personalizedEnabled,
                                        onClick = {
                                            vm.setPersonalizedRecommendationsEnabled(!state.recommendationPrefs.personalizedEnabled)
                                        }
                                    )
                                    com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow(
                                        title = "Surprise Recommendations",
                                        subtitle = "Occasional suggestion when idle on Home",
                                        selected = state.recommendationPrefs.surpriseEnabled,
                                        onClick = {
                                            vm.setSurpriseRecommendationsEnabled(!state.recommendationPrefs.surpriseEnabled)
                                        }
                                    )
                                    com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow(
                                        title = "Open For You",
                                        subtitle = "View personalized suggestions",
                                        selected = false,
                                        onClick = {
                                            showQuickRecsSheet = false
                                            vm.openRecommendations(com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab.FOR_YOU)
                                        }
                                    )
                                    if (state.interestedRecommendations.isNotEmpty()) {
                                        com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow(
                                            title = "Interested (${state.interestedRecommendations.size})",
                                            subtitle = "Review saved recommendation picks",
                                            selected = false,
                                            onClick = {
                                                showQuickRecsSheet = false
                                                vm.openRecommendations(com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab.INTERESTED)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

        if (showStartupSplash) {
            OtakuStartupSplashOverlay(
                targetLogoBounds = homeLogoBounds,
                onFinished = { hasPlayedStartupSplash = true }
            )
        }
    }

    if (updateSheetVisible) {
        UpdateBottomSheet(
            state = updateState,
            lastCheckMs = lastCheckMs,
            onCheckAgain = { updateVm.checkForUpdates(app, manual = true) },
            onStartDownload = { updateVm.startDownload(app) },
            onCancelDownload = { updateVm.cancelDownload(app) },
            onInstallUpdate = { updateVm.installUpdate(app) },
            onOpenUnknownSourcesSettings = { updateVm.openUnknownSourcesSettings(app) },
            onRecheckPermission = { updateVm.recheckInstallPermissionAndProceed(app) },
            onDismiss = { updateVm.dismissSheet(app) }
        )
    }

    if (showWhatsNewSheet) {
        WhatsNewSheet(
            installedVersionName = BuildConfig.VERSION_NAME,
            onDismiss = {
                if (OnboardingLogic.compareSemver(
                        BuildConfig.VERSION_NAME,
                        OnboardingLogic.TARGET_HIGHLIGHTS_VERSION
                    ) >= 0
                ) {
                    app.onboardingStore.acknowledgeWhatsNew(BuildConfig.VERSION_NAME)
                }
                showWhatsNewSheet = false
            }
        )
    }

    activeSurpriseItem?.let { surprise ->
        SurpriseRecommendationSheet(
            item = surprise,
            onOpenAnime = { media ->
                activeSurpriseItem = null
                vm.openAniListAnime(media)
            },
            onInterested = { media ->
                vm.markRecommendationInterested(media)
                activeSurpriseItem = null
            },
            onNotForMe = { media ->
                vm.markRecommendationNotForMe(media)
                activeSurpriseItem = null
            },
            onDismissNeutral = {
                activeSurpriseItem = null
            }
        )
    }
}
