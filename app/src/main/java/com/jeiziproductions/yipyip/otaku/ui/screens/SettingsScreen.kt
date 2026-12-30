package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.activity.compose.BackHandler
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.R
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
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSwitch
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private enum class DestructiveSettingAction {
    CLEAR_SEARCH_HISTORY,
    CLEAR_WATCH_HISTORY,
    CLEAR_METADATA_CACHE
}

private enum class SettingsCategory(val title: String, val subtitle: String) {
    PLAYBACK_AUDIO("Playback & Audio", "Speed, autoplay, watched & volume boost"),
    DOWNLOADS("Downloads", "Location, Wi-Fi & parallel limit"),
    RECOMMENDATIONS("Recommendations", "Personalization & feedback"),
    NOTIFICATIONS_REMINDERS("Notifications & Reminders", "Watchlist alerts & thresholds"),
    DEVELOPER("Developer Options", "Diagnostics & logs");

    companion object {
        fun fromSectionName(section: String): SettingsCategory? =
            entries.firstOrNull { it.title.equals(section, ignoreCase = true) }
    }
}

/**
 * Focused category-based Settings screen accessed via Yipyip > App Settings.
 * Keeps management actions (Extensions, Data, Storage Usage, Updates, About & Help)
 * consolidated in their respective hub destinations without duplication.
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
    onRestoreHiddenGroup: (Int) -> Unit = {},
    onOpenRecommendations: () -> Unit = {},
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
    onCustomDownloadFolderPicked: (android.net.Uri) -> Unit = {},
    initialCategoryName: String? = null
) {
    val context = LocalContext.current
    val prefs = state.playerPrefs
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    var activeCategoryName by rememberSaveable(initialCategoryName) { mutableStateOf(initialCategoryName) }
    val activeCategory = remember(activeCategoryName, prefs.developerModeEnabled) {
        val cat = activeCategoryName?.let { name -> SettingsCategory.entries.firstOrNull { it.name == name } }
        if (cat == SettingsCategory.DEVELOPER && !prefs.developerModeEnabled) null else cat
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var highlightedId by remember { mutableStateOf<String?>(null) }

    val openedDirectlyToCategory = initialCategoryName != null
    BackHandler(enabled = (activeCategory != null && !openedDirectlyToCategory) || searchQuery.isNotEmpty()) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
            highlightedId = null
        } else {
            activeCategoryName = null
            highlightedId = null
        }
    }
    var showVersionPicker by remember { mutableStateOf(false) }
    var showSubtitlesSheet by remember { mutableStateOf(false) }
    var showSubtitleLangPicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showDownloadLocationPicker by remember { mutableStateOf(false) }
    val customFolderLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onCustomDownloadFolderPicked(uri)
        }
    }
    var showManageRecsSheet by remember { mutableStateOf(false) }
    var showHiddenGroupsSheet by remember { mutableStateOf(false) }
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
    val showVolumeBoost = show(SettingsDestination.VOLUME_BOOST)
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
            SettingsDestination.PREFERRED_STREAMING_SOURCE -> {
                searchQuery = ""
                showSourcePicker = true
                return
            }
            SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE -> {
                searchQuery = ""
                showSubtitleLangPicker = true
                return
            }
            SettingsDestination.SUBTITLE_APPEARANCE -> {
                searchQuery = ""
                onOpenSubtitleSettings()
                return
            }
            else -> Unit
        }
        val targetCat = SettingsSearchIndex.categorySectionFor(dest)
            ?.let { SettingsCategory.fromSectionName(it) }
        if (targetCat != null) {
            searchQuery = ""
            activeCategoryName = targetCat.name
        }
        when (dest) {
            SettingsDestination.PLAYBACK_SPEED,
            SettingsDestination.COMPLETION_THRESHOLD -> Unit
            SettingsDestination.PREFERRED_ANIME_VERSION -> showVersionPicker = true
            SettingsDestination.VOLUME_BOOST -> onUpdatePlayerPrefs(prefs.copy(volumeBoostEnabled = !prefs.volumeBoostEnabled))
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
            SettingsDestination.DOWNLOAD_PARALLEL_LIMIT -> Unit
            SettingsDestination.DOWNLOAD_STORAGE_USAGE -> Unit
            SettingsDestination.MANAGE_LIBRARY -> onOpenLibrary()
            SettingsDestination.CLEAR_SEARCH_HISTORY -> pendingConfirm = DestructiveSettingAction.CLEAR_SEARCH_HISTORY
            SettingsDestination.CLEAR_WATCH_HISTORY -> pendingConfirm = DestructiveSettingAction.CLEAR_WATCH_HISTORY
            SettingsDestination.CLEAR_METADATA_CACHE -> pendingConfirm = DestructiveSettingAction.CLEAR_METADATA_CACHE
            SettingsDestination.MANAGE_RECOMMENDATIONS -> showManageRecsSheet = true
            SettingsDestination.WATCHING_REMINDER_THRESHOLD,
            SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD,
            SettingsDestination.REMINDER_FREQUENCY -> Unit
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
                activeCategoryName = null
                Toast.makeText(context, "Developer mode disabled", Toast.LENGTH_SHORT).show()
            }
            SettingsDestination.AUTOPLAY,
            SettingsDestination.AUTO_MARK_WATCHED,
            SettingsDestination.PERSONALIZED_RECOMMENDATIONS,
            SettingsDestination.SURPRISE_RECOMMENDATIONS,
            SettingsDestination.WATCHLIST_NOTIFICATIONS,
            SettingsDestination.AUTO_CHECK_UPDATES,
            SettingsDestination.INSTALLED_VERSION -> Unit
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
    ) {
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                OtakuPageHeader(
                    title = activeCategory?.title ?: "Settings",
                    onBack = {
                        if (activeCategory != null && !openedDirectlyToCategory) {
                            activeCategoryName = null
                            highlightedId = null
                        } else {
                            onBack()
                        }
                    }
                )
                if (activeCategory == null) {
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
        }

        if (activeCategory == null && isSearching && searchResults.isEmpty()) {
            item(key = "settings_empty") {
                OtakuEmptyState(
                    title = "No matching settings",
                    description = "Try searching for playback, audio, subtitles, provider, downloads, or reminders.",
                    icon = OtakuIcons.Search,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        }

        if (activeCategory == null && isSearching && searchResults.isNotEmpty()) {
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
                            SettingsDestination.VOLUME_BOOST -> if (prefs.volumeBoostEnabled) "On" else "Off"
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
                            SettingsDestination.AUTOPLAY -> if (prefs.autoPlayNext) "On" else "Off"
                            SettingsDestination.AUTO_MARK_WATCHED -> if (prefs.autoMarkWatched) "On" else "Off"
                            SettingsDestination.PERSONALIZED_RECOMMENDATIONS -> if (state.recommendationPrefs.personalizedEnabled) "On" else "Off"
                            SettingsDestination.SURPRISE_RECOMMENDATIONS -> if (state.recommendationPrefs.surpriseEnabled) "On" else "Off"
                            SettingsDestination.WATCHLIST_NOTIFICATIONS -> if (state.reminderPrefs.notificationsEnabled) "On" else "Off"
                            SettingsDestination.WATCHING_REMINDER_THRESHOLD -> "${state.reminderPrefs.watchingThresholdDays}d"
                            SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD -> "${state.reminderPrefs.planToWatchThresholdDays}d"
                            SettingsDestination.REMINDER_FREQUENCY -> "Every ${state.reminderPrefs.frequencyDays}d"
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

        // Settings Home: Mochy-inspired monochrome AMOLED bento layout
        if (activeCategory == null) {
            val shortSubLang = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic
                .displayNameForCode(prefs.preferredSubtitleLanguage)
            val shortDlLocation = when (downloadPrefs.storageLocation) {
                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.PUBLIC_DOWNLOADS -> "Downloads"
                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.APP_STORAGE -> "App"
                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.MOVIES_GALLERY -> "Movies"
                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.CUSTOM_FOLDER -> "Custom"
            }
            val preferredSourceLabel = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic
                .resolvePreferredLabel(prefs.preferredStreamingSourceId, state.animeSources)

            item(key = "settings_section_experience") {
                Column(
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                ) {
                    SettingsSectionLabel("YOUR EXPERIENCE")
                    SettingsFeaturedPlaybackCard(
                        speedLabel = "${prefs.defaultSpeed}x",
                        versionLabel = prefs.preferredAnimeVersion.label,
                        boostEnabled = prefs.volumeBoostEnabled,
                        onClick = { activeCategoryName = SettingsCategory.PLAYBACK_AUDIO.name }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                    ) {
                        SettingsBentoTile(
                            icon = OtakuIcons.Subtitles,
                            title = "Subtitles",
                            summary = shortSubLang,
                            onClick = { showSubtitlesSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsBentoTile(
                            icon = OtakuIcons.Download,
                            title = "Downloads",
                            summary = if (downloadPrefs.wifiOnly) "$shortDlLocation · Wi-Fi" else shortDlLocation,
                            onClick = { activeCategoryName = SettingsCategory.DOWNLOADS.name },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "settings_section_personalization") {
                Column(
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                ) {
                    SettingsSectionLabel("PERSONALIZATION")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                    ) {
                        SettingsBentoTile(
                            icon = OtakuIcons.Sparkle,
                            title = "Recommendations",
                            summary = if (state.recommendationPrefs.personalizedEnabled) "Personalized" else "Off",
                            onClick = { activeCategoryName = SettingsCategory.RECOMMENDATIONS.name },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsBentoTile(
                            icon = OtakuIcons.Bell,
                            title = "Reminders",
                            summary = if (state.reminderPrefs.notificationsEnabled) "Alerts on" else "Off",
                            onClick = { activeCategoryName = SettingsCategory.NOTIFICATIONS_REMINDERS.name },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                            .clickable { showSourcePicker = true }
                    ) {
                        SettingsRow(
                            icon = OtakuIcons.Extensions,
                            title = "Preferred Streaming Source",
                            subtitle = "Automatic priority or default provider",
                            trailingValue = preferredSourceLabel,
                            highlighted = highlightedId == "preferred_streaming_source",
                            onClick = null
                        )
                    }
                }
            }

            if (prefs.developerModeEnabled) {
                item(key = "settings_section_developer") {
                    SettingsGroup(
                        title = "DEVELOPER",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsRow(
                            icon = OtakuIcons.Server,
                            title = SettingsCategory.DEVELOPER.title,
                            subtitle = SettingsCategory.DEVELOPER.subtitle,
                            onClick = { activeCategoryName = SettingsCategory.DEVELOPER.name }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
            return@LazyColumn
        }

        // Dedicated Category Screens (simple compact rows without repetitive icon tiles)
        when (activeCategory) {
            SettingsCategory.PLAYBACK_AUDIO -> {
                item(key = "cat_playback_watching") {
                    SettingsGroup(
                        title = "WATCHING",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (highlightedId == "playback_speed") Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Default Playback Speed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = OtakuMetrics.Space8)
                                )
                                Text(
                                    text = "${prefs.defaultSpeed}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "Applied when starting a new episode",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Slider(
                                value = prefs.defaultSpeed.coerceIn(0.5f, 2.0f),
                                onValueChange = { raw ->
                                    val snapped = ((raw / 0.25f).roundToInt() * 0.25f).coerceIn(0.5f, 2.0f)
                                    if (snapped != prefs.defaultSpeed) {
                                        onUpdatePlayerPrefs(prefs.copy(defaultSpeed = snapped))
                                    }
                                },
                                valueRange = 0.5f..2.0f,
                                steps = 5,
                                colors = SliderDefaults.colors(
                                    thumbColor = OtakuColors.TextPrimary,
                                    activeTrackColor = OtakuColors.TextPrimary,
                                    inactiveTrackColor = OtakuColors.BorderStrong,
                                    activeTickColor = OtakuColors.Background.copy(alpha = 0.6f),
                                    inactiveTickColor = OtakuColors.TextMuted.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "0.5x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "1.0x (Normal)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.defaultSpeed == 1.0f) OtakuColors.TextSecondary else OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "2.0x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        SettingsSimpleDivider()
                        SettingsSwitchRow(
                            title = "Autoplay Next Episode",
                            subtitle = "Continue after an episode ends",
                            checked = prefs.autoPlayNext,
                            highlighted = highlightedId == "autoplay_next",
                            onCheckedChange = { onUpdatePlayerPrefs(prefs.copy(autoPlayNext = it)) }
                        )
                        SettingsSimpleDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (highlightedId == "preferred_anime_version") Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Preferred Anime Version",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Default to Subbed or Dubbed when available",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OtakuSegmentedControl(
                                options = PreferredAnimeVersion.entries.map { it.label },
                                selectedIndex = PreferredAnimeVersion.entries.indexOf(prefs.preferredAnimeVersion).coerceAtLeast(0),
                                onSelect = { index ->
                                    val chosen = PreferredAnimeVersion.entries[index]
                                    onUpdatePlayerPrefs(prefs.copy(preferredAnimeVersion = chosen))
                                },
                                scrollableWhenTight = false
                            )
                        }
                    }
                }
                item(key = "cat_playback_tracking") {
                    SettingsGroup(
                        title = "EPISODE TRACKING",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSwitchRow(
                            title = "Auto-mark Episodes as Watched",
                            subtitle = "Mark watched when reaching threshold",
                            checked = prefs.autoMarkWatched,
                            highlighted = highlightedId == "auto_mark_watched",
                            onCheckedChange = { onUpdatePlayerPrefs(prefs.copy(autoMarkWatched = it)) }
                        )
                        SettingsSimpleDivider()
                        val thresholds = EpisodeCompletionLogic.SUPPORTED_THRESHOLDS
                        SettingsSegmentedRow(
                            title = "Completion Threshold",
                            subtitle = if (prefs.autoMarkWatched) {
                                "Progress needed to mark watched"
                            } else {
                                "Enable Auto-mark Episodes as Watched to apply this value"
                            },
                            options = thresholds.map { "$it%" },
                            selectedIndex = thresholds.indexOf(prefs.watchedThresholdPercent)
                                .takeIf { it >= 0 }
                                ?: thresholds.indexOf(EpisodeCompletionLogic.DEFAULT_THRESHOLD_PERCENT)
                                    .coerceAtLeast(0),
                            enabled = prefs.autoMarkWatched,
                            highlighted = highlightedId == "completion_threshold",
                            onSelect = { index ->
                                onUpdatePlayerPrefs(prefs.copy(watchedThresholdPercent = thresholds[index]))
                            }
                        )
                    }
                }
                item(key = "cat_playback_audio") {
                    SettingsGroup(
                        title = "AUDIO",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSwitchRow(
                            title = "Volume Boost",
                            subtitle = "Increase volume beyond 100%",
                            checked = prefs.volumeBoostEnabled,
                            highlighted = highlightedId == "volume_boost",
                            onCheckedChange = { onUpdatePlayerPrefs(prefs.copy(volumeBoostEnabled = it)) }
                        )
                    }
                    Spacer(Modifier.height(OtakuMetrics.Space12))
                    SettingsGroup(
                        title = "PLAYER CONTROLS",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        val cornerOptions = com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.entries
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Skip Button Position",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Corner for Skip Opening / Ending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                            com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactDropdown(
                                selectedLabel = prefs.skipButtonPosition.label,
                                options = cornerOptions,
                                selectedOption = prefs.skipButtonPosition,
                                optionLabel = { it.label },
                                onSelect = { onUpdatePlayerPrefs(prefs.copy(skipButtonPosition = it)) }
                            )
                        }
                        SettingsSimpleDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Up Next Position",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Corner for the next-episode card",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                            com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactDropdown(
                                selectedLabel = prefs.upNextPosition.label,
                                options = cornerOptions,
                                selectedOption = prefs.upNextPosition,
                                optionLabel = { it.label },
                                onSelect = { onUpdatePlayerPrefs(prefs.copy(upNextPosition = it)) }
                            )
                        }
                        SettingsSimpleDivider()
                        SettingsSwitchRow(
                            title = "Swap Side Buttons",
                            subtitle = if (prefs.swapSideButtons) "Episode List left · Lock right" else "Lock left · Episode List right",
                            checked = prefs.swapSideButtons,
                            onCheckedChange = { onUpdatePlayerPrefs(prefs.copy(swapSideButtons = it)) }
                        )
                    }
                }
            }
            SettingsCategory.DOWNLOADS -> {
                item(key = "cat_downloads") {
                    SettingsGroup(
                        title = "",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsRow(
                            title = "Download Location",
                            subtitle = downloadPrefs.storageLocation.description,
                            trailingValue = when (downloadPrefs.storageLocation) {
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.PUBLIC_DOWNLOADS -> "Downloads"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.APP_STORAGE -> "App"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.MOVIES_GALLERY -> "Movies"
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation.CUSTOM_FOLDER -> "Custom"
                            },
                            highlighted = highlightedId == "download_location",
                            onClick = { showDownloadLocationPicker = true }
                        )
                        SettingsSimpleDivider()
                        SettingsSwitchRow(
                            title = "Wi-Fi Only",
                            subtitle = "Pause downloads on metered networks",
                            checked = downloadPrefs.wifiOnly,
                            highlighted = highlightedId == "download_wifi_only",
                            onCheckedChange = { onUpdateDownloadPrefs(downloadPrefs.copy(wifiOnly = it)) }
                        )
                        SettingsSimpleDivider()
                        val currentParallel = downloadPrefs.parallelDownloads.coerceIn(1, 4)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (highlightedId == "download_parallel_limit") Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Parallel Downloads",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = OtakuMetrics.Space8)
                                )
                                Text(
                                    text = "$currentParallel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "Simultaneous offline downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Slider(
                                value = currentParallel.toFloat(),
                                onValueChange = { raw ->
                                    val snapped = raw.roundToInt().coerceIn(1, 4)
                                    if (snapped != downloadPrefs.parallelDownloads) {
                                        onUpdateDownloadPrefs(downloadPrefs.copy(parallelDownloads = snapped))
                                    }
                                },
                                valueRange = 1f..4f,
                                steps = 2,
                                colors = SliderDefaults.colors(
                                    thumbColor = OtakuColors.TextPrimary,
                                    activeTrackColor = OtakuColors.TextPrimary,
                                    inactiveTrackColor = OtakuColors.BorderStrong,
                                    activeTickColor = OtakuColors.Background.copy(alpha = 0.6f),
                                    inactiveTickColor = OtakuColors.TextMuted.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "2 (Default)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (currentParallel == 2) OtakuColors.TextSecondary else OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "4",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
            SettingsCategory.RECOMMENDATIONS -> {
                item(key = "cat_recommendations_feed") {
                    SettingsGroup(
                        title = "DISCOVERY FEED",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSwitchRow(
                            title = "Personalized Recommendations",
                            subtitle = "Show For You and Because You Watched on Discovery/Home",
                            checked = state.recommendationPrefs.personalizedEnabled,
                            highlighted = highlightedId == "personalized_recommendations",
                            onCheckedChange = onSetPersonalizedRecs
                        )
                        SettingsSimpleDivider()
                        SettingsSwitchRow(
                            title = "Surprise Recommendations",
                            subtitle = "Occasional suggestion when idle on Discovery/Home",
                            checked = state.recommendationPrefs.surpriseEnabled,
                            highlighted = highlightedId == "surprise_recommendations",
                            onCheckedChange = onSetSurpriseRecs
                        )
                    }
                }
                item(key = "cat_recommendations_feedback") {
                    SettingsGroup(
                        title = "FEEDBACK",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsRow(
                            title = "Manage Recommendation Preferences",
                            subtitle = "${state.interestedRecommendations.size} interested · ${state.rejectedRecommendations.size} hidden",
                            highlighted = highlightedId == "manage_recommendations",
                            onClick = { showManageRecsSheet = true }
                        )
                        SettingsSimpleDivider()
                        SettingsRow(
                            title = "Manage Hidden Groups",
                            subtitle = if (state.hiddenRecommendationGroups.isEmpty()) {
                                "No hidden \"Because You Watched\" groups"
                            } else {
                                "${state.hiddenRecommendationGroups.size} hidden group(s) · Tap to restore"
                            },
                            onClick = { showHiddenGroupsSheet = true }
                        )
                    }
                }
            }
            SettingsCategory.NOTIFICATIONS_REMINDERS -> {
                val watchingOptions = ReminderPreferences.WATCHING_THRESHOLD_OPTIONS
                val ptwOptions = ReminderPreferences.PLAN_TO_WATCH_THRESHOLD_OPTIONS
                val freqOptions = ReminderPreferences.FREQUENCY_OPTIONS

                item(key = "cat_reminders_main") {
                    SettingsGroup(
                        title = "WATCHLIST REMINDERS",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSwitchRow(
                            title = "Watchlist Notifications",
                            subtitle = "Optional reminders for inactive saved anime",
                            checked = state.reminderPrefs.notificationsEnabled,
                            highlighted = highlightedId == "watchlist_notifications",
                            onCheckedChange = onSetReminderNotifications
                        )
                        if (!state.reminderPrefs.notificationsEnabled) {
                            SettingsSimpleDivider()
                            Text(
                                text = "Reminders are currently off. You can still configure timing below before enabling.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                modifier = Modifier.padding(
                                    horizontal = OtakuMetrics.CardPadding,
                                    vertical = 10.dp
                                )
                            )
                        }
                    }
                }
                item(key = "cat_reminders_timing") {
                    SettingsGroup(
                        title = "REMINDER TIMING",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSegmentedRow(
                            title = "Watching Inactivity Threshold",
                            subtitle = "Days without progress before reminding on unfinished anime",
                            options = watchingOptions.map { "$it days" },
                            selectedIndex = watchingOptions.indexOf(state.reminderPrefs.watchingThresholdDays)
                                .takeIf { it >= 0 }
                                ?: watchingOptions.indexOf(ReminderPreferences.DEFAULT_WATCHING_THRESHOLD_DAYS)
                                    .coerceAtLeast(0),
                            highlighted = highlightedId == "watching_reminder_threshold",
                            onSelect = { index -> onSetReminderWatchingDays(watchingOptions[index]) }
                        )
                        SettingsSimpleDivider()
                        SettingsSegmentedRow(
                            title = "Plan to Watch Threshold",
                            subtitle = "Days since saving before reminding on unstarted anime",
                            options = ptwOptions.map { "$it days" },
                            selectedIndex = ptwOptions.indexOf(state.reminderPrefs.planToWatchThresholdDays)
                                .takeIf { it >= 0 }
                                ?: ptwOptions.indexOf(ReminderPreferences.DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS)
                                    .coerceAtLeast(0),
                            highlighted = highlightedId == "ptw_reminder_threshold",
                            onSelect = { index -> onSetReminderPlanToWatchDays(ptwOptions[index]) }
                        )
                    }
                }
                item(key = "cat_reminders_frequency") {
                    SettingsGroup(
                        title = "FREQUENCY",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsSegmentedRow(
                            title = "Reminder Frequency",
                            subtitle = "Minimum cooldown between notifications",
                            options = freqOptions.map { days -> if (days == 7) "Weekly" else "Every $days days" },
                            selectedIndex = freqOptions.indexOf(state.reminderPrefs.frequencyDays)
                                .takeIf { it >= 0 }
                                ?: freqOptions.indexOf(ReminderPreferences.DEFAULT_FREQUENCY_DAYS)
                                    .coerceAtLeast(0),
                            highlighted = highlightedId == "reminder_frequency",
                            onSelect = { index -> onSetReminderFrequencyDays(freqOptions[index]) }
                        )
                    }
                }
            }
            SettingsCategory.DEVELOPER -> {
                item(key = "cat_developer") {
                    SettingsGroup(
                        title = "",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        SettingsRow(
                            title = "Developer Diagnostics",
                            subtitle = "Runtime status, compatibility checks",
                            onClick = onOpenDiagnostics
                        )
                        SettingsSimpleDivider()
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
                                activeCategoryName = null
                                Toast.makeText(context, "Developer mode disabled", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
    }

    // Preferred Anime Version Selector Modal (kept for direct search jumps)
    if (showVersionPicker) {
        OtakuAdaptiveModal(
            title = "Preferred Anime Version",
            subtitle = "Default episode version when opening a Watch page",
            onDismiss = { showVersionPicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OtakuMetrics.ScreenHorizontal,
                        end = OtakuMetrics.ScreenHorizontal,
                        top = OtakuMetrics.Space4,
                        bottom = OtakuMetrics.Space20
                    ),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
            ) {
                OtakuSegmentedControl(
                    options = PreferredAnimeVersion.entries.map { it.label },
                    selectedIndex = PreferredAnimeVersion.entries.indexOf(prefs.preferredAnimeVersion).coerceAtLeast(0),
                    onSelect = { index ->
                        val chosen = PreferredAnimeVersion.entries[index]
                        onUpdatePlayerPrefs(prefs.copy(preferredAnimeVersion = chosen))
                        showVersionPicker = false
                    },
                    scrollableWhenTight = false
                )
            }
        }
    }

    // Compact Subtitles Entry Sheet (replaces intermediate Subtitles page, shared with Yipyip hub)
    if (showSubtitlesSheet) {
        SubtitleSettingsSheet(
            selectedLanguageCode = prefs.preferredSubtitleLanguage,
            onOpenLanguagePicker = {
                showSubtitlesSheet = false
                showSubtitleLangPicker = true
            },
            onOpenAppearanceSettings = {
                showSubtitlesSheet = false
                onOpenSubtitleSettings()
            },
            onDismiss = { showSubtitlesSheet = false }
        )
    }

    // Compact Searchable Preferred Subtitle Language Picker (shared with Yipyip hub)
    if (showSubtitleLangPicker) {
        SubtitleLanguagePickerSheet(
            selectedLanguageCode = prefs.preferredSubtitleLanguage,
            onSelectLanguage = { code ->
                onUpdatePlayerPrefs(prefs.copy(preferredSubtitleLanguage = code))
                showSubtitleLangPicker = false
            },
            onDismiss = { showSubtitleLangPicker = false }
        )
    }

    // Preferred Streaming Source Selector Modal (shared with Yipyip hub shortcut)
    if (showSourcePicker) {
        PreferredStreamingSourcePickerSheet(
            selectedSourceId = prefs.preferredStreamingSourceId,
            sources = state.animeSources,
            onSelectSource = { sourceId ->
                onUpdatePlayerPrefs(prefs.copy(preferredStreamingSourceId = sourceId))
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false }
        )
    }

    // Download Location Selector Modal
    if (showDownloadLocationPicker) {
        OtakuAdaptiveModal(
            title = "Download Location",
            subtitle = "Changing location does not move or erase existing files",
            onDismiss = { showDownloadLocationPicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OtakuMetrics.ScreenHorizontal,
                        end = OtakuMetrics.ScreenHorizontal,
                        top = OtakuMetrics.Space4,
                        bottom = OtakuMetrics.Space16
                    ),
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

    if (showHiddenGroupsSheet) {
        HiddenRecommendationGroupsSheet(
            hiddenGroups = state.hiddenRecommendationGroups,
            onRestoreGroup = onRestoreHiddenGroup,
            onDismiss = { showHiddenGroupsSheet = false }
        )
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

/**
 * Shared compact entry sheet for Subtitles, reused by both Settings Home
 * and the Yipyip hub shortcut without an intermediate full-screen page.
 */
