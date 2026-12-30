package com.jeiziproductions.yipyip.otaku.core.settings

/**
 * Pure, testable search index for App Settings.
 * Contains only settings that live inside App Settings categories (no stale duplicates
 * for management actions moved to Extensions, Data, Downloads, Update, or About & Help).
 */
enum class SettingsDestination {
    PLAYBACK_SPEED,
    AUTOPLAY,
    AUTO_MARK_WATCHED,
    COMPLETION_THRESHOLD,
    PREFERRED_ANIME_VERSION,
    VOLUME_BOOST,
    PREFERRED_STREAMING_SOURCE,
    SUBTITLE_APPEARANCE,
    PREFERRED_SUBTITLE_LANGUAGE,
    MANAGE_EXTENSIONS,
    RESTORE_EXTENSIONS,
    SOURCE_TROUBLESHOOTING,
    MANAGE_LIBRARY,
    DOWNLOAD_LOCATION,
    DOWNLOAD_WIFI_ONLY,
    DOWNLOAD_PARALLEL_LIMIT,
    DOWNLOAD_STORAGE_USAGE,
    CLEAR_SEARCH_HISTORY,
    CLEAR_WATCH_HISTORY,
    CLEAR_METADATA_CACHE,
    PERSONALIZED_RECOMMENDATIONS,
    SURPRISE_RECOMMENDATIONS,
    MANAGE_RECOMMENDATIONS,
    WATCHLIST_NOTIFICATIONS,
    WATCHING_REMINDER_THRESHOLD,
    PLAN_TO_WATCH_REMINDER_THRESHOLD,
    REMINDER_FREQUENCY,
    AUTO_CHECK_UPDATES,
    CHECK_UPDATES,
    INSTALLED_VERSION,
    HELP_GETTING_STARTED,
    HELP_PLAYER_GESTURES,
    HELP_EXTENSION_SETUP,
    HELP_TROUBLESHOOTING,
    SHOW_ONBOARDING,
    WHATS_NEW,
    ABOUT,
    DEVELOPER_DIAGNOSTICS,
    EXTENSION_LOGS,
    BACKEND_TESTING,
    DISABLE_DEVELOPER_MODE
}

data class SettingsSearchEntry(
    val id: String,
    val destination: SettingsDestination,
    val section: String,
    val title: String,
    val description: String,
    val keywords: List<String> = emptyList(),
    val requiresDeveloperMode: Boolean = false
)

