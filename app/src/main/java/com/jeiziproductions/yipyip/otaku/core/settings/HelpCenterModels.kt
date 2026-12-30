package com.jeiziproductions.yipyip.otaku.core.settings

enum class PlayerGestureDemo(
    val label: String,
    val caption: String,
    val detail: String
) {
    SINGLE_TAP(
        label = "Single Tap",
        caption = "Show or hide player controls",
        detail = "Tap anywhere on the video once to toggle the overlay controls."
    ),
    DOUBLE_TAP(
        label = "Double Tap",
        caption = "Rewind or forward 10 seconds",
        detail = "Double-tap the left half to rewind 10s, or the right half to skip forward 10s."
    ),
    SWIPE_SEEK(
        label = "Swipe to Seek",
        caption = "Precise horizontal scrubbing",
        detail = "Drag left or right anywhere on the screen, then release to seek."
    ),
    BRIGHTNESS(
        label = "Brightness",
        caption = "Vertical drag on left side",
        detail = "Swipe up or down on the left half to adjust player brightness without leaving fullscreen."
    ),
    VOLUME(
        label = "Volume",
        caption = "Vertical drag on right side",
        detail = "Swipe up or down on the right half for 0%–100% volume, and up to 200% when Volume Boost is enabled."
    ),
    LOCK(
        label = "Lock",
        caption = "Prevent accidental touches",
        detail = "Tap the lock icon on the left side of the player to disable gestures until you tap unlock in the same spot."
    )
}

enum class TroubleshootingCategory(val title: String) {
    EXTENSIONS_SOURCES("EXTENSIONS & SOURCES"),
    PLAYBACK_SUBTITLES("PLAYBACK & SUBTITLES"),
    DOWNLOADS_OFFLINE("DOWNLOADS & OFFLINE"),
    LIBRARY_DISCOVERY("LIBRARY & DISCOVERY"),
    SHARING("SHARING & EXPORT"),
    UPDATES_NOTIFICATIONS("UPDATES & NOTIFICATIONS")
}

enum class TroubleshootingFilter(val label: String) {
    ALL("All"),
    EXTENSIONS("Extensions"),
    PLAYBACK("Playback"),
    DOWNLOADS("Downloads"),
    LIBRARY("Library"),
    SHARING("Sharing");

    fun matches(category: TroubleshootingCategory): Boolean = when (this) {
        ALL -> true
        EXTENSIONS -> category == TroubleshootingCategory.EXTENSIONS_SOURCES
        PLAYBACK -> category == TroubleshootingCategory.PLAYBACK_SUBTITLES
        DOWNLOADS -> category == TroubleshootingCategory.DOWNLOADS_OFFLINE
        LIBRARY -> category == TroubleshootingCategory.LIBRARY_DISCOVERY ||
            category == TroubleshootingCategory.UPDATES_NOTIFICATIONS
        SHARING -> category == TroubleshootingCategory.SHARING
    }
}

data class TroubleshootingStep(
    val title: String,
    val detail: String
)

enum class TroubleshootingAction {
    OPEN_EXTENSIONS,
    OPEN_SEARCH,
    OPEN_DOWNLOADS,
    OPEN_SUBTITLE_SETTINGS,
    OPEN_LIBRARY,
    OPEN_SETTINGS,
    OPEN_UPDATES
}

enum class TroubleshootingIcon {
    EXTENSIONS,
    SEARCH,
    PLAY,
    SUBTITLES,
    VOLUME,
    DOWNLOAD,
    LIBRARY,
    SETTINGS,
    BELL,
    UPDATE,
    SHARE
}

data class TroubleshootingItem(
    val id: String,
    val category: TroubleshootingCategory,
    val icon: TroubleshootingIcon,
    val title: String,
    val summary: String,
    val explanation: String,
    val steps: List<String>,
    val actionLabel: String,
    val action: TroubleshootingAction,
    val structuredSteps: List<TroubleshootingStep> = emptyList(),
    val whyThisHappens: String? = null
) {
    fun resolvedSteps(): List<TroubleshootingStep> =
        structuredSteps.ifEmpty {
            steps.map { raw ->
                val split = raw.split(".", limit = 2)
                if (split.size == 2 && split[1].trim().isNotEmpty()) {
                    TroubleshootingStep(title = split[0].trim(), detail = split[1].trim())
                } else {
                    TroubleshootingStep(title = raw.trimEnd('.'), detail = "")
                }
            }
        }
}