@Composable
fun SubtitleSettingsSheet(
    selectedLanguageCode: String,
    onOpenLanguagePicker: () -> Unit,
    onOpenAppearanceSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedLanguageLabel = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic
        .displayNameForCode(selectedLanguageCode)

    OtakuAdaptiveModal(
        title = "Subtitles",
        subtitle = "Choose your language and appearance.",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space4,
                    bottom = OtakuMetrics.Space20
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = OtakuColors.SurfaceElevated,
                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsRow(
                        title = "Preferred Language",
                        trailingValue = selectedLanguageLabel,
                        onClick = onOpenLanguagePicker
                    )
                    SettingsSimpleDivider()
                    SettingsRow(
                        title = "Customize Appearance",
                        subtitle = "Subtitle preview, font, color, and position.",
                        onClick = onOpenAppearanceSettings
                    )
                }
            }
        }
    }
}

/**
 * Shared compact searchable picker for Preferred Subtitle Language.
 * Explains English fallback behavior once in the header and auto-saves on tap.
 */
@Composable
fun SubtitleLanguagePickerSheet(
    selectedLanguageCode: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var languageQuery by rememberSaveable { mutableStateOf("") }
    val normalizedSelected = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic
        .normalizeCode(selectedLanguageCode)
    val defaultCode = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE
    val allLanguages = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.SUPPORTED_SUBTITLE_LANGUAGES
    val filteredLanguages = remember(languageQuery) {
        val q = languageQuery.trim().lowercase()
        if (q.isEmpty()) {
            allLanguages
        } else {
            allLanguages.filter { (code, label) ->
                label.lowercase().contains(q) || code.lowercase().contains(q)
            }
        }
    }

    OtakuAdaptiveModal(
        title = "Preferred Subtitle Language",
        subtitle = "Falls back to English when unavailable.",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            OtakuSearchField(
                value = languageQuery,
                onValueChange = { languageQuery = it },
                placeholder = "Search languages..."
            )
            if (filteredLanguages.isEmpty()) {
                Text(
                    text = "No matching languages",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextMuted,
                    modifier = Modifier.padding(vertical = OtakuMetrics.Space16)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    contentPadding = PaddingValues(bottom = OtakuMetrics.Space16),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredLanguages, key = { it.first }) { (code, label) ->
                        val isSelected = normalizedSelected == code
                        val rowBg = if (isSelected) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated
                        val rowBorder = if (isSelected) OtakuColors.BorderStrong else OtakuColors.Border.copy(alpha = 0.7f)
                        Surface(
                            color = rowBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.7.dp, rowBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLanguage(code) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = OtakuMetrics.Space8),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (code == defaultCode) {
                                        Text(
                                            text = "Default",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = OtakuIcons.Check,
                                        contentDescription = "Selected",
                                        tint = OtakuColors.TextPrimary,
                                        modifier = Modifier.size(16.dp)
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

/**
 * Shared direct picker sheet for Preferred Streaming Source, reused by both
 * Settings Home / Search and the Yipyip hub shortcut without an intermediate page.
 */
@Composable
fun PreferredStreamingSourcePickerSheet(
    selectedSourceId: String,
    sources: List<com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor>,
    onSelectSource: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val autoId = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID
    OtakuAdaptiveModal(
        title = "Preferred Streaming Source",
        subtitle = "Automatically falls back if unavailable",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space4,
                    bottom = OtakuMetrics.Space16
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OtakuSelectionRow(
                title = "Automatic (Default)",
                subtitle = "First installed active source, then fallback",
                selected = selectedSourceId.isBlank() || selectedSourceId == autoId,
                onClick = { onSelectSource(autoId) }
            )
            sources.forEach { src ->
                OtakuSelectionRow(
                    title = src.name,
                    subtitle = "Prioritize ${src.name} first when matching anime",
                    selected = selectedSourceId == src.id,
                    onClick = { onSelectSource(src.id) }
                )
            }
        }
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: String)

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 1.0.sp
        ),
        fontWeight = FontWeight.SemiBold,
        color = OtakuColors.TextMuted,
        modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
    )
}

@Composable
private fun SettingsFeaturedPlaybackCard(
    speedLabel: String,
    versionLabel: String,
    boostEnabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Icon(
                painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                contentDescription = null,
                tint = OtakuColors.TextPrimary.copy(alpha = 0.06f),
                modifier = Modifier
                    .size(124.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 22.dp, y = (-18).dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    SettingsIconBadge(icon = OtakuIcons.Play)
                    Icon(
                        imageVector = OtakuIcons.ChevronRight,
                        contentDescription = null,
                        tint = OtakuColors.TextMuted,
                        modifier = Modifier.size(OtakuMetrics.IconInline)
                    )
                }
                Column(
                    modifier = Modifier.padding(end = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Playback & Audio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Speed, autoplay, watched tracking & volume boost",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsMetaPill(speedLabel)
                    SettingsMetaPill(versionLabel)
                    SettingsMetaPill(if (boostEnabled) "Boost On" else "Boost Off")
                }
            }
        }
    }
}

@Composable
private fun SettingsMetaPill(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(OtakuColors.SurfaceElevated)
            .border(0.6.dp, OtakuColors.Border, CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = OtakuColors.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SettingsBentoTile(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                SettingsIconBadge(icon = icon)
                Icon(
                    imageVector = OtakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsCompactOptionChip(
    label: String,
    caption: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated
    val fg = if (selected) OtakuColors.SelectedControlText else OtakuColors.TextPrimary
    val captionColor = if (selected) {
        OtakuColors.SelectedControlText.copy(alpha = 0.72f)
    } else {
        OtakuColors.TextMuted
    }
    val borderColor = if (selected) OtakuColors.SelectedControl else OtakuColors.Border

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.7.dp, borderColor),
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = captionColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SettingsSegmentedRow(
    title: String,
    subtitle: String,
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (highlighted) Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) OtakuColors.TextMuted else OtakuColors.TextMuted.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        OtakuSegmentedControl(
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            enabled = enabled,
            scrollableWhenTight = false
        )
    }
}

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
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = OtakuColors.TextMuted,
                modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
            )
        }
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
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    checked: Boolean,
    highlighted: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (highlighted) Modifier.background(OtakuColors.SurfaceHighlight) else Modifier)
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