object SettingsSearchIndex {
    val ENTRIES: List<SettingsSearchEntry> = listOf(
        // PLAYBACK & AUDIO
        SettingsSearchEntry(
            id = "playback_speed",
            destination = SettingsDestination.PLAYBACK_SPEED,
            section = "Playback & Audio",
            title = "Default Playback Speed",
            description = "Applied when starting a new episode",
            keywords = listOf("playback", "speed", "rate", "tempo", "0.5x", "1.0x", "1.25x", "1.5x", "2.0x", "player")
        ),
        SettingsSearchEntry(
            id = "autoplay_next",
            destination = SettingsDestination.AUTOPLAY,
            section = "Playback & Audio",
            title = "Autoplay Next Episode",
            description = "Continue after an episode ends",
            keywords = listOf("playback", "autoplay", "auto-play", "auto play", "next episode", "queue", "player")
        ),
        SettingsSearchEntry(
            id = "auto_mark_watched",
            destination = SettingsDestination.AUTO_MARK_WATCHED,
            section = "Playback & Audio",
            title = "Auto-mark Episodes as Watched",
            description = "Mark watched when reaching threshold",
            keywords = listOf("playback", "watched", "auto-mark", "automatic", "completion", "mark watched", "progress", "tracking", "episode")
        ),
        SettingsSearchEntry(
            id = "completion_threshold",
            destination = SettingsDestination.COMPLETION_THRESHOLD,
            section = "Playback & Audio",
            title = "Completion Threshold",
            description = "Progress needed to mark watched",
            keywords = listOf("playback", "watched", "threshold", "completion", "percent", "percentage", "80%", "90%", "95%")
        ),
        SettingsSearchEntry(
            id = "preferred_anime_version",
            destination = SettingsDestination.PREFERRED_ANIME_VERSION,
            section = "Playback & Audio",
            title = "Preferred Anime Version",
            description = "Default to Subbed or Dubbed when available",
            keywords = listOf("playback", "sub", "subbed", "dub", "dubbed", "version", "language", "default", "anime")
        ),
        SettingsSearchEntry(
            id = "volume_boost",
            destination = SettingsDestination.VOLUME_BOOST,
            section = "Playback & Audio",
            title = "Volume Boost",
            description = "Increase volume beyond 100%",
            keywords = listOf("playback", "volume", "boost", "audio", "loudness", "gain", "200%", "amplify", "sound")
        ),
        // SUBTITLES
        SettingsSearchEntry(
            id = "preferred_subtitle_language",
            destination = SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE,
            section = "Subtitles",
            title = "Preferred Subtitle Language",
            description = "Default language with English fallback",
            keywords = listOf("subtitle", "subtitles", "language", "english", "filipino", "spanish", "japanese", "fallback", "captions")
        ),
        SettingsSearchEntry(
            id = "subtitle_appearance",
            destination = SettingsDestination.SUBTITLE_APPEARANCE,
            section = "Subtitles",
            title = "Subtitle Appearance",
            description = "Position, size, font, colors & styling",
            keywords = listOf(
                "subtitle", "subtitles", "captions", "appearance", "position", "padding",
                "bottom", "size", "font", "scale", "bold", "italic", "serif", "mono",
                "color", "background", "opacity", "outline", "shadow", "edge", "style",
                "embedded", "override", "customization"
            )
        ),
        // STREAMING SOURCES
        SettingsSearchEntry(
            id = "preferred_streaming_source",
            destination = SettingsDestination.PREFERRED_STREAMING_SOURCE,
            section = "Streaming Sources",
            title = "Preferred Streaming Provider",
            description = "Automatic priority or default provider",
            keywords = listOf("source", "streaming", "provider", "automatic", "default", "priority", "fallback", "extension")
        ),
        // DOWNLOADS
        SettingsSearchEntry(
            id = "download_location",
            destination = SettingsDestination.DOWNLOAD_LOCATION,
            section = "Downloads",
            title = "Download Location",
            description = "Public Downloads, App Storage, Movies, or Custom Folder",
            keywords = listOf("download", "downloads", "storage", "folder", "location", "gallery", "movies", "saf", "custom", "offline")
        ),
        SettingsSearchEntry(
            id = "download_wifi_only",
            destination = SettingsDestination.DOWNLOAD_WIFI_ONLY,
            section = "Downloads",
            title = "Wi-Fi Only",
            description = "Pause downloads on metered networks",
            keywords = listOf("download", "downloads", "wifi", "wi-fi", "metered", "mobile data", "offline")
        ),
        SettingsSearchEntry(
            id = "download_parallel_limit",
            destination = SettingsDestination.DOWNLOAD_PARALLEL_LIMIT,
            section = "Downloads",
            title = "Parallel Downloads",
            description = "Maximum simultaneous offline downloads",
            keywords = listOf("download", "downloads", "parallel", "concurrent", "simultaneous", "queue", "limit")
        ),
        // RECOMMENDATIONS
        SettingsSearchEntry(
            id = "personalized_recommendations",
            destination = SettingsDestination.PERSONALIZED_RECOMMENDATIONS,
            section = "Recommendations",
            title = "Personalized Recommendations",
            description = "Show For You and Because You Watched on Discovery/Home",
            keywords = listOf("recommendations", "personalized", "for you", "because you watched", "suggestions", "home", "discovery")
        ),
        SettingsSearchEntry(
            id = "surprise_recommendations",
            destination = SettingsDestination.SURPRISE_RECOMMENDATIONS,
            section = "Recommendations",
            title = "Surprise Recommendations",
            description = "Occasional suggestion when idle on Discovery/Home",
            keywords = listOf("recommendations", "surprise", "popup", "sheet", "occasional", "suggestions", "cooldown", "discovery")
        ),
        SettingsSearchEntry(
            id = "manage_recommendations",
            destination = SettingsDestination.MANAGE_RECOMMENDATIONS,
            section = "Recommendations",
            title = "Manage Recommendation Preferences",
            description = "Review Interested items or restore hidden titles",
            keywords = listOf("recommendations", "preferences", "interested", "not for me", "feedback", "undo", "reset", "rejected")
        ),
        // NOTIFICATIONS & REMINDERS
        SettingsSearchEntry(
            id = "watchlist_notifications",
            destination = SettingsDestination.WATCHLIST_NOTIFICATIONS,
            section = "Notifications & Reminders",
            title = "Watchlist Notifications",
            description = "Optional reminders for inactive saved anime",
            keywords = listOf("reminders", "notifications", "watchlist", "alerts", "push", "nudge", "post_notifications")
        ),
        SettingsSearchEntry(
            id = "watching_reminder_threshold",
            destination = SettingsDestination.WATCHING_REMINDER_THRESHOLD,
            section = "Notifications & Reminders",
            title = "Watching Inactivity Threshold",
            description = "Days before reminding about unfinished anime",
            keywords = listOf("reminders", "watching", "inactivity", "threshold", "days", "14", "30", "60")
        ),
        SettingsSearchEntry(
            id = "ptw_reminder_threshold",
            destination = SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD,
            section = "Notifications & Reminders",
            title = "Plan to Watch Threshold",
            description = "Days before reminding about unstarted anime",
            keywords = listOf("reminders", "plan to watch", "inactivity", "threshold", "days", "30", "60", "90")
        ),
        SettingsSearchEntry(
            id = "reminder_frequency",
            destination = SettingsDestination.REMINDER_FREQUENCY,
            section = "Notifications & Reminders",
            title = "Reminder Frequency",
            description = "Maximum notification frequency",
            keywords = listOf("reminders", "frequency", "cooldown", "weekly", "spam", "interval")
        ),
        // DEVELOPER OPTIONS
        SettingsSearchEntry(
            id = "dev_diagnostics",
            destination = SettingsDestination.DEVELOPER_DIAGNOSTICS,
            section = "Developer Options",
            title = "Developer Diagnostics",
            description = "Runtime status, compatibility checks",
            keywords = listOf("developer", "diagnostics", "runtime", "engine", "status", "debug"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_logs",
            destination = SettingsDestination.EXTENSION_LOGS,
            section = "Developer Options",
            title = "Extension Logs",
            description = "Open diagnostic logs tab",
            keywords = listOf("developer", "extension logs", "logs", "diagnostics", "errors"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_backend",
            destination = SettingsDestination.BACKEND_TESTING,
            section = "Developer Options",
            title = "Backend Testing",
            description = "Test providers and streams",
            keywords = listOf("developer", "backend", "testing", "providers", "streams"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_disable",
            destination = SettingsDestination.DISABLE_DEVELOPER_MODE,
            section = "Developer Options",
            title = "Disable Developer Mode",
            description = "Hide developer options from Settings",
            keywords = listOf("developer", "disable", "hide", "turn off"),
            requiresDeveloperMode = true
        )
    )

    fun categorySectionFor(destination: SettingsDestination): String? =
        ENTRIES.firstOrNull { it.destination == destination }?.section

    /**
     * Searches settings by title, description, section, and keywords.
     * Supports multi-word queries where every token must match somewhere in the entry.
     */
    fun search(
        query: String,
        developerModeEnabled: Boolean,
        entries: List<SettingsSearchEntry> = ENTRIES
    ): List<SettingsSearchEntry> {
        val visible = entries.filter { !it.requiresDeveloperMode || developerModeEnabled }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return visible

        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }

        return visible.mapNotNull { entry ->
            val titleLower = entry.title.lowercase()
            val descLower = entry.description.lowercase()
            val sectionLower = entry.section.lowercase()
            val keywordsLower = entry.keywords.map { it.lowercase() }
            val haystack = buildString {
                append(titleLower).append(' ')
                append(descLower).append(' ')
                append(sectionLower).append(' ')
                append(keywordsLower.joinToString(" "))
            }
            if (!tokens.all { haystack.contains(it) }) return@mapNotNull null

            val score = when {
                titleLower.startsWith(trimmed) -> 100
                titleLower.contains(trimmed) -> 80
                keywordsLower.any { it == trimmed } -> 75
                keywordsLower.any { it.contains(trimmed) } -> 60
                descLower.contains(trimmed) -> 50
                tokens.all { titleLower.contains(it) } -> 45
                sectionLower.contains(trimmed) -> 30
                else -> 20
            }
            entry to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