data class QuickHelpItem(
    val id: String,
    val title: String,
    val answer: String,
    val keywords: List<String> = emptyList()
)

object HelpCenterCatalog {
    val TROUBLESHOOTING_ITEMS: List<TroubleshootingItem> = listOf(
        // A. EXTENSIONS & SOURCES
        TroubleshootingItem(
            id = "source_not_active",
            category = TroubleshootingCategory.EXTENSIONS_SOURCES,
            icon = TroubleshootingIcon.EXTENSIONS,
            title = "Streaming source not active",
            summary = "Installed extension is currently unloaded",
            explanation = "The extension is installed on your device, but it isn't currently loaded into the runtime.",
            steps = listOf(
                "Open Yipyip → Extensions.",
                "Find the extension under Downloaded.",
                "Tap Load to activate it, then retry the anime."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Open Extensions", "Go to Yipyip → Extensions."),
                TroubleshootingStep("Find your plugin", "Look under the Downloaded list."),
                TroubleshootingStep("Load and retry", "Tap Load to activate it, then reopen the anime.")
            ),
            whyThisHappens = "Approved extensions normally auto-restore on launch, but a plugin can remain unloaded after an update or manual unload.",
            actionLabel = "Manage Extensions",
            action = TroubleshootingAction.OPEN_EXTENSIONS
        ),
        TroubleshootingItem(
            id = "source_unavailable",
            category = TroubleshootingCategory.EXTENSIONS_SOURCES,
            icon = TroubleshootingIcon.EXTENSIONS,
            title = "Previously selected source unavailable",
            summary = "Linked provider could not be found",
            explanation = "The provider previously linked to this anime is no longer active or available.",
            steps = listOf(
                "Open Anime Details and use Find Sources to link another loaded provider.",
                "Or check Yipyip → Extensions to reinstall the source."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Relink a source", "Open Anime Details and tap Find Sources to choose another loaded provider."),
                TroubleshootingStep("Reinstall if missing", "Check Yipyip → Extensions to restore or reinstall the removed source.")
            ),
            whyThisHappens = "Third-party extensions can be removed, disabled, or renamed inside their repository over time.",
            actionLabel = "Manage Extensions",
            action = TroubleshootingAction.OPEN_EXTENSIONS
        ),
        TroubleshootingItem(
            id = "extension_install_failed",
            category = TroubleshootingCategory.EXTENSIONS_SOURCES,
            icon = TroubleshootingIcon.EXTENSIONS,
            title = "Extension installation or loading failed",
            summary = "Plugin failed to download, approve, or load",
            explanation = "The extension could not be downloaded, approved, or initialized.",
            steps = listOf(
                "Check your internet connection and refresh the repository.",
                "Review the approval prompt and confirm installation.",
                "If loading still fails, unload and retry from Extensions."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Refresh the repository", "Check your internet connection and reload the extension list."),
                TroubleshootingStep("Confirm approval", "Accept the plugin approval prompt before loading."),
                TroubleshootingStep("Retry loading", "If it still fails, unload the plugin and try again from Extensions.")
            ),
            whyThisHappens = "Temporary repository outages, incomplete downloads, or unconfirmed approval prompts can prevent plugins from loading.",
            actionLabel = "Manage Extensions",
            action = TroubleshootingAction.OPEN_EXTENSIONS
        ),
        TroubleshootingItem(
            id = "extension_compat",
            category = TroubleshootingCategory.EXTENSIONS_SOURCES,
            icon = TroubleshootingIcon.EXTENSIONS,
            title = "Extension compatibility errors",
            summary = "Plugin may not match the current runtime",
            explanation = "This extension may be outdated or incompatible with the current runtime.",
            steps = listOf(
                "Check Yipyip → Extensions for a newer version of the plugin.",
                "Switch to another working streaming source if no update is available."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check for plugin updates", "Open Yipyip → Extensions and look for a newer version."),
                TroubleshootingStep("Switch sources", "Use another active provider if no update is available yet.")
            ),
            whyThisHappens = "Third-party extensions rely on upstream websites and runtime APIs that can change independently of Yipyip Otaku.",
            actionLabel = "Manage Extensions",
            action = TroubleshootingAction.OPEN_EXTENSIONS
        ),
        TroubleshootingItem(
            id = "anime_not_found",
            category = TroubleshootingCategory.EXTENSIONS_SOURCES,
            icon = TroubleshootingIcon.SEARCH,
            title = "Anime not found in a streaming provider",
            summary = "Shown on AniList but missing from a source",
            explanation = "The title exists in the catalog, but this streaming source returned no match.",
            steps = listOf(
                "Try an alternative English or romaji title in Search.",
                "Use Find Sources on Anime Details to check other loaded providers."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Try another title", "Search using the English or romaji title variant."),
                TroubleshootingStep("Check other providers", "Tap Find Sources on Anime Details to search across loaded sources.")
            ),
            whyThisHappens = "AniList provides catalog metadata only — actual availability depends on installed CloudStream sources, which may index titles differently.",
            actionLabel = "Open Search",
            action = TroubleshootingAction.OPEN_SEARCH
        ),

        // B. PLAYBACK & SUBTITLES
        TroubleshootingItem(
            id = "playback_failed",
            category = TroubleshootingCategory.PLAYBACK_SUBTITLES,
            icon = TroubleshootingIcon.PLAY,
            title = "Video playback failed",
            summary = "Stream timed out or could not decode",
            explanation = "The video stream failed to load, timed out, or could not be decoded.",
            steps = listOf(
                "Tap Retry inside the player to request a fresh stream.",
                "Open Playback Settings (sliders icon at top-right) and choose Change Server.",
                "Switch to another streaming source if all mirrors fail."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Retry the stream", "Tap Retry inside the player to request a fresh link."),
                TroubleshootingStep("Change server", "Open Playback Settings (sliders icon at top-right) and pick another server."),
                TroubleshootingStep("Switch sources", "Try a different streaming provider if every mirror fails.")
            ),
            whyThisHappens = "Streaming links expire quickly and mirrors can go down temporarily. Online stream errors are separate from offline download playback issues.",
            actionLabel = "Manage Extensions",
            action = TroubleshootingAction.OPEN_EXTENSIONS
        ),
        TroubleshootingItem(
            id = "video_buffering",
            category = TroubleshootingCategory.PLAYBACK_SUBTITLES,
            icon = TroubleshootingIcon.PLAY,
            title = "Video keeps buffering",
            summary = "Frequent pauses during streaming",
            explanation = "Playback is pausing frequently while waiting for video data.",
            steps = listOf(
                "Open Playback Settings (sliders icon) and lower the video quality.",
                "Switch to a faster server/mirror from the same screen."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Lower video quality", "Open Playback Settings (sliders icon) and choose a lower resolution."),
                TroubleshootingStep("Switch mirrors", "Select a faster server from the same menu.")
            ),
            whyThisHappens = "Slow upstream mirrors, high bitrates, or unstable Wi-Fi/mobile connections can cause repeated buffering.",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),
        TroubleshootingItem(
            id = "wrong_sub_dub",
            category = TroubleshootingCategory.PLAYBACK_SUBTITLES,
            icon = TroubleshootingIcon.VOLUME,
            title = "Wrong Subbed/Dubbed version or audio",
            summary = "Unexpected language or audio track playing",
            explanation = "The episode opened in a different audio version than expected.",
            steps = listOf(
                "Switch between Subbed and Dubbed on Anime Details when available.",
                "Check your default under App Settings → Playback & Audio → Preferred Anime Version."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Toggle on Anime Details", "Switch between Subbed and Dubbed when both are provided."),
                TroubleshootingStep("Check your default", "Open App Settings → Playback & Audio → Preferred Anime Version.")
            ),
            whyThisHappens = "Not every provider or episode supplies both Subbed and Dubbed tracks, so Yipyip falls back to what is available.",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),
        TroubleshootingItem(
            id = "subtitles_missing",
            category = TroubleshootingCategory.PLAYBACK_SUBTITLES,
            icon = TroubleshootingIcon.SUBTITLES,
            title = "Subtitles missing or incorrect",
            summary = "No captions, wrong language, or timing drift",
            explanation = "Captions are missing, showing the wrong language, or slightly out of sync.",
            steps = listOf(
                "Open Playback Settings inside the player to pick another track or adjust timing.",
                "Try another server if no subtitle track is listed.",
                "Check Subtitle Appearance if text is hidden by color or position."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Pick another track", "Open Playback Settings in the player to switch tracks or adjust timing."),
                TroubleshootingStep("Try another server", "Some mirrors omit separate subtitle files."),
                TroubleshootingStep("Check Subtitle Appearance", "Make sure font color and vertical position keep captions visible.")
            ),
            whyThisHappens = "Subtitle availability and timing depend on the active streaming mirror; Yipyip falls back to English when your preferred language is unavailable.",
            actionLabel = "Open Subtitles",
            action = TroubleshootingAction.OPEN_SUBTITLE_SETTINGS
        ),
        TroubleshootingItem(
            id = "controls_or_volume",
            category = TroubleshootingCategory.PLAYBACK_SUBTITLES,
            icon = TroubleshootingIcon.VOLUME,
            title = "Player controls or volume problems",
            summary = "Gestures unresponsive or boost above 100% missing",
            explanation = "Touch gestures are locked or volume boost above 100% is turned off.",
            steps = listOf(
                "Tap the screen and unlock gestures if the lock icon is active.",
                "Check App Settings → Playback & Audio → Volume Boost."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Unlock gestures", "Tap the screen and clear the lock icon if active."),
                TroubleshootingStep("Verify Volume Boost", "Check App Settings → Playback & Audio → Volume Boost.")
            ),
            whyThisHappens = "Some audio output devices limit loudness enhancement, and boost above 100% resets between sessions for safety.",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),

        // C. DOWNLOADS & OFFLINE
        TroubleshootingItem(
            id = "download_failed",
            category = TroubleshootingCategory.DOWNLOADS_OFFLINE,
            icon = TroubleshootingIcon.DOWNLOAD,
            title = "Download failed or stuck",
            summary = "Transfer stopped, timed out, or was rejected",
            explanation = "The download was interrupted or rejected by the server.",
            steps = listOf(
                "Check your connection (and Wi-Fi Only setting) plus free device storage.",
                "Open Downloads to retry or cancel the stuck job.",
                "Use Choose Another Download on the episode page to try a different quality or server."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check your connection", "Make sure internet is available, Wi-Fi Only allows it, and storage isn't full."),
                TroubleshootingStep("Retry the download", "Open Downloads and select Retry or cancel a stuck job."),
                TroubleshootingStep("Try another server", "Use Choose Another Download on the episode to pick a different stream.")
            ),
            whyThisHappens = "Direct downloads can fail from network drops, expired links, unsupported stream formats, or HTTP 403 server restrictions.",
            actionLabel = "Open Downloads",
            action = TroubleshootingAction.OPEN_DOWNLOADS
        ),
        TroubleshootingItem(
            id = "offline_cannot_play",
            category = TroubleshootingCategory.DOWNLOADS_OFFLINE,
            icon = TroubleshootingIcon.DOWNLOAD,
            title = "Offline video cannot play",
            summary = "Downloaded episode fails or shows missing",
            explanation = "The local episode file is missing, moved, or incomplete.",
            steps = listOf(
                "Open Downloads and check if the episode shows unavailable.",
                "Delete the broken entry and re-download when online."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check file status", "Open Downloads and see whether the episode shows unavailable."),
                TroubleshootingStep("Re-download the episode", "Remove the broken entry and download it again while online.")
            ),
            whyThisHappens = "Files moved or deleted outside the app cannot be played, and HLS downloads are stored as app-managed offline caches rather than standalone MP4 files.",
            actionLabel = "Open Downloads",
            action = TroubleshootingAction.OPEN_DOWNLOADS
        ),
        TroubleshootingItem(
            id = "offline_subtitles_missing",
            category = TroubleshootingCategory.DOWNLOADS_OFFLINE,
            icon = TroubleshootingIcon.SUBTITLES,
            title = "Offline subtitles missing",
            summary = "Video plays offline without captions",
            explanation = "No subtitle track was bundled or saved with the offline episode.",
            steps = listOf(
                "Confirm the episode shows a subtitle track when streaming online.",
                "Try downloading another compatible quality or server option."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check online subtitles", "Confirm the episode lists captions while streaming online."),
                TroubleshootingStep("Download another option", "Try another compatible quality or server that includes subtitles.")
            ),
            whyThisHappens = "The source may not have exposed a separate subtitle file, or the subtitle download failed while saving the episode.",
            actionLabel = "Open Downloads",
            action = TroubleshootingAction.OPEN_DOWNLOADS
        ),
        TroubleshootingItem(
            id = "download_storage_issues",
            category = TroubleshootingCategory.DOWNLOADS_OFFLINE,
            icon = TroubleshootingIcon.DOWNLOAD,
            title = "Download storage or location issues",
            summary = "Low space or inaccessible folder",
            explanation = "The selected download folder may be low on space or missing permission.",
            steps = listOf(
                "Check available space at the top of Downloads.",
                "Review Download Location under App Settings → Downloads."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check free space", "Review storage usage at the top of Downloads."),
                TroubleshootingStep("Verify Download Location", "Open App Settings → Downloads and confirm your folder selection.")
            ),
            whyThisHappens = "Custom SAF folders can lose access permissions after system changes. Changing locations never automatically deletes existing downloads.",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),

        // D. LIBRARY & DISCOVERY
        TroubleshootingItem(
            id = "watchlist_progress_sync",
            category = TroubleshootingCategory.LIBRARY_DISCOVERY,
            icon = TroubleshootingIcon.LIBRARY,
            title = "Watchlist or progress not updating",
            summary = "Status or watched checkmarks seem out of sync",
            explanation = "Your watchlist status or episode completion state didn't update as expected.",
            steps = listOf(
                "Verify whether the anime uses Auto or a manual status in Manage Library.",
                "Play past the completion threshold or mark the episode watched manually."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check Auto vs manual mode", "Open Manage Library on Anime Details to confirm how status is managed."),
                TroubleshootingStep("Reach the threshold", "Play past your completion threshold or mark the episode watched manually.")
            ),
            whyThisHappens = "Watchlist status and episode progress are stored separately. Merely opening the player without saving playback progress does not mark an episode watched.",
            actionLabel = "Open Library",
            action = TroubleshootingAction.OPEN_LIBRARY
        ),
        TroubleshootingItem(
            id = "search_filters_not_loading",
            category = TroubleshootingCategory.LIBRARY_DISCOVERY,
            icon = TroubleshootingIcon.SEARCH,
            title = "Anime search or filters not loading",
            summary = "AniList catalog timed out or returned empty",
            explanation = "Catalog results took too long to load or matched zero anime.",
            steps = listOf(
                "Wait a few seconds and tap Retry if an error banner appears.",
                "Tap Clear Filters or relax one constraint to broaden results."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Retry after a moment", "Wait a few seconds and tap Retry if a network or rate-limit banner appears."),
                TroubleshootingStep("Loosen your filters", "Tap Clear Filters or remove one constraint to broaden results.")
            ),
            whyThisHappens = "Temporary network issues or AniList rate limits (HTTP 429) can briefly delay catalog queries, and strict filter combinations can return zero titles.",
            actionLabel = "Open Search",
            action = TroubleshootingAction.OPEN_SEARCH
        ),
        TroubleshootingItem(
            id = "recommendations_missing",
            category = TroubleshootingCategory.LIBRARY_DISCOVERY,
            icon = TroubleshootingIcon.LIBRARY,
            title = "Personalized recommendations not appearing",
            summary = "For You or Because You Watched is empty",
            explanation = "Personalized rails are disabled or need more local watch activity.",
            steps = listOf(
                "Check Yipyip → App Settings → Recommendations to verify it is enabled.",
                "Watch a few episodes or mark anime as Favorites or Interested."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check Recommendations settings", "Open Yipyip → App Settings → Recommendations and ensure Personalized is on."),
                TroubleshootingStep("Build local activity", "Watch a few episodes, favorite a title, or mark recommendations as Interested.")
            ),
            whyThisHappens = "Recommendations are generated locally from your watch history, favorites, and feedback without requiring an AniList login.",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),

        // E. UPDATES & NOTIFICATIONS
        TroubleshootingItem(
            id = "update_failed",
            category = TroubleshootingCategory.UPDATES_NOTIFICATIONS,
            icon = TroubleshootingIcon.UPDATE,
            title = "Update check or installation failed",
            summary = "Could not check GitHub Releases or install APK",
            explanation = "Yipyip could not fetch the latest release or Android blocked installation.",
            steps = listOf(
                "Open Yipyip → Update and try Check for Updates again.",
                "If installation is blocked, allow install permission for Yipyip Otaku in Android Settings."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Retry the check", "Open Yipyip → Update and tap Check for Updates again."),
                TroubleshootingStep("Allow unknown apps", "Enable Install unknown apps permission for Yipyip Otaku in Android Settings.")
            ),
            whyThisHappens = "Temporary network errors or missing Android install permissions prevent downloaded APKs from completing installation.",
            actionLabel = "Open Update",
            action = TroubleshootingAction.OPEN_UPDATES
        ),
        TroubleshootingItem(
            id = "notifications_missing",
            category = TroubleshootingCategory.UPDATES_NOTIFICATIONS,
            icon = TroubleshootingIcon.BELL,
            title = "Notifications or watchlist reminders missing",
            summary = "No system alerts for reminders or updates",
            explanation = "System notifications or in-app reminder alerts are turned off or on cooldown.",
            steps = listOf(
                "Enable Notifications for Yipyip Otaku in Android Settings.",
                "Check Yipyip → App Settings → Notifications & Reminders."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check Android permission", "Allow Notifications for Yipyip Otaku in Android Settings."),
                TroubleshootingStep("Verify reminder settings", "Open Yipyip → App Settings → Notifications & Reminders.")
            ),
            whyThisHappens = "Android 13+ requires explicit notification permission, and watchlist reminders are rate-limited (at most once per week by default).",
            actionLabel = "Open App Settings",
            action = TroubleshootingAction.OPEN_SETTINGS
        ),
        TroubleshootingItem(
            id = "share_save_failed",
            category = TroubleshootingCategory.SHARING,
            icon = TroubleshootingIcon.SHARE,
            title = "Image not saved to Gallery",
            summary = "Saved Share Card PNG does not appear in photos",
            explanation = "Export failed, storage is low, or your Gallery app has not indexed the new PNG yet.",
            steps = listOf(
                "Check available storage space on your device.",
                "Retry tapping Save Image from the preview.",
                "Check Pictures/Yipyip Otaku or your device file manager.",
                "Restart your Gallery app if the image is not shown immediately."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check storage", "Make sure your device has enough free space to save a high-resolution PNG."),
                TroubleshootingStep("Retry Save Image", "Reopen the Share Card preview and tap Save Image again."),
                TroubleshootingStep("Check saved folder", "Look in Pictures/Yipyip Otaku (or the folder you chose on Android 8–9)."),
                TroubleshootingStep("Refresh Gallery", "Restart your Gallery app if newly exported images take a moment to index.")
            ),
            whyThisHappens = "Low storage, interrupted export, or delayed media indexing can prevent a newly saved PNG from showing up right away.",
            actionLabel = "Open Library",
            action = TroubleshootingAction.OPEN_LIBRARY
        ),
        TroubleshootingItem(
            id = "share_sheet_failed",
            category = TroubleshootingCategory.SHARING,
            icon = TroubleshootingIcon.SHARE,
            title = "Unable to share an anime card",
            summary = "Android Sharesheet fails or target app rejects image",
            explanation = "The export may not have finished, or the chosen receiving app may not accept PNG image sharing.",
            steps = listOf(
                "Wait until the preview finishes rendering.",
                "Tap Share again to reopen the Android Sharesheet.",
                "Choose a compatible app that supports PNG images.",
                "Try Save Image and attach the PNG from Gallery instead."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Wait for preview", "Make sure the Share Card preview has finished generating before tapping Share."),
                TroubleshootingStep("Retry Share", "Tap Share again to reopen the Android Sharesheet."),
                TroubleshootingStep("Pick a compatible app", "Select a receiving app that accepts PNG image attachments."),
                TroubleshootingStep("Use Save Image fallback", "Save the PNG locally and share it directly from your Gallery app.")
            ),
            whyThisHappens = "The Android Sharesheet controls available destinations and how each receiving app handles shared PNG files.",
            actionLabel = "Open Library",
            action = TroubleshootingAction.OPEN_LIBRARY
        ),
        TroubleshootingItem(
            id = "share_poster_missing",
            category = TroubleshootingCategory.SHARING,
            icon = TroubleshootingIcon.SHARE,
            title = "Anime poster is missing",
            summary = "Share Card shows initials instead of artwork",
            explanation = "The poster artwork may be uncached, unavailable, or failed to download while rendering the card.",
            steps = listOf(
                "Open Anime Details to confirm the poster loads.",
                "Check your internet connection if artwork is not cached.",
                "Close and reopen the Share Card preview to retry."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check Anime Details", "Confirm the anime displays a valid poster image."),
                TroubleshootingStep("Check connectivity", "Reconnect to the internet if the poster needs to be fetched."),
                TroubleshootingStep("Reopen preview", "Dismiss and reopen the Share Card sheet to retry loading artwork.")
            ),
            whyThisHappens = "When a poster request fails or returns no image, Yipyip falls back to a clean initials placeholder so export still works.",
            actionLabel = "Open Search",
            action = TroubleshootingAction.OPEN_SEARCH
        ),
        TroubleshootingItem(
            id = "share_layout_issue",
            category = TroubleshootingCategory.SHARING,
            icon = TroubleshootingIcon.SHARE,
            title = "Share Card text or layout looks incorrect",
            summary = "Long note or template feels crowded",
            explanation = "Certain titles or longer custom notes fit better in another template or aspect ratio.",
            steps = listOf(
                "Switch to another card template.",
                "Try toggling between Story (9:16) and Post (4:5).",
                "Shorten your optional recommendation text or heading.",
                "Reopen the preview to confirm the final layout."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Switch template", "Try Spotlight, Editorial, or Minimal (or the shelf layout templates)."),
                TroubleshootingStep("Switch format", "Toggle between Story (9:16) and Post (4:5) for better balance."),
                TroubleshootingStep("Shorten custom text", "Trim optional notes (max 120 chars) or shelf headings."),
                TroubleshootingStep("Refresh preview", "Close and reopen the sheet if the preview appears stale.")
            ),
            whyThisHappens = "Each template reserves different space for full-color posters and typography.",
            actionLabel = "Open Library",
            action = TroubleshootingAction.OPEN_LIBRARY
        ),
        TroubleshootingItem(
            id = "share_shelf_missing",
            category = TroubleshootingCategory.SHARING,
            icon = TroubleshootingIcon.SHARE,
            title = "Cannot find an anime in My Anime Shelf",
            summary = "Expected title is missing from the picker",
            explanation = "Available titles depend on the currently selected source (Favorites, Watchlist, or Custom Collection).",
            steps = listOf(
                "Check which source tab is selected inside My Anime Shelf.",
                "Confirm the anime is saved in Favorites, Watchlist, or that collection.",
                "Reopen My Anime Shelf after updating your Library."
            ),
            structuredSteps = listOf(
                TroubleshootingStep("Check selected source", "Switch between Favorites, Watchlist, and Collection tabs inside the sheet."),
                TroubleshootingStep("Verify membership", "Confirm the anime actually belongs to that source in Library."),
                TroubleshootingStep("Reopen the picker", "Close and reopen My Anime Shelf to refresh the selectable list.")
            ),
            whyThisHappens = "My Anime Shelf only reads from the selected source and never modifies your Favorites, Watchlist, or Collections.",
            actionLabel = "Open Library",
            action = TroubleshootingAction.OPEN_LIBRARY
        )
    )

