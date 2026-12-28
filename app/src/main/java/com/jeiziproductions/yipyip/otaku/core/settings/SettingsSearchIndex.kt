package com.jeiziproductions.yipyip.otaku.core.settings

/**
 * Pure, testable search index for App Settings.
 * Supports matching titles, descriptions, sections, and nested setting keywords.
 * Subsequent phases extend [ENTRIES] cleanly without duplicating setting controls.
 */
enum class SettingsDestination {
    PLAYBACK_SPEED,
    AUTOPLAY,
    AUTO_MARK_WATCHED,
    COMPLETION_THRESHOLD,
    PREFERRED_ANIME_VERSION,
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
        // PLAYBACK
        SettingsSearchEntry(
            id = "playback_speed",
            destination = SettingsDestination.PLAYBACK_SPEED,
            section = "PLAYBACK",
            title = "Default Playback Speed",
            description = "Applied when starting a new episode",
            keywords = listOf("playback", "speed", "rate", "tempo", "0.5x", "1.0x", "1.25x", "1.5x", "2.0x", "player")
        ),
        SettingsSearchEntry(
            id = "autoplay_next",
            destination = SettingsDestination.AUTOPLAY,
            section = "PLAYBACK",
            title = "Autoplay Next Episode",
            description = "Continue after an episode ends",
            keywords = listOf("playback", "autoplay", "auto-play", "auto play", "next episode", "queue", "player")
        ),
        SettingsSearchEntry(
            id = "auto_mark_watched",
            destination = SettingsDestination.AUTO_MARK_WATCHED,
            section = "PLAYBACK",
            title = "Auto-mark Episodes as Watched",
            description = "Mark watched when reaching threshold",
            keywords = listOf("playback", "watched", "auto-mark", "automatic", "completion", "mark watched", "progress", "tracking", "episode")
        ),
        SettingsSearchEntry(
            id = "completion_threshold",
            destination = SettingsDestination.COMPLETION_THRESHOLD,
            section = "PLAYBACK",
            title = "Completion Threshold",
            description = "Progress needed to mark watched",
            keywords = listOf("playback", "watched", "threshold", "completion", "percent", "percentage", "80%", "90%", "95%")
        ),
        SettingsSearchEntry(
            id = "preferred_anime_version",
            destination = SettingsDestination.PREFERRED_ANIME_VERSION,
            section = "PLAYBACK",
            title = "Preferred Anime Version",
            description = "Default to Subbed or Dubbed episodes when available",
            keywords = listOf("playback", "sub", "subbed", "dub", "dubbed", "version", "language", "default", "anime")
        ),
        // SUBTITLES
        SettingsSearchEntry(
            id = "preferred_subtitle_language",
            destination = SettingsDestination.PREFERRED_SUBTITLE_LANGUAGE,
            section = "SUBTITLES",
            title = "Preferred Subtitle Language",
            description = "Default subtitle track language with English fallback",
            keywords = listOf("subtitle", "subtitles", "language", "english", "filipino", "spanish", "japanese", "fallback", "captions")
        ),
        SettingsSearchEntry(
            id = "subtitle_appearance",
            destination = SettingsDestination.SUBTITLE_APPEARANCE,
            section = "SUBTITLES",
            title = "Subtitle Appearance",
            description = "Position, size, font, colors & styling",
            keywords = listOf(
                "subtitle", "subtitles", "captions", "appearance", "position", "padding",
                "bottom", "size", "font", "scale", "bold", "italic", "serif", "mono",
                "color", "background", "opacity", "outline", "shadow", "edge", "style",
                "embedded", "override", "customization"
            )
        ),
        // EXTENSIONS & SOURCES
        SettingsSearchEntry(
            id = "preferred_streaming_source",
            destination = SettingsDestination.PREFERRED_STREAMING_SOURCE,
            section = "EXTENSIONS & SOURCES",
            title = "Preferred Streaming Source",
            description = "Automatic priority or choose a default provider",
            keywords = listOf("source", "streaming", "provider", "automatic", "default", "priority", "fallback", "extension")
        ),
        SettingsSearchEntry(
            id = "manage_extensions",
            destination = SettingsDestination.MANAGE_EXTENSIONS,
            section = "EXTENSIONS & SOURCES",
            title = "Manage Extensions",
            description = "Install, update, load, or remove streaming sources",
            keywords = listOf("extensions", "sources", "plugins", "repositories", "repo", "cs3", "manage", "providers")
        ),
        SettingsSearchEntry(
            id = "restore_extensions",
            destination = SettingsDestination.RESTORE_EXTENSIONS,
            section = "EXTENSIONS & SOURCES",
            title = "Restore Active Extensions",
            description = "Reload previously approved installed plugins",
            keywords = listOf("extensions", "sources", "restore", "active", "reload", "auto-restore", "restart", "approved")
        ),
        SettingsSearchEntry(
            id = "source_troubleshooting",
            destination = SettingsDestination.SOURCE_TROUBLESHOOTING,
            section = "EXTENSIONS & SOURCES",
            title = "Source Troubleshooting",
            description = "Fix unloaded or incompatible sources",
            keywords = listOf("extensions", "sources", "troubleshooting", "error", "fix", "unloaded", "incompatible", "broken")
        ),
        // DOWNLOADS
        SettingsSearchEntry(
            id = "download_location",
            destination = SettingsDestination.DOWNLOAD_LOCATION,
            section = "DOWNLOADS",
            title = "Download Location",
            description = "Public Downloads, App Storage, Movies, or Custom Folder",
            keywords = listOf("download", "downloads", "storage", "folder", "location", "gallery", "movies", "saf", "custom", "offline")
        ),
        SettingsSearchEntry(
            id = "download_wifi_only",
            destination = SettingsDestination.DOWNLOAD_WIFI_ONLY,
            section = "DOWNLOADS",
            title = "Wi-Fi Only Downloads",
            description = "Pause offline downloads on metered mobile networks",
            keywords = listOf("download", "downloads", "wifi", "wi-fi", "metered", "mobile data", "offline")
        ),
        SettingsSearchEntry(
            id = "download_parallel_limit",
            destination = SettingsDestination.DOWNLOAD_PARALLEL_LIMIT,
            section = "DOWNLOADS",
            title = "Parallel Downloads",
            description = "Maximum simultaneous offline downloads",
            keywords = listOf("download", "downloads", "parallel", "concurrent", "simultaneous", "queue", "limit")
        ),
        SettingsSearchEntry(
            id = "download_storage_usage",
            destination = SettingsDestination.DOWNLOAD_STORAGE_USAGE,
            section = "DOWNLOADS",
            title = "Download Storage Usage",
            description = "Downloaded size and available device storage",
            keywords = listOf("download", "downloads", "storage", "space", "usage", "size", "free")
        ),
        // LIBRARY & DATA
        SettingsSearchEntry(
            id = "manage_library",
            destination = SettingsDestination.MANAGE_LIBRARY,
            section = "LIBRARY & DATA",
            title = "Manage Library",
            description = "View saved anime, watchlist statuses, and favorites",
            keywords = listOf("library", "data", "watchlist", "saved", "favorites", "manage library", "list")
        ),
        SettingsSearchEntry(
            id = "clear_search_history",
            destination = SettingsDestination.CLEAR_SEARCH_HISTORY,
            section = "LIBRARY & DATA",
            title = "Clear Search History",
            description = "Removes recent search queries",
            keywords = listOf("library", "data", "history", "clear", "search history", "queries", "delete")
        ),
        SettingsSearchEntry(
            id = "clear_watch_history",
            destination = SettingsDestination.CLEAR_WATCH_HISTORY,
            section = "LIBRARY & DATA",
            title = "Clear Watch History",
            description = "Removes local watched episode records",
            keywords = listOf("library", "data", "history", "clear", "watch history", "watched", "delete", "reset")
        ),
        SettingsSearchEntry(
            id = "clear_metadata_cache",
            destination = SettingsDestination.CLEAR_METADATA_CACHE,
            section = "LIBRARY & DATA",
            title = "Clear Metadata Cache",
            description = "Refreshes AniList cache; keeps library safe",
            keywords = listOf("library", "data", "cache", "metadata", "anilist", "clear cache", "refresh")
        ),
        // RECOMMENDATIONS
        SettingsSearchEntry(
            id = "personalized_recommendations",
            destination = SettingsDestination.PERSONALIZED_RECOMMENDATIONS,
            section = "RECOMMENDATIONS",
            title = "Personalized Recommendations",
            description = "Show For You and Because You Watched rails on Home",
            keywords = listOf("recommendations", "personalized", "for you", "because you watched", "suggestions", "home")
        ),
        SettingsSearchEntry(
            id = "surprise_recommendations",
            destination = SettingsDestination.SURPRISE_RECOMMENDATIONS,
            section = "RECOMMENDATIONS",
            title = "Surprise Recommendations",
            description = "Occasional monochrome suggestion sheet when idle on Home",
            keywords = listOf("recommendations", "surprise", "popup", "sheet", "occasional", "suggestions", "cooldown")
        ),
        SettingsSearchEntry(
            id = "manage_recommendations",
            destination = SettingsDestination.MANAGE_RECOMMENDATIONS,
            section = "RECOMMENDATIONS",
            title = "Manage Recommendation Preferences",
            description = "Review Interested items or restore Not for me titles",
            keywords = listOf("recommendations", "preferences", "interested", "not for me", "feedback", "undo", "reset", "rejected")
        ),
        // WATCHLIST REMINDERS
        SettingsSearchEntry(
            id = "watchlist_notifications",
            destination = SettingsDestination.WATCHLIST_NOTIFICATIONS,
            section = "WATCHLIST REMINDERS",
            title = "Watchlist Notifications",
            description = "Optional weekly reminder notifications for saved anime",
            keywords = listOf("reminders", "notifications", "watchlist", "alerts", "push", "nudge", "post_notifications")
        ),
        SettingsSearchEntry(
            id = "watching_reminder_threshold",
            destination = SettingsDestination.WATCHING_REMINDER_THRESHOLD,
            section = "WATCHLIST REMINDERS",
            title = "Watching Inactivity Threshold",
            description = "Days before reminding about unfinished anime (14 / 30 / 60)",
            keywords = listOf("reminders", "watching", "inactivity", "threshold", "days", "14", "30", "60")
        ),
        SettingsSearchEntry(
            id = "ptw_reminder_threshold",
            destination = SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD,
            section = "WATCHLIST REMINDERS",
            title = "Plan to Watch Threshold",
            description = "Days before reminding about unstarted saved anime (30 / 60 / 90)",
            keywords = listOf("reminders", "plan to watch", "inactivity", "threshold", "days", "30", "60", "90")
        ),
        SettingsSearchEntry(
            id = "reminder_frequency",
            destination = SettingsDestination.REMINDER_FREQUENCY,
            section = "WATCHLIST REMINDERS",
            title = "Reminder Frequency",
            description = "Maximum notification frequency (at most once per week)",
            keywords = listOf("reminders", "frequency", "cooldown", "weekly", "spam", "interval")
        ),
        // UPDATE
        SettingsSearchEntry(
            id = "auto_check_updates",
            destination = SettingsDestination.AUTO_CHECK_UPDATES,
            section = "UPDATE",
            title = "Automatic Update Checks",
            description = "Check for new releases daily",
            keywords = listOf("update", "updates", "automatic", "auto check", "release", "releases", "github", "daily")
        ),
        SettingsSearchEntry(
            id = "check_updates",
            destination = SettingsDestination.CHECK_UPDATES,
            section = "UPDATE",
            title = "Check for Updates",
            description = "Check official GitHub Releases",
            keywords = listOf("update", "updates", "check", "download", "new version", "release", "github")
        ),
        SettingsSearchEntry(
            id = "installed_version",
            destination = SettingsDestination.INSTALLED_VERSION,
            section = "UPDATE",
            title = "Installed Version",
            description = "Current app version installed on device",
            keywords = listOf("update", "version", "build", "installed")
        ),
        // HELP & GUIDES
        SettingsSearchEntry(
            id = "help_getting_started",
            destination = SettingsDestination.HELP_GETTING_STARTED,
            section = "HELP & GUIDES",
            title = "Getting Started",
            description = "How Yipyip Otaku works",
            keywords = listOf("help", "guides", "getting started", "start", "tutorial", "basics")
        ),
        SettingsSearchEntry(
            id = "help_player_gestures",
            destination = SettingsDestination.HELP_PLAYER_GESTURES,
            section = "HELP & GUIDES",
            title = "Player Gestures",
            description = "Touch controls and shortcuts",
            keywords = listOf("help", "guides", "gestures", "controls", "seek", "brightness", "volume", "double tap", "shortcuts")
        ),
        SettingsSearchEntry(
            id = "help_extension_setup",
            destination = SettingsDestination.HELP_EXTENSION_SETUP,
            section = "HELP & GUIDES",
            title = "Extension Setup Guide",
            description = "Install, approve, and load sources",
            keywords = listOf("help", "guides", "extension setup", "install", "approve", "load", "sources", "setup")
        ),
        SettingsSearchEntry(
            id = "help_troubleshooting",
            destination = SettingsDestination.HELP_TROUBLESHOOTING,
            section = "HELP & GUIDES",
            title = "Troubleshooting",
            description = "Common issues and recovery",
            keywords = listOf("help", "guides", "troubleshooting", "fix", "issues", "errors", "recovery")
        ),
        SettingsSearchEntry(
            id = "show_onboarding",
            destination = SettingsDestination.SHOW_ONBOARDING,
            section = "HELP & GUIDES",
            title = "Show Onboarding",
            description = "Reopen the welcome and source setup walkthrough",
            keywords = listOf("onboarding", "welcome", "setup", "walkthrough", "intro", "first launch", "sources")
        ),
        SettingsSearchEntry(
            id = "whats_new",
            destination = SettingsDestination.WHATS_NEW,
            section = "HELP & GUIDES",
            title = "What's New",
            description = "View highlights for the Personalization & Experience Update",
            keywords = listOf("what's new", "whats new", "changelog", "highlights", "features", "update", "1.1.0")
        ),
        // ABOUT
        SettingsSearchEntry(
            id = "about",
            destination = SettingsDestination.ABOUT,
            section = "ABOUT",
            title = "About Yipyip Otaku",
            description = "Version, open-source licenses & project info",
            keywords = listOf("about", "version", "yipyip", "licenses", "gpl", "github", "jeizi", "credits")
        ),
        // DEVELOPER OPTIONS
        SettingsSearchEntry(
            id = "dev_diagnostics",
            destination = SettingsDestination.DEVELOPER_DIAGNOSTICS,
            section = "DEVELOPER OPTIONS",
            title = "Developer Diagnostics",
            description = "Runtime status, compatibility checks",
            keywords = listOf("developer", "diagnostics", "runtime", "engine", "status", "debug"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_logs",
            destination = SettingsDestination.EXTENSION_LOGS,
            section = "DEVELOPER OPTIONS",
            title = "Extension Logs",
            description = "Open diagnostic logs tab",
            keywords = listOf("developer", "extension logs", "logs", "diagnostics", "errors"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_backend",
            destination = SettingsDestination.BACKEND_TESTING,
            section = "DEVELOPER OPTIONS",
            title = "Backend Testing",
            description = "Test providers and streams",
            keywords = listOf("developer", "backend", "testing", "providers", "streams"),
            requiresDeveloperMode = true
        ),
        SettingsSearchEntry(
            id = "dev_disable",
            destination = SettingsDestination.DISABLE_DEVELOPER_MODE,
            section = "DEVELOPER OPTIONS",
            title = "Disable Developer Mode",
            description = "Hide developer options from Settings",
            keywords = listOf("developer", "disable", "hide", "turn off"),
            requiresDeveloperMode = true
        )
    )

    /**
     * Searches settings by title, description, section, and keywords.
     * Supports multi-word queries where every token must match somewhere in the entry.
     * Results are ranked: title prefix > title contains > description/keyword > section.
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
