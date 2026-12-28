package com.jeiziproductions.yipyip.otaku.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.PlayerPreferences
import com.jeiziproductions.yipyip.otaku.core.library.PreferredAnimeVersion
import com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences
import com.jeiziproductions.yipyip.otaku.core.settings.SettingsDestination
import com.jeiziproductions.yipyip.otaku.core.settings.SettingsSearchIndex
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSwitch
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private enum class DestructiveSettingAction {
    CLEAR_SEARCH_HISTORY,
    CLEAR_WATCH_HISTORY,
    CLEAR_METADATA_CACHE
}

/**
 * Subpage Settings screen accessed via Yipyip > App Settings:
 * 1. Playback
 * 2. Subtitles
 * 3. Extensions & Sources
 * 4. Library & Data (with confirmations for destructive actions)
 * 5. Help & Guides
 * 6. About
 * 7. Developer Options (hidden by default; unlocked via 7 taps on version in About)
 */
@Composable
fun SettingsScreen(
    state: OtakuAppState,
    autoCheckUpdates: Boolean = true,
    hasUpdateAvailable: Boolean = false,
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onBack: () -> Unit,
    onUpdatePlayerPrefs: (PlayerPreferences) -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenExtensions: () -> Unit,
    onRestoreActiveExtensions: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenHelp: (HelpTopic) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearMetadataCache: () -> Unit,
    onSetPersonalizedRecs: (Boolean) -> Unit = {},
    onSetSurpriseRecs: (Boolean) -> Unit = {},
    onUndoRejectedRec: (Int) -> Unit = {},
    onClearRecFeedback: () -> Unit = {},
    onSetReminderNotifications: (Boolean) -> Unit = {},
    onSetReminderWatchingDays: (Int) -> Unit = {},
    onSetReminderPlanToWatchDays: (Int) -> Unit = {},
    onSetReminderFrequencyDays: (Int) -> Unit = {},
    onShowOnboarding: () -> Unit = {},
    onShowWhatsNew: () -> Unit = {},
    downloadPrefs: com.jeiziproductions.yipyip.otaku.core.downloads.DownloadPreferences =
        com.jeiziproductions.yipyip.otaku.core.downloads.DownloadPreferences(),
    downloadStats: com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageStats =
        com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageStats(),
    onUpdateDownloadPrefs: (com.jeiziproductions.yipyip.otaku.core.downloads.DownloadPreferences) -> Unit = {},
    onCustomDownloadFolderPicked: (android.net.Uri) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = state.playerPrefs
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    var searchQuery by remember { mutableStateOf("") }
    var highlightedId by remember { mutableStateOf<String?>(null) }
    var showSpeedPicker by remember { mutableStateOf(false) }
    var showThresholdPicker by remember { mutableStateOf(false) }
    var showVersionPicker by remember { mutableStateOf(false) }
    var showSubtitleLangPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showDownloadLocationPicker by remember { mutableStateOf(false) }
    var showParallelDownloadsPicker by remember { mutableStateOf(false) }
    val customFolderLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onCustomDownloadFolderPicked(uri)
        }
    }
    var showManageRecsSheet by remember { mutableStateOf(false) }
    var showWatchingDaysPicker by remember { mutableStateOf(false) }
    var showPtwDaysPicker by remember { mutableStateOf(false) }
    var showFrequencyPicker by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<DestructiveSettingAction?>(null) }
    val q = searchQuery.trim()
    val isSearching = q.isNotEmpty()

    val searchResults = remember(q, prefs.developerModeEnabled) {
        SettingsSearchIndex.search(query = q, developerModeEnabled = prefs.developerModeEnabled)
    }
    val matchedDestinations = remember(searchResults) {
        searchResults.map { it.destination }.toSet()
    }

    fun show(dest: SettingsDestination): Boolean = !isSearching || dest in matchedDestinations

    val showSpeed = show(SettingsDestination.PLAYBACK_SPEED)
    val showAutoplay = show(SettingsDestination.AUTOPLAY)
    val showAutoMark = show(SettingsDestination.AUTO_MARK_WATCHED)
    val showThreshold = show(SettingsDestination.COMPLETION_THRESHOLD)
    val showPreferredVersion = show(SettingsDestination.PREFERRED_ANIME_VERSION)
    val showPreferredSource = show(SettingsDestination.PREFERRED_STREAMING_SOURCE)
    val showPreferredSubLang = show(SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE)
    val showSubtitles = show(SettingsDestination.SUBTITLE_APPEARANCE)
    val showManageExt = show(SettingsDestination.MANAGE_EXTENSIONS)
    val showRestoreExt = show(SettingsDestination.RESTORE_EXTENSIONS)
    val showSourceHelp = show(SettingsDestination.SOURCE_TROUBLESHOOTING)
    val showDlLocation = show(SettingsDestination.DOWNLOAD_LOCATION)
    val showDlWifi = show(SettingsDestination.DOWNLOAD_WIFI_ONLY)
    val showDlParallel = show(SettingsDestination.DOWNLOAD_PARALLEL_LIMIT)
    val showDlUsage = show(SettingsDestination.DOWNLOAD_STORAGE_USAGE)
    val showLibrary = show(SettingsDestination.MANAGE_LIBRARY)
    val showSearchHist = show(SettingsDestination.CLEAR_SEARCH_HISTORY)
    val showWatchHist = show(SettingsDestination.CLEAR_WATCH_HISTORY)
    val showMetaCache = show(SettingsDestination.CLEAR_METADATA_CACHE)
    val showPersonalizedRecs = show(SettingsDestination.PERSONALIZED_RECOMMENDATIONS)
    val showSurpriseRecs = show(SettingsDestination.SURPRISE_RECOMMENDATIONS)
    val showManageRecs = show(SettingsDestination.MANAGE_RECOMMENDATIONS)
    val showRemNotif = show(SettingsDestination.WATCHLIST_NOTIFICATIONS)
    val showRemWatching = show(SettingsDestination.WATCHING_REMINDER_THRESHOLD)
    val showRemPtw = show(SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD)
    val showRemFreq = show(SettingsDestination.REMINDER_FREQUENCY)
    val showAutoUpdates = show(SettingsDestination.AUTO_CHECK_UPDATES)
    val showCheckUpdates = show(SettingsDestination.CHECK_UPDATES)
    val showVersion = show(SettingsDestination.INSTALLED_VERSION)
    val showUpdates = showAutoUpdates || showCheckUpdates || showVersion
    val showGettingStarted = show(SettingsDestination.HELP_GETTING_STARTED)
    val showGestures = show(SettingsDestination.HELP_PLAYER_GESTURES)
    val showExtGuide = show(SettingsDestination.HELP_EXTENSION_SETUP)
    val showTrouble = show(SettingsDestination.HELP_TROUBLESHOOTING)
    val showOnboardingRow = show(SettingsDestination.SHOW_ONBOARDING)
    val showWhatsNewRow = show(SettingsDestination.WHATS_NEW)
    val showAbout = show(SettingsDestination.ABOUT)
    val showDevDiag = prefs.developerModeEnabled && show(SettingsDestination.DEVELOPER_DIAGNOSTICS)
    val showDevLogs = prefs.developerModeEnabled && show(SettingsDestination.EXTENSION_LOGS)
    val showDevBackend = prefs.developerModeEnabled && show(SettingsDestination.BACKEND_TESTING)
    val showDevDisable = prefs.developerModeEnabled && show(SettingsDestination.DISABLE_DEVELOPER_MODE)
    val showDevSection = showDevDiag || showDevLogs || showDevBackend || showDevDisable

    fun handleSearchJump(dest: SettingsDestination, id: String) {
        highlightedId = id
        when (dest) {
            SettingsDestination.PLAYBACK_SPEED -> showSpeedPicker = true
            SettingsDestination.COMPLETION_THRESHOLD -> showThresholdPicker = true
            SettingsDestination.PREFERRED_ANIME_VERSION -> showVersionPicker = true
            SettingsDestination.PREFERRED_STREAMING_SOURCE -> showSourcePicker = true
            SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE -> showSubtitleLangPicker = true
            SettingsDestination.SUBTITLE_APPEARANCE -> onOpenSubtitleSettings()
            SettingsDestination.MANAGE_EXTENSIONS -> onOpenExtensions()
            SettingsDestination.RESTORE_EXTENSIONS -> {
                onRestoreActiveExtensions()
                Toast.makeText(context, "Restoring approved extensions...", Toast.LENGTH_SHORT).show()
            }
            SettingsDestination.SOURCE_TROUBLESHOOTING -> onOpenHelp(HelpTopic.TROUBLESHOOTING)
            SettingsDestination.DOWNLOAD_LOCATION -> showDownloadLocationPicker = true
            SettingsDestination.DOWNLOAD_WIFI_ONLY -> {
                onUpdateDownloadPrefs(downloadPrefs.copy(wifiOnly = !downloadPrefs.wifiOnly))
            }
            SettingsDestination.DOWNLOAD_PARALLEL_LIMIT -> showParallelDownloadsPicker = true
            SettingsDestination.DOWNLOAD_STORAGE_USAGE -> {
                Toast.makeText(
                    context,
                    "${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(downloadStats.totalDownloadedBytes)} used · ${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(downloadStats.availableDeviceBytes)} free",
                    Toast.LENGTH_SHORT
                ).show()
            }
            SettingsDestination.MANAGE_LIBRARY -> onOpenLibrary()
            SettingsDestination.CLEAR_SEARCH_HISTORY -> pendingConfirm = DestructiveSettingAction.CLEAR_SEARCH_HISTORY
            SettingsDestination.CLEAR_WATCH_HISTORY -> pendingConfirm = DestructiveSettingAction.CLEAR_WATCH_HISTORY
            SettingsDestination.CLEAR_METADATA_CACHE -> pendingConfirm = DestructiveSettingAction.CLEAR_METADATA_CACHE
            SettingsDestination.MANAGE_RECOMMENDATIONS -> showManageRecsSheet = true
            SettingsDestination.WATCHING_REMINDER_THRESHOLD -> showWatchingDaysPicker = true
            SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD -> showPtwDaysPicker = true
            SettingsDestination.REMINDER_FREQUENCY -> showFrequencyPicker = true
            SettingsDestination.CHECK_UPDATES -> onCheckForUpdates()
            SettingsDestination.HELP_GETTING_STARTED -> onOpenHelp(HelpTopic.GETTING_STARTED)
            SettingsDestination.HELP_PLAYER_GESTURES -> onOpenHelp(HelpTopic.PLAYER_GESTURES)
            SettingsDestination.HELP_EXTENSION_SETUP -> onOpenHelp(HelpTopic.EXTENSION_SETUP)
            SettingsDestination.HELP_TROUBLESHOOTING -> onOpenHelp(HelpTopic.TROUBLESHOOTING)
            SettingsDestination.SHOW_ONBOARDING -> onShowOnboarding()
            SettingsDestination.WHATS_NEW -> onShowWhatsNew()
            SettingsDestination.ABOUT -> onOpenAbout()
            SettingsDestination.DEVELOPER_DIAGNOSTICS,
            SettingsDestination.EXTENSION_LOGS,
            SettingsDestination.BACKEND_TESTING -> onOpenDiagnostics()
            SettingsDestination.DISABLE_DEVELOPER_MODE -> {
                onDisableDeveloperMode()
                Toast.makeText(context, "Developer mode disabled", Toast.LENGTH_SHORT).show()
            }
            SettingsDestination.AUTOPLAY,
            SettingsDestination.AUTO_MARK_WATCHED,
            SettingsDestination.PERSONALIZED_RECOMMENDATIONS,
            SettingsDestination.SURPRISE_RECOMMENDATIONS,
            SettingsDestination.WATCHLIST_NOTIFICATIONS,
            SettingsDestination.AUTO_CHECK_UPDATES,
            SettingsDestination.INSTALLED_VERSION -> {
                searchQuery = ""
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space20)
    ) {
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                OtakuPageHeader(title = "Settings", onBack = onBack)
                OtakuSearchField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        highlightedId = null
                    },
                    placeholder = "Search settings...",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        }

        if (isSearching && searchResults.isEmpty()) {
            item(key = "settings_empty") {
                OtakuEmptyState(
                    title = "No matching settings",
                    description = "Try searching for playback, subtitles, extensions, library, updates, or help.",
                    icon = OtakuIcons.Search,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        }

        if (isSearching && searchResults.isNotEmpty()) {
            item(key = "settings_search_results") {
                SettingsGroup(
                    title = "SEARCH RESULTS (${searchResults.size})",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    searchResults.forEachIndexed { idx, entry ->
                        if (idx > 0) SettingsSimpleDivider()
                        val valueLabel = when (entry.destination) {
                            SettingsDestination.PLAYBACK_SPEED -> "${prefs.defaultSpeed}x"
                            SettingsDestination.COMPLETION_THRESHOLD -> "${prefs.watchedThresholdPercent}%"
                            SettingsDestination.PREFERRED_ANIME_VERSION -> prefs.preferredAnimeVersion.label
                            SettingsDestination.PREFERRED_STREAMING_SOURCE -> com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.resolvePreferredLabel(
                                prefs.preferredStreamingSourceId,
                                state.animeSources
                            )
                            SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE -> com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.displayNameForCode(
                                prefs.preferredSubtitleLanguage
                            )
                            SettingsDestination.DOWNLOAD_LOCATION -> downloadPrefs.storageLocation.label
                            SettingsDestination.DOWNLOAD_WIFI_ONLY -> if (downloadPrefs.wifiOnly) "On" else "Off"
                            SettingsDestination.DOWNLOAD_PARALLEL_LIMIT -> "${downloadPrefs.parallelDownloads}"
                            SettingsDestination.DOWNLOAD_STORAGE_USAGE -> com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(downloadStats.totalDownloadedBytes)
                            SettingsDestination.AUTOPLAY -> if (prefs.autoPlayNext) "On" else "Off"
                            SettingsDestination.AUTO_MARK_WATCHED -> if (prefs.autoMarkWatched) "On" else "Off"
                            SettingsDestination.PERSONALIZED_RECOMMENDATIONS -> if (state.recommendationPrefs.personalizedEnabled) "On" else "Off"
                            SettingsDestination.SURPRISE_RECOMMENDATIONS -> if (state.recommendationPrefs.surpriseEnabled) "On" else "Off"
                            SettingsDestination.WATCHLIST_NOTIFICATIONS -> if (state.reminderPrefs.notificationsEnabled) "On" else "Off"
                            SettingsDestination.WATCHING_REMINDER_THRESHOLD -> "${state.reminderPrefs.watchingThresholdDays}d"
                            SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD -> "${state.reminderPrefs.planToWatchThresholdDays}d"
                            SettingsDestination.REMINDER_FREQUENCY -> "Every ${state.reminderPrefs.frequencyDays}d"
                            SettingsDestination.AUTO_CHECK_UPDATES -> if (autoCheckUpdates) "On" else "Off"
                            SettingsDestination.INSTALLED_VERSION -> "v${BuildConfig.VERSION_NAME}"
                            else -> null
                        }
                        SettingsRow(
                            title = entry.title,
                            subtitle = "${entry.section} · ${entry.description}",
                            trailingValue = valueLabel,
                            highlighted = highlightedId == entry.id,
                            onClick = { handleSearchJump(entry.destination, entry.id) }
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
            return@LazyColumn
        }

        // 1. PLAYBACK
        if (showSpeed || showAutoplay || showAutoMark || showThreshold || showPreferredVersion) {
            item(key = "sec_playback") {
                SettingsGroup(
                    title = "PLAYBACK",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showSpeed) {
                        SettingsRow(
                            icon = OtakuIcons.Play,
                            title = "Default Playback Speed",
                            trailingValue = "${prefs.defaultSpeed}x",
                            onClick = { showSpeedPicker = true }
                        )
                        rendered = true
                    }
                    if (showAutoplay) {
                        if (rendered) SettingsInsetDivider()
                        SettingsSwitchRow(
                            icon = OtakuIcons.SkipNext,
                            title = "Autoplay Next Episode",
                            subtitle = "Continue after an episode ends",
                            checked = prefs.autoPlayNext,
                            onCheckedChange = { checked ->
                                onUpdatePlayerPrefs(prefs.copy(autoPlayNext = checked))
                            }
                        )
                        rendered = true
                    }
                    if (showAutoMark) {
                        if (rendered) SettingsInsetDivider()
                        SettingsSwitchRow(
                            icon = OtakuIcons.Check,
                            title = "Auto-mark Episodes as Watched",
                            subtitle = "Mark watched when reaching threshold",
                            checked = prefs.autoMarkWatched,
                            onCheckedChange = { checked ->
                                onUpdatePlayerPrefs(prefs.copy(autoMarkWatched = checked))
                            }
                        )
                        rendered = true
                    }
                    if (showThreshold) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.History,
                            title = "Completion Threshold",
                            subtitle = "Progress needed to mark watched",
                            trailingValue = "${prefs.watchedThresholdPercent}%",
                            onClick = { showThresholdPicker = true }
                        )
                        rendered = true
                    }
                    if (showPreferredVersion) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Subtitles,
                            title = "Preferred Anime Version",
                            subtitle = "Default to Subbed or Dubbed when available",
                            trailingValue = prefs.preferredAnimeVersion.label,
                            onClick = { showVersionPicker = true }
                        )
                    }
                }
            }
        }

        // 3. SUBTITLES
        if (showSubtitles || showPreferredSubLang) {
            item(key = "sec_subtitles") {
                SettingsGroup(
                    title = "SUBTITLES",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showPreferredSubLang) {
                        SettingsRow(
                            icon = OtakuIcons.Subtitles,
                            title = "Preferred Subtitle Language",
                            subtitle = "Falls back to English when unavailable",
                            trailingValue = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.displayNameForCode(
                                prefs.preferredSubtitleLanguage
                            ),
                            onClick = { showSubtitleLangPicker = true }
                        )
                        rendered = true
                    }
                    if (showSubtitles) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Subtitles,
                            title = "Subtitle Appearance",
                            subtitle = "Position, size, font, colors & styling",
                            onClick = onOpenSubtitleSettings
                        )
                    }
                }
            }
        }

        // 4. EXTENSIONS & SOURCES
        if (showPreferredSource || showManageExt || showRestoreExt || showSourceHelp) {
            item(key = "sec_extensions") {
                SettingsGroup(
                    title = "EXTENSIONS & SOURCES",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showPreferredSource) {
                        SettingsRow(
                            icon = OtakuIcons.Extensions,
                            title = "Preferred Streaming Source",
                            subtitle = "Automatic priority or default provider",
                            trailingValue = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.resolvePreferredLabel(
                                prefs.preferredStreamingSourceId,
                                state.animeSources
                            ),
                            onClick = { showSourcePicker = true }
                        )
                        rendered = true
                    }
                    if (showManageExt) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Extensions,
                            title = "Manage Extensions",
                            subtitle = "${state.repositories.size} repo(s) · ${state.animeSources.size} active",
                            onClick = onOpenExtensions
                        )
                        rendered = true
                    }
                    if (showRestoreExt) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Refresh,
                            title = "Restore Active Extensions",
                            subtitle = "Reload previously approved installed plugins",
                            onClick = {
                                onRestoreActiveExtensions()
                                Toast.makeText(
                                    context,
                                    "Restoring approved extensions...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                        rendered = true
                    }
                    if (showSourceHelp) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Info,
                            title = "Source Troubleshooting",
                            subtitle = "Fix unloaded or incompatible sources",
                            onClick = { onOpenHelp(HelpTopic.TROUBLESHOOTING) }
                        )
                    }
                }
            }
        }

        // 4b. DOWNLOADS
        if (showDlLocation || showDlWifi || showDlParallel || showDlUsage) {
            item(key = "sec_downloads") {
                SettingsGroup(
                    title = "DOWNLOADS",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showDlLocation) {
                        SettingsRow(
                            icon = OtakuIcons.Download,
                            title = "Download Location",
                            subtitle = downloadPrefs.storageLocation.description,
                            trailingValue = when (downloadPrefs.storageLocation) {
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.PUBLIC_DOWNLOADS -> "Downloads"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.APP_STORAGE -> "App"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.MOVIES_GALLERY -> "Movies"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.CUSTOM_FOLDER -> "Custom"
                            },
                            onClick = { showDownloadLocationPicker = true }
                        )
                        rendered = true
                    }
                    if (showDlWifi) {
                        if (rendered) SettingsInsetDivider()
                        SettingsSwitchRow(
                            icon = OtakuIcons.Refresh,
                            title = "Wi-Fi Only",
                            subtitle = "Pause downloads on metered mobile networks",
                            checked = downloadPrefs.wifiOnly,
                            onCheckedChange = { checked -> onUpdateDownloadPrefs(downloadPrefs.copy(wifiOnly = checked)) }
                        )
                        rendered = true
                    }
                    if (showDlParallel) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Extensions,
                            title = "Parallel Downloads",
                            subtitle = "Simultaneous offline downloads (default: 2)",
                            trailingValue = "${downloadPrefs.parallelDownloads}",
                            onClick = { showParallelDownloadsPicker = true }
                        )
                        rendered = true
                    }
                    if (showDlUsage) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Info,
                            title = "Storage Usage",
                            subtitle = "${downloadStats.completedCount} completed · ${downloadStats.queuedCount} queued · ${downloadStats.activeCount} active",
                            trailingValue = "${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(downloadStats.totalDownloadedBytes)} / ${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(downloadStats.availableDeviceBytes)} free",
                            onClick = {}
                        )
                    }
                }
            }
        }

        // 5. LIBRARY & DATA
        if (showLibrary || showSearchHist || showWatchHist || showMetaCache) {
            item(key = "sec_library") {
                SettingsGroup(
                    title = "LIBRARY & DATA",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showLibrary) {
                        SettingsRow(
                            icon = OtakuIcons.Library,
                            title = "Manage Library",
                            subtitle = "${state.savedAnime.size} saved title(s)",
                            onClick = onOpenLibrary
                        )
                        rendered = true
                    }
                    if (showSearchHist) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Search,
                            title = "Clear Search History",
                            subtitle = "${state.searchHistory.size} saved quer${if (state.searchHistory.size == 1) "y" else "ies"}",
                            onClick = { pendingConfirm = DestructiveSettingAction.CLEAR_SEARCH_HISTORY }
                        )
                        rendered = true
                    }
                    if (showWatchHist) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Trash,
                            title = "Clear Watch History",
                            subtitle = "${state.watchHistory.size} watched item(s)",
                            onClick = { pendingConfirm = DestructiveSettingAction.CLEAR_WATCH_HISTORY }
                        )
                        rendered = true
                    }
                    if (showMetaCache) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Refresh,
                            title = "Clear Metadata Cache",
                            subtitle = "Refreshes AniList cache; keeps library safe",
                            onClick = { pendingConfirm = DestructiveSettingAction.CLEAR_METADATA_CACHE }
                        )
                    }
                }
            }
        }

        // 5a. RECOMMENDATIONS
        if (showPersonalizedRecs || showSurpriseRecs || showManageRecs) {
            item(key = "sec_recommendations") {
                SettingsGroup(
                    title = "RECOMMENDATIONS",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showPersonalizedRecs) {
                        SettingsSwitchRow(
                            icon = OtakuIcons.Sparkle,
                            title = "Personalized Recommendations",
                            subtitle = "Show For You and Because You Watched on Home",
                            checked = state.recommendationPrefs.personalizedEnabled,
                            onCheckedChange = onSetPersonalizedRecs
                        )
                        rendered = true
                    }
                    if (showSurpriseRecs) {
                        if (rendered) SettingsInsetDivider()
                        SettingsSwitchRow(
                            icon = OtakuIcons.Bell,
                            title = "Surprise Recommendations",
                            subtitle = "Occasional suggestion when idle on Home",
                            checked = state.recommendationPrefs.surpriseEnabled,
                            onCheckedChange = onSetSurpriseRecs
                        )
                        rendered = true
                    }
                    if (showManageRecs) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Settings,
                            title = "Manage Recommendation Preferences",
                            subtitle = "${state.interestedRecommendations.size} interested · ${state.rejectedRecommendations.size} hidden",
                            onClick = { showManageRecsSheet = true }
                        )
                    }
                }
            }
        }

        // 5a2. WATCHLIST REMINDERS
        if (showRemNotif || showRemWatching || showRemPtw || showRemFreq) {
            item(key = "sec_reminders") {
                SettingsGroup(
                    title = "WATCHLIST REMINDERS",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showRemNotif) {
                        SettingsSwitchRow(
                            icon = OtakuIcons.Bell,
                            title = "Watchlist Notifications",
                            subtitle = "Optional reminders for inactive saved anime",
                            checked = state.reminderPrefs.notificationsEnabled,
                            onCheckedChange = onSetReminderNotifications
                        )
                        rendered = true
                    }
                    if (showRemWatching) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Clock,
                            title = "Watching Inactivity Threshold",
                            subtitle = "Days before reminding on unfinished anime",
                            trailingValue = "${state.reminderPrefs.watchingThresholdDays} days",
                            onClick = { showWatchingDaysPicker = true }
                        )
                        rendered = true
                    }
                    if (showRemPtw) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.Library,
                            title = "Plan to Watch Threshold",
                            subtitle = "Days before reminding on unstarted anime",
                            trailingValue = "${state.reminderPrefs.planToWatchThresholdDays} days",
                            onClick = { showPtwDaysPicker = true }
                        )
                        rendered = true
                    }
                    if (showRemFreq) {
                        if (rendered) SettingsInsetDivider()
                        SettingsRow(
                            icon = OtakuIcons.History,
                            title = "Reminder Frequency",
                            subtitle = "At most one reminder per week",
                            trailingValue = "Every ${state.reminderPrefs.frequencyDays} days",
                            onClick = { showFrequencyPicker = true }
                        )
                    }
                }
            }
        }

        // 5b. UPDATE
        if (showUpdates) {
            item(key = "sec_update") {
                SettingsGroup(
                    title = "UPDATE",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    SettingsSwitchRow(
                        icon = OtakuIcons.Refresh,
                        title = "Automatic Update Checks",
                        subtitle = "Check for new releases daily",
                        checked = autoCheckUpdates,
                        onCheckedChange = onSetAutoCheckUpdates
                    )
                    SettingsInsetDivider()
                    SettingsRow(
                        icon = OtakuIcons.Download,
                        title = "Check for Updates",
                        subtitle = if (hasUpdateAvailable) "A newer stable release is available" else "Check official GitHub Releases",
                        trailingValue = if (hasUpdateAvailable) "New" else null,
                        onClick = onCheckForUpdates
                    )
                    SettingsInsetDivider()
                    SettingsRow(
                        icon = OtakuIcons.Info,
                        title = "Installed Version",
                        trailingValue = "v${BuildConfig.VERSION_NAME}",
                        onClick = null
                    )
                }
            }
        }

        // 6. HELP & GUIDES
        if (showGettingStarted || showGestures || showExtGuide || showTrouble || showOnboardingRow || showWhatsNewRow) {
            item(key = "sec_help") {
                SettingsGroup(
                    title = "HELP & GUIDES",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    var rendered = false
                    if (showGettingStarted) {
                        SettingsRow(
                            title = "Getting Started",
                            subtitle = "How Yipyip Otaku works",
                            onClick = { onOpenHelp(HelpTopic.GETTING_STARTED) }
                        )
                        rendered = true
                    }
                    if (showGestures) {
                        if (rendered) SettingsSimpleDivider()
                        SettingsRow(
                            title = "Player Gestures",
                            subtitle = "Touch controls and shortcuts",
                            onClick = { onOpenHelp(HelpTopic.PLAYER_GESTURES) }
                        )
                        rendered = true
                    }
                    if (showExtGuide) {
                        if (rendered) SettingsSimpleDivider()
                        SettingsRow(
                            title = "Extension Setup Guide",
                            subtitle = "Install, approve, and load sources",
                            onClick = { onOpenHelp(HelpTopic.EXTENSION_SETUP) }
                        )
                        rendered = true
                    }
                    if (showTrouble) {
                        if (rendered) SettingsSimpleDivider()
                        SettingsRow(
                            title = "Troubleshooting",
                            subtitle = "Common issues and recovery",
                            onClick = { onOpenHelp(HelpTopic.TROUBLESHOOTING) }
                        )
                        rendered = true
                    }
                    if (showOnboardingRow) {
                        if (rendered) SettingsSimpleDivider()
                        SettingsRow(
                            title = "Show Onboarding",
                            subtitle = "Reopen welcome and source setup walkthrough",
                            onClick = onShowOnboarding
                        )
                        rendered = true
                    }
                    if (showWhatsNewRow) {
                        if (rendered) SettingsSimpleDivider()
                        SettingsRow(
                            title = "What's New",
                            subtitle = "View v${BuildConfig.VERSION_NAME} highlights and changes",
                            onClick = onShowWhatsNew
                        )
                    }
                }
            }
        }

        // 7. ABOUT
        if (showAbout) {
            item(key = "sec_about") {
                SettingsGroup(
                    title = "ABOUT",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    SettingsRow(
                        icon = OtakuIcons.Info,
                        title = "About Yipyip Otaku",
                        subtitle = "v${BuildConfig.VERSION_NAME} · Jeizi Productions",
                        onClick = onOpenAbout
                    )
                }
            }
        }

        // 8. DEVELOPER OPTIONS (hidden by default; unlocked via 7 taps on version in About)
        if (showDevSection) {
            item(key = "sec_developer") {
                SettingsGroup(
                    title = "DEVELOPER OPTIONS",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    SettingsRow(
                        icon = OtakuIcons.Server,
                        title = "Developer Diagnostics",
                        subtitle = "Runtime status, compatibility checks",
                        onClick = onOpenDiagnostics
                    )
                    SettingsInsetDivider()
                    SettingsRow(
                        title = "Extension Logs",
                        subtitle = "Open diagnostic logs tab",
                        onClick = onOpenDiagnostics
                    )
                    SettingsSimpleDivider()
                    SettingsRow(
                        title = "Backend Testing",
                        subtitle = "Test providers and streams",
                        onClick = onOpenDiagnostics
                    )
                    SettingsSimpleDivider()
                    SettingsRow(
                        title = "Disable Developer Mode",
                        subtitle = "Hide developer options from Settings",
                        onClick = {
                            onDisableDeveloperMode()
                            Toast.makeText(
                                context,
                                "Developer mode disabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
    }

    // Playback Speed Selector Modal
    if (showSpeedPicker) {
        OtakuAdaptiveModal(
            title = "Default Playback Speed",
            subtitle = "Applied when starting a new episode",
            onDismiss = { showSpeedPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showSpeedPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                speeds.forEach { speed ->
                    OtakuSelectionRow(
                        title = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                        selected = prefs.defaultSpeed == speed,
                        onClick = {
                            onUpdatePlayerPrefs(prefs.copy(defaultSpeed = speed))
                            showSpeedPicker = false
                        }
                    )
                }
            }
        }
    }

    // Completion Threshold Selector Modal
    if (showThresholdPicker) {
        OtakuAdaptiveModal(
            title = "Completion Threshold",
            subtitle = "Mark episodes watched once progress reaches this value",
            onDismiss = { showThresholdPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showThresholdPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EpisodeCompletionLogic.SUPPORTED_THRESHOLDS.forEach { threshold ->
                    OtakuSelectionRow(
                        title = if (threshold == EpisodeCompletionLogic.DEFAULT_THRESHOLD_PERCENT) "$threshold% (Default)" else "$threshold%",
                        selected = prefs.watchedThresholdPercent == threshold,
                        onClick = {
                            onUpdatePlayerPrefs(prefs.copy(watchedThresholdPercent = threshold))
                            showThresholdPicker = false
                        }
                    )
                }
            }
        }
    }

    // Preferred Anime Version Selector Modal
    if (showVersionPicker) {
        OtakuAdaptiveModal(
            title = "Preferred Anime Version",
            subtitle = "Default episode version when opening a Watch page",
            onDismiss = { showVersionPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showVersionPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreferredAnimeVersion.entries.forEach { version ->
                    OtakuSelectionRow(
                        title = if (version == PreferredAnimeVersion.SUBBED) "${version.label} (Default)" else version.label,
                        subtitle = if (version == PreferredAnimeVersion.SUBBED) {
                            "Original Japanese audio with subtitles when available"
                        } else {
                            "English/dubbed episodes when available"
                        },
                        selected = prefs.preferredAnimeVersion == version,
                        onClick = {
                            onUpdatePlayerPrefs(prefs.copy(preferredAnimeVersion = version))
                            showVersionPicker = false
                        }
                    )
                }
            }
        }
    }

    // Preferred Subtitle Language Selector Modal
    if (showSubtitleLangPicker) {
        OtakuAdaptiveModal(
            title = "Preferred Subtitle Language",
            subtitle = "Used automatically with English fallback",
            onDismiss = { showSubtitleLangPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showSubtitleLangPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.SUPPORTED_SUBTITLE_LANGUAGES.forEach { (code, label) ->
                    OtakuSelectionRow(
                        title = if (code == com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE) {
                            "$label (Default)"
                        } else {
                            label
                        },
                        subtitle = if (code == com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE) {
                            "Default subtitle language and fallback"
                        } else {
                            "Falls back to English when unavailable"
                        },
                        selected = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.normalizeCode(
                            prefs.preferredSubtitleLanguage
                        ) == code,
                        onClick = {
                            onUpdatePlayerPrefs(prefs.copy(preferredSubtitleLanguage = code))
                            showSubtitleLangPicker = false
                        }
                    )
                }
            }
        }
    }

    // Preferred Streaming Source Selector Modal
    if (showSourcePicker) {
        OtakuAdaptiveModal(
            title = "Preferred Streaming Source",
            subtitle = "Automatically falls back if unavailable",
            onDismiss = { showSourcePicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showSourcePicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val autoId = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID
                OtakuSelectionRow(
                    title = "Automatic (Default)",
                    subtitle = "First installed active source, then fallback",
                    selected = prefs.preferredStreamingSourceId.isBlank() || prefs.preferredStreamingSourceId == autoId,
                    onClick = {
                        onUpdatePlayerPrefs(prefs.copy(preferredStreamingSourceId = autoId))
                        showSourcePicker = false
                    }
                )
                state.animeSources.forEach { src ->
                    OtakuSelectionRow(
                        title = src.name,
                        subtitle = "Prioritize ${src.name} first when matching anime",
                        selected = prefs.preferredStreamingSourceId == src.id,
                        onClick = {
                            onUpdatePlayerPrefs(prefs.copy(preferredStreamingSourceId = src.id))
                            showSourcePicker = false
                        }
                    )
                }
            }
        }
    }

    // Download Location Selector Modal
    if (showDownloadLocationPicker) {
        OtakuAdaptiveModal(
            title = "Download Location",
            subtitle = "Changing location does not move or erase existing files",
            onDismiss = { showDownloadLocationPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showDownloadLocationPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.entries.forEach { loc ->
                    OtakuSelectionRow(
                        title = loc.label,
                        subtitle = loc.description,
                        selected = downloadPrefs.storageLocation == loc,
                        onClick = {
                            showDownloadLocationPicker = false
                            if (loc == com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.CUSTOM_FOLDER) {
                                customFolderLauncher.launch(null)
                            } else {
                                onUpdateDownloadPrefs(downloadPrefs.copy(storageLocation = loc))
                            }
                        }
                    )
                }
            }
        }
    }

    // Parallel Downloads Selector Modal
    if (showParallelDownloadsPicker) {
        OtakuAdaptiveModal(
            title = "Parallel Downloads",
            subtitle = "Maximum simultaneous offline downloads",
            onDismiss = { showParallelDownloadsPicker = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { showParallelDownloadsPicker = false }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..4).forEach { count ->
                    OtakuSelectionRow(
                        title = if (count == 2) "$count (Default)" else "$count",
                        subtitle = if (count == 1) "Download one episode at a time" else "Up to $count simultaneous downloads",
                        selected = downloadPrefs.parallelDownloads == count,
                        onClick = {
                            onUpdateDownloadPrefs(downloadPrefs.copy(parallelDownloads = count))
                            showParallelDownloadsPicker = false
                        }
                    )
                }
            }
        }
    }

    // Manage Recommendation Preferences Modal
    if (showManageRecsSheet) {
        val rejectedList = state.rejectedRecommendations.values.sortedByDescending { it.savedAtMs }
        OtakuAdaptiveModal(
            title = "Recommendation Preferences",
            subtitle = "Undo hidden titles or reset recommendation feedback",
            onDismiss = { showManageRecsSheet = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.interestedRecommendations.isNotEmpty() || rejectedList.isNotEmpty()) {
                        OtakuOutlinedButton(
                            onClick = {
                                onClearRecFeedback()
                                Toast.makeText(context, "Recommendation feedback cleared", Toast.LENGTH_SHORT).show()
                                showManageRecsSheet = false
                            },
                            compact = true
                        ) {
                            Text("Clear All", maxLines = 1, softWrap = false)
                        }
                    }
                    OtakuPrimaryButton(
                        onClick = { showManageRecsSheet = false },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Done", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (rejectedList.isEmpty()) {
                    Text(
                        text = "No titles are marked \"Not for me\". You currently have ${state.interestedRecommendations.size} Interested title(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                } else {
                    Text(
                        text = "Hidden titles (tap to restore):",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    rejectedList.take(15).forEach { snap ->
                        OtakuSelectionRow(
                            title = snap.title,
                            subtitle = "Marked Not for me · Tap to restore",
                            selected = false,
                            onClick = {
                                onUndoRejectedRec(snap.anilistId)
                                Toast.makeText(context, "Restored ${snap.title}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showWatchingDaysPicker) {
        OtakuAdaptiveModal(
            title = "Watching Inactivity Threshold",
            subtitle = "Days without progress before reminding",
            onDismiss = { showWatchingDaysPicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = OtakuMetrics.ScreenHorizontal, end = OtakuMetrics.ScreenHorizontal, bottom = OtakuMetrics.Space16),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderPreferences.WATCHING_THRESHOLD_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = if (days == ReminderPreferences.DEFAULT_WATCHING_THRESHOLD_DAYS) "$days days (Default)" else "$days days",
                        selected = state.reminderPrefs.watchingThresholdDays == days,
                        onClick = {
                            onSetReminderWatchingDays(days)
                            showWatchingDaysPicker = false
                        }
                    )
                }
            }
        }
    }

    if (showPtwDaysPicker) {
        OtakuAdaptiveModal(
            title = "Plan to Watch Threshold",
            subtitle = "Days since saving before reminding",
            onDismiss = { showPtwDaysPicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = OtakuMetrics.ScreenHorizontal, end = OtakuMetrics.ScreenHorizontal, bottom = OtakuMetrics.Space16),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderPreferences.PLAN_TO_WATCH_THRESHOLD_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = if (days == ReminderPreferences.DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS) "$days days (Default)" else "$days days",
                        selected = state.reminderPrefs.planToWatchThresholdDays == days,
                        onClick = {
                            onSetReminderPlanToWatchDays(days)
                            showPtwDaysPicker = false
                        }
                    )
                }
            }
        }
    }

    if (showFrequencyPicker) {
        OtakuAdaptiveModal(
            title = "Reminder Frequency",
            subtitle = "Minimum cooldown between notifications",
            onDismiss = { showFrequencyPicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = OtakuMetrics.ScreenHorizontal, end = OtakuMetrics.ScreenHorizontal, bottom = OtakuMetrics.Space16),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderPreferences.FREQUENCY_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = if (days == 7) "Weekly (max 1/week)" else "Every $days days",
                        selected = state.reminderPrefs.frequencyDays == days,
                        onClick = {
                            onSetReminderFrequencyDays(days)
                            showFrequencyPicker = false
                        }
                    )
                }
            }
        }
    }

    // Destructive Action Confirmations
    pendingConfirm?.let { action ->
        val (title, subtitle, body, confirmLabel) = when (action) {
            DestructiveSettingAction.CLEAR_SEARCH_HISTORY -> Quad(
                "Clear Search History?",
                "Removes recent search queries",
                "Your saved anime, watch history, and extension settings will not be affected.",
                "Clear"
            )
            DestructiveSettingAction.CLEAR_WATCH_HISTORY -> Quad(
                "Clear Watch History?",
                "Removes local watched episode records",
                "Your saved anime entries, library statuses, favorites, and AniList mappings will be preserved.",
                "Clear History"
            )
            DestructiveSettingAction.CLEAR_METADATA_CACHE -> Quad(
                "Clear Metadata Cache?",
                "Removes cached AniList responses",
                "Fresh metadata will be fetched when needed. Your library, watch history, and manually confirmed mappings will stay safe.",
                "Clear Cache"
            )
        }
        OtakuAdaptiveModal(
            title = title,
            subtitle = subtitle,
            onDismiss = { pendingConfirm = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(onClick = { pendingConfirm = null }, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            when (action) {
                                DestructiveSettingAction.CLEAR_SEARCH_HISTORY -> onClearSearchHistory()
                                DestructiveSettingAction.CLEAR_WATCH_HISTORY -> onClearWatchHistory()
                                DestructiveSettingAction.CLEAR_METADATA_CACHE -> {
                                    onClearMetadataCache()
                                    Toast.makeText(context, "Metadata cache cleared", Toast.LENGTH_SHORT).show()
                                }
                            }
                            pendingConfirm = null
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(confirmLabel, maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8)
            )
        }
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: String)

@Composable
private fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = OtakuColors.TextMuted,
            modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
        )
        Surface(
            color = OtakuColors.Surface,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(OtakuColors.SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OtakuColors.TextSecondary,
            modifier = Modifier.size(OtakuMetrics.IconInline)
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        color = OtakuColors.Border.copy(alpha = 0.7f),
        thickness = 0.6.dp,
        modifier = Modifier.padding(start = 60.dp, end = OtakuMetrics.CardPadding)
    )
}

@Composable
private fun SettingsSimpleDivider() {
    HorizontalDivider(
        color = OtakuColors.Border.copy(alpha = 0.7f),
        thickness = 0.6.dp,
        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (highlighted) Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = OtakuMetrics.Space8),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                SettingsIconBadge(icon = icon)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!trailingValue.isNullOrBlank()) {
                Text(
                    text = trailingValue,
                    style = MaterialTheme.typography.labelMedium,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1
                )
            }
            if (onClick != null) {
                Icon(
                    imageVector = OtakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(OtakuMetrics.IconInline)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(start = OtakuMetrics.CardPadding, end = OtakuMetrics.Space8, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = OtakuMetrics.Space8),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconBadge(icon = icon)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        OtakuSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title
        )
    }
}