    val QUICK_HELP_ITEMS: List<QuickHelpItem> = listOf(
        QuickHelpItem(
            id = "start_watching",
            title = "How to start watching",
            answer = "Load an extension under Yipyip → Extensions, pick an anime from Home or Search, and tap any episode. Yipyip selects a compatible source and remembers your last working server.",
            keywords = listOf("watch", "start", "play", "episode", "begin")
        ),
        QuickHelpItem(
            id = "sub_dub",
            title = "Choosing Subbed or Dubbed",
            answer = "Set your default under App Settings → Playback & Audio → Preferred Anime Version. You can also toggle Subbed/Dubbed directly on Anime Details.",
            keywords = listOf("sub", "subbed", "dub", "dubbed", "language", "audio")
        ),
        QuickHelpItem(
            id = "change_server",
            title = "How to change streaming servers",
            answer = "While watching, tap the video to show controls and open the Playback Settings sliders icon (or the quality/speed label) to pick another mirror.",
            keywords = listOf("server", "mirror", "switch", "quality", "stream")
        ),
        QuickHelpItem(
            id = "download_episodes",
            title = "How to download episodes",
            answer = "Open an episode's menu on Anime Details, select Download Episode, choose a quality, and confirm. Track and play offline files via Library's top-right Downloads button.",
            keywords = listOf("download", "offline", "save", "quality", "storage")
        ),
        QuickHelpItem(
            id = "adjust_subtitles",
            title = "Adjusting subtitles",
            answer = "Open Yipyip → Quick Access → Subtitles (or Playback Settings in the player) to choose a preferred language or customize Subtitle Appearance.",
            keywords = listOf("subtitle", "captions", "font", "size", "position", "color")
        ),
        QuickHelpItem(
            id = "collections",
            title = "Managing Watchlist & Collections",
            answer = "On Anime Details, tap the Library icon to set a Watchlist status (including Auto mode), bookmark Favorites, or add the anime to multiple Custom Collections independently.",
            keywords = listOf("watchlist", "collection", "favorite", "bookmark", "library", "auto")
        ),
        QuickHelpItem(
            id = "recommend_anime",
            title = "How to recommend an anime",
            answer = "Open an anime's Details page and tap the Share icon beside Pin at the top-right. Pick a template (Spotlight, Editorial, or Minimal), choose Story (9:16) or Post (4:5), add an optional note, then tap Save Image or Share.",
            keywords = listOf("share", "sharing", "share card", "share cards", "recommend", "recommend anime", "anime recommendation", "story", "post", "png", "export", "gallery", "save image")
        ),
        QuickHelpItem(
            id = "share_collection",
            title = "How to share your anime collection",
            answer = "Tap the Share icon in the Library header (or inside a non-empty Custom Collection). Choose Favorites, Watchlist, or Collection, select up to 6 anime, pick a template and Story/Post format, then Save Image or Share. Creating a card never modifies your Library.",
            keywords = listOf("share", "sharing", "share card", "share cards", "anime shelf", "my anime shelf", "favorites", "watchlist", "collection", "story", "post", "png", "export", "gallery", "save image")
        ),
        QuickHelpItem(
            id = "aniskip_up_next",
            title = "Skip Opening/Ending & Up Next",
            answer = "When AniSkip matches an episode, Skip Opening / Skip Ending buttons appear automatically during the interval even with controls hidden. Up Next appears separately near the end when a real next episode exists. Configure button corners and Swap Side Buttons under App Settings → Playback & Audio → Player Controls.",
            keywords = listOf("aniskip", "skip", "opening", "ending", "op", "ed", "up next", "episode list", "swap", "lock", "position")
        ),
        QuickHelpItem(
            id = "watch_history_remove",
            title = "Removing items from Watch History",
            answer = "Long-press an anime in Watch History to remove it. Use Undo to restore an accidentally removed entry. Removing an item keeps your Watchlist, Favorites, Pinned Anime, Collections, and Downloads intact.",
            keywords = listOf("history", "watch history", "remove", "delete", "undo", "clear", "long press")
        )
    )

    fun filterQuickHelp(query: String): List<QuickHelpItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return QUICK_HELP_ITEMS
        return QUICK_HELP_ITEMS.filter { item ->
            item.title.lowercase().contains(q) ||
                item.answer.lowercase().contains(q) ||
                item.keywords.any { it.contains(q) }
        }
    }

    fun filterTroubleshooting(
        query: String,
        filter: TroubleshootingFilter = TroubleshootingFilter.ALL
    ): List<TroubleshootingItem> {
        val byCategory = TROUBLESHOOTING_ITEMS.filter { filter.matches(it.category) }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return byCategory
        return byCategory.filter { item ->
            item.title.lowercase().contains(q) ||
                item.summary.lowercase().contains(q) ||
                item.explanation.lowercase().contains(q) ||
                item.category.title.lowercase().contains(q) ||
                item.resolvedSteps().any { step ->
                    step.title.lowercase().contains(q) || step.detail.lowercase().contains(q)
                }
        }
    }
}
