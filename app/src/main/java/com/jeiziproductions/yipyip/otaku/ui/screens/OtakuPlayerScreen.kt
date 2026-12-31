/*
 * Yipyip Otaku Media3 Player
 * Controls, gesture handling, and seekbar ported/adapted from the local Yipyip (`jeizi-ytprem`)
 * player implementation (`PlayerScreen.kt`, `PlayerGestureController.kt`, `PlayerComponents.kt`).
 * Consumes CloudStream-resolved `StreamCandidate` objects directly without coupling to plugins.
 */
package com.jeiziproductions.yipyip.otaku.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.jeiziproductions.yipyip.otaku.R
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.core.player.AudioTrackCandidate
import com.jeiziproductions.yipyip.otaku.core.player.AniSkipClient
import com.jeiziproductions.yipyip.otaku.core.player.AniSkipInterval
import com.jeiziproductions.yipyip.otaku.core.player.AniSkipResult
import com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus
import com.jeiziproductions.yipyip.otaku.core.player.FriendlyPlaybackError
import com.jeiziproductions.yipyip.otaku.core.player.PlaybackErrorClassifier
import com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner
import com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic
import com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostLogic
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuVolumeBooster
import com.jeiziproductions.yipyip.otaku.ui.player.VolumeBoostAudioProcessor
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.components.formatDurationMs
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuAudioTrackOption
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuCinematicSeekBar
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuGestureMode
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuOrientationPolicy
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuPlaybackSettingsOverlay
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuPlayerHardwareControls
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuPreciseSeekOverlay
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuUpNextDrawer
import com.jeiziproductions.yipyip.otaku.ui.player.OtakuVerticalGestureIndicator
import com.jeiziproductions.yipyip.otaku.ui.player.SubtitleAppearanceHelper
import com.jeiziproductions.yipyip.otaku.ui.player.SubtitleAppearanceOverlay
import com.jeiziproductions.yipyip.otaku.ui.player.SubtitleSyncHelper
import com.jeiziproductions.yipyip.otaku.ui.player.UpNextEpisodeStatus
import com.jeiziproductions.yipyip.otaku.ui.stream.StreamGrouping
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private const val SEEK_DELTA_MS = 10_000L
private const val SKIP_OP_FALLBACK_MS = 95_000L
private const val SKIP_OP_WINDOW_MS = 5 * 60_000L
private const val DOUBLE_TAP_WINDOW_MS = 270L

@OptIn(UnstableApi::class)
@Composable
fun OtakuPlayerScreen(
    state: OtakuAppState,
    okHttpClient: OkHttpClient,
    onSaveProgress: (positionMs: Long, durationMs: Long, watchTimeDeltaMs: Long, lastWatchedQualified: Boolean) -> Unit,
    onSwitchStream: (stream: StreamCandidate, currentPositionMs: Long) -> Unit,
    onSaveQualityPref: (StreamCandidate) -> Unit,
    onSaveSubtitlePref: (language: String?, enabled: Boolean) -> Unit,
    onSaveSubtitleOffset: (episodeId: String, language: String, offsetMs: Long) -> Unit = { _, _, _ -> },
    onUpdateSubtitleAppearance: (SubtitleAppearancePrefs) -> Unit = {},
    onSelectEpisode: (com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode) -> Unit,
    onPlaybackReady: (com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode, StreamCandidate) -> Unit = { _, _ -> },
    onAttemptStreamFallback: (StreamCandidate, Long) -> Boolean = { _, _ -> false },
    onRetryEpisode: () -> Unit = {},
    onSwitchSource: (SourceDescriptor) -> Unit = {},
    offlineDataSourceFactoryProvider: ((headers: Map<String, String>) -> androidx.media3.datasource.DataSource.Factory)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val stream = state.activeStream
    val episode = state.activeEpisode
    val anime = state.currentAnime
    val upNextList = state.upNextEpisodes
    val activeVariantLabel = state.activeDubFilter ?: episode?.dubStatus
    val animePrefs = state.currentAnimePlaybackPrefs

    val currentAnimeKey = remember(
        anime?.id,
        anime?.sourceId,
        state.animeDetails?.anilistId,
        state.currentAniListMedia?.id
    ) {
        if (anime == null) {
            ""
        } else {
            CustomCollectionLogic.canonicalItemKey(
                anilistId = state.animeDetails?.anilistId ?: state.currentAniListMedia?.id,
                sourceId = anime.sourceId,
                animeId = anime.id
            )
        }
    }

    val historyByEpisodeId = remember(state.watchHistory) {
        state.watchHistory.associateBy { it.episodeId }
    }
    val progressByEpisodeId = remember(state.watchHistory) {
        state.watchHistory.associate { it.episodeId to it.progressFraction }
    }
    val episodeStatuses = remember(upNextList, state.episodeProgress, historyByEpisodeId, currentAnimeKey) {
        upNextList.associate { ep ->
            val canonical = EpisodeCompletionLogic.resolveCanonicalProgress(
                episodeId = ep.id,
                animeKey = currentAnimeKey,
                season = ep.season,
                episodeNumber = ep.episodeNumber,
                progressMap = state.episodeProgress
            )
            val fallback = historyByEpisodeId[ep.id]
            ep.id to UpNextEpisodeStatus(
                progressFraction = canonical?.progressFraction ?: fallback?.progressFraction ?: 0f,
                isWatched = canonical?.isCompleted ?: (fallback?.isCompleted == true)
            )
        }
    }

    var isLandscape by rememberSaveable { mutableStateOf(true) }
    var showUpNextDrawer by remember { mutableStateOf(false) }
    var showPlayerSourceSheet by remember { mutableStateOf(false) }
    var showErrorDetails by remember(state.activeEpisode?.id, state.activeStream?.url) { mutableStateOf(false) }

    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness
    }

    // Keep screen awake during playback; always restore normal app orientation & bars on exit/disposal.
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            OtakuPlayerHardwareControls.restoreWindowBrightness(activity, originalBrightness)
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            OtakuOrientationPolicy.restoreNormalAppOrientation(activity)
        }
    }

    LaunchedEffect(isLandscape, activity) {
        OtakuOrientationPolicy.applyPlayerOrientation(activity, landscape = isLandscape)
    }

    // Transition/loading/error shell when the previous stream has been stopped immediately
    // while resolving the newly selected episode (prevents frozen frames & old audio).
    if (stream == null) {
        val targetEpisode = state.loadingEpisode ?: state.failedEpisode ?: episode
        val targetTitle = targetEpisode?.name ?: "Episode"
        val errorMessage = state.episodeLoadError
        BackHandler(enabled = showUpNextDrawer) { showUpNextDrawer = false }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = OtakuIcons.Back,
                        contentDescription = "Back",
                        tint = OtakuColors.TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = targetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    anime?.let {
                        Text(
                            text = it.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (errorMessage != null) {
                val friendly = remember(errorMessage) { PlaybackErrorClassifier.classifyMessage(errorMessage) }
                Surface(
                    color = OtakuColors.SurfaceElevated.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = OtakuMetrics.Space24)
                ) {
                    Column(
                        modifier = Modifier.padding(OtakuMetrics.Space20),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
                        Text(
                            text = friendly.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OtakuColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = friendly.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                        friendly.recoveryHint?.let { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted
                            )
                        }
                        if (showErrorDetails) {
                            Text(
                                text = listOfNotNull(friendly.technicalCode, friendly.technicalDetail).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                            OtakuTextButton(
                                onClick = onRetryEpisode,
                                label = "Retry",
                                color = OtakuColors.TextPrimary
                            )
                            if (friendly.recommendServerOrSource && state.animeSources.size > 1) {
                                OtakuTextButton(
                                    onClick = { showPlayerSourceSheet = true },
                                    label = "Change Source",
                                    color = OtakuColors.TextPrimary
                                )
                            } else if (upNextList.isNotEmpty()) {
                                OtakuTextButton(
                                    onClick = { showUpNextDrawer = true },
                                    label = "Episodes",
                                    color = OtakuColors.TextPrimary
                                )
                            }
                            OtakuTextButton(
                                onClick = { showErrorDetails = !showErrorDetails },
                                label = if (showErrorDetails) "Hide" else "Details",
                                color = OtakuColors.TextMuted
                            )
                            OtakuTextButton(
                                onClick = onBack,
                                label = "Back",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = OtakuMetrics.Space24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = OtakuColors.Accent,
                        modifier = Modifier.size(38.dp),
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = "Loading $targetTitle…",
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (upNextList.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .displayCutoutPadding()
                        .padding(end = 6.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable { showUpNextDrawer = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = OtakuIcons.ChevronLeft,
                        contentDescription = "Episode List",
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            OtakuUpNextDrawer(
                visible = showUpNextDrawer,
                isFullscreen = isLandscape,
                animeTitle = anime?.title.orEmpty(),
                activeVariantLabel = activeVariantLabel,
                episodes = upNextList,
                currentEpisodeId = episode?.id,
                loadingEpisodeId = state.loadingEpisode?.id,
                episodeStatuses = episodeStatuses,
                progressByEpisodeId = progressByEpisodeId,
                onSelectEpisode = onSelectEpisode,
                onDismiss = { showUpNextDrawer = false }
            )

            if (showPlayerSourceSheet) {
                PlayerSourceSelectorSheet(
                    sources = state.animeSources,
                    currentSourceId = anime?.sourceId,
                    onSelectSource = { src ->
                        showPlayerSourceSheet = false
                        onSwitchSource(src)
                    },
                    onDismiss = { showPlayerSourceSheet = false }
                )
            }
        }
        return
    }

    val currentIndex = remember(upNextList, episode) {
        if (episode == null) -1 else upNextList.indexOfFirst { it.id == episode.id }
    }
    val hasNextEpisode = currentIndex >= 0 && currentIndex + 1 < upNextList.size

    // Deduplicated valid subtitles grouped by readable language
    val validSubtitles = remember(stream.subtitles) {
        stream.subtitles
            .filter { it.url.isNotBlank() && it.language.isNotBlank() }
            .distinctBy { "${it.language.lowercase()}|${it.url}" }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var showExtendedBufferingHint by remember { mutableStateOf(false) }
    var playerError by remember(stream.url) { mutableStateOf<FriendlyPlaybackError?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(state.resumePositionMs) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(state.playerPrefs.defaultSpeed) }
    // Automatically open anime playback in landscape (restored cleanly on exit).
    var isZoomFill by remember { mutableStateOf(false) }
    // Apply per-anime or global preferred subtitle language with English fallback.
    var selectedSubtitleUrl by remember(
        stream.url,
        animePrefs.subtitlesEnabled,
        animePrefs.preferredSubtitleLang,
        state.playerPrefs.preferredSubtitleLanguage
    ) {
        val initial = if (animePrefs.subtitlesEnabled == false) {
            null
        } else {
            SmartLanguageLogic.resolveBestSubtitleUrl(
                subtitles = validSubtitles,
                globalPreferredLang = state.playerPrefs.preferredSubtitleLanguage,
                perAnimePreferredLang = animePrefs.preferredSubtitleLang
            )
        }
        mutableStateOf(initial)
    }
    var skipOpUsedForEpisode by remember(episode?.id) { mutableStateOf(false) }
    var upNextDismissedForEpisode by remember(episode?.id) { mutableStateOf(false) }
    var upNextPromptVisible by remember(episode?.id) { mutableStateOf(false) }
    var isAdvancingToNext by remember(episode?.id) { mutableStateOf(false) }
    var aniSkipResult by remember(episode?.id, stream.url) {
        mutableStateOf(AniSkipResult(status = AniSkipStatus.WAITING_METADATA))
    }
    var aniSkipRetryNonce by remember(episode?.id, stream.url) { mutableStateOf(0) }
    var dismissedSkipKey by remember(episode?.id, stream.url) { mutableStateOf<String?>(null) }
    val nextEpisode = remember(upNextList, episode?.id) {
        UpNextPromptLogic.resolveNextEpisode(upNextList, episode)
    }
    val activeAniListId = state.currentAniListMedia?.id
        ?: state.animeDetails?.anilistId
        ?: state.currentSavedEntry?.anilistId
    val knownMalId = state.currentAniListMedia?.idMal
    val resolvedEpisode = remember(episode?.id, episode?.episodeNumber, episode?.displayTitle) {
        UpNextPromptLogic.resolveEpisodeNumber(episode)
    }
    val durationBucket5s = if (durationMs > 0L) durationMs / 5_000L else 0L
    LaunchedEffect(episode?.id, stream.url, activeAniListId, knownMalId, resolvedEpisode?.number, durationBucket5s, aniSkipRetryNonce) {
        if (episode == null) {
            aniSkipResult = AniSkipResult(status = AniSkipStatus.WAITING_METADATA)
            return@LaunchedEffect
        }
        val mappedEp = resolvedEpisode?.number
        val isInferredEp = resolvedEpisode?.inferredFromTitle == true
        if (mappedEp == null) {
            aniSkipResult = AniSkipResult(
                status = AniSkipStatus.EPISODE_MAPPING_UNAVAILABLE,
                malId = knownMalId
            )
            return@LaunchedEffect
        }
        if (durationMs <= 0L) {
            aniSkipResult = AniSkipResult(
                status = AniSkipStatus.WAITING_DURATION,
                malId = knownMalId,
                episodeNumber = mappedEp,
                episodeNumberInferred = isInferredEp
            )
            return@LaunchedEffect
        }
        val resolvedMalId = knownMalId?.takeIf { it > 0 }
            ?: activeAniListId?.takeIf { it > 0 }?.let { alId ->
                aniSkipResult = AniSkipResult(
                    status = AniSkipStatus.FETCHING,
                    episodeNumber = mappedEp,
                    episodeNumberInferred = isInferredEp,
                    durationSec = durationMs / 1000.0,
                    detail = "Resolving MAL ID"
                )
                AniSkipClient.resolveMalIdFromAniList(okHttpClient, alId)
            }
        if (resolvedMalId == null || resolvedMalId <= 0) {
            aniSkipResult = AniSkipResult(
                status = AniSkipStatus.MISSING_MAL_ID,
                episodeNumber = mappedEp,
                episodeNumberInferred = isInferredEp,
                durationSec = durationMs / 1000.0
            )
            return@LaunchedEffect
        }
        aniSkipResult = AniSkipResult(
            status = AniSkipStatus.FETCHING,
            malId = resolvedMalId,
            episodeNumber = mappedEp,
            episodeNumberInferred = isInferredEp,
            durationSec = durationMs / 1000.0
        )
        val fetched = AniSkipClient.fetchSkipTimes(
            okHttpClient = okHttpClient,
            malId = resolvedMalId,
            episodeNumber = mappedEp,
            episodeLengthSec = durationMs / 1000.0,
            forceRefresh = aniSkipRetryNonce > 0
        )
        aniSkipResult = fetched.copy(episodeNumberInferred = isInferredEp)
    }
    val seekBarSkipMarkers = remember(durationMs, aniSkipResult) {
        UpNextPromptLogic.computeSeekBarMarkers(durationMs, aniSkipResult)
    }
    val aniSkipEndingInterval = aniSkipResult.ending
    val activeSkipInterval = remember(currentPositionMs, durationMs, aniSkipResult) {
        UpNextPromptLogic.findActiveSkipInterval(currentPositionMs, durationMs, aniSkipResult)
    }
    val upNextTrigger = remember(durationMs, aniSkipEndingInterval) {
        UpNextPromptLogic.resolveTrigger(durationMs, aniSkipEndingInterval)
    }
    val upNextDiagnostics = remember(
        currentPositionMs,
        durationMs,
        upNextTrigger,
        nextEpisode,
        upNextDismissedForEpisode,
        isAdvancingToNext
    ) {
        UpNextPromptLogic.buildDiagnostics(
            positionMs = currentPositionMs,
            durationMs = durationMs,
            trigger = upNextTrigger,
            nextEpisode = nextEpisode,
            dismissedForEpisode = upNextDismissedForEpisode,
            isTransitioning = isAdvancingToNext
        )
    }
    var audioTrackOptions by remember(stream.url) { mutableStateOf<List<OtakuAudioTrackOption>>(emptyList()) }
    var selectedAudioId by remember(stream.url) { mutableStateOf<String?>(null) }
    var autoAudioAppliedForStream by remember(stream.url) { mutableStateOf(false) }

    var showSettingsOverlay by remember { mutableStateOf(false) }
    var showSubtitleAppearance by remember { mutableStateOf(false) }
    val subtitleAppearance = state.playerPrefs.subtitleAppearance
    var currentRawCues by remember(stream.url) { mutableStateOf<List<Cue>>(emptyList()) }
    var videoAspectRatio by remember(stream.url) { mutableFloatStateOf(0f) }

    BackHandler(enabled = showSubtitleAppearance || showSettingsOverlay || showUpNextDrawer) {
        when {
            showSubtitleAppearance -> showSubtitleAppearance = false
            showSettingsOverlay -> showSettingsOverlay = false
            showUpNextDrawer -> showUpNextDrawer = false
        }
    }

    // Gesture visual state (ported from original Yipyip PlayerGestureController)
    var viewportWidthPx by remember { mutableFloatStateOf(1f) }
    var viewportHeightPx by remember { mutableFloatStateOf(1f) }
    var activeGesture by remember { mutableStateOf(OtakuGestureMode.IDLE) }
    var gestureFraction by remember { mutableFloatStateOf(0.5f) }
    // Continuous 0–200% normalized volume state (never persisted above 100% across new playback sessions).
    var activeVolumePercent by remember(stream.url) { mutableFloatStateOf(0f) }
    val volumeBoostProcessor = remember(stream.url) { VolumeBoostAudioProcessor() }
    val volumeBooster = remember(stream.url, volumeBoostProcessor) { OtakuVolumeBooster(volumeBoostProcessor) }
    val volumeBoostEnabled = state.playerPrefs.volumeBoostEnabled
    val latestBoostEnabled by rememberUpdatedState(volumeBoostEnabled)
    var preciseSeekTargetMs by remember { mutableLongStateOf(0L) }
    var preciseSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var doubleTapFeedback by remember { mutableStateOf<String?>(null) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var lastTapX by remember { mutableFloatStateOf(0f) }

    val latestActiveEpisodeId by rememberUpdatedState(episode?.id)
    val boundEpisodeId = remember(stream.url) { episode?.id }
    val readyReportedRef = remember(stream.url) { booleanArrayOf(false) }

    val exoPlayer = remember(stream.url, stream.headers, validSubtitles) {
        val isLocalUri = stream.url.startsWith("file://", ignoreCase = true) ||
            stream.url.startsWith("content://", ignoreCase = true)
        val isOfflineCachedAdaptive = !isLocalUri && stream.quality.endsWith("· Offline")
        val dataSourceFactory: androidx.media3.datasource.DataSource.Factory = when {
            isLocalUri -> androidx.media3.datasource.DefaultDataSource.Factory(context)
            isOfflineCachedAdaptive && offlineDataSourceFactoryProvider != null ->
                offlineDataSourceFactoryProvider(stream.headers)
            else -> OkHttpDataSource.Factory(okHttpClient).apply {
                if (stream.headers.isNotEmpty()) {
                    setDefaultRequestProperties(stream.headers)
                }
            }
        }
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val lowerPath = stream.url.lowercase().substringBefore('?')
        val mimeType = when (stream.streamType) {
            StreamType.HLS -> MimeTypes.APPLICATION_M3U8
            StreamType.DASH -> MimeTypes.APPLICATION_MPD
            StreamType.PROGRESSIVE -> when {
                lowerPath.endsWith(".webm") -> MimeTypes.VIDEO_WEBM
                lowerPath.endsWith(".mkv") -> MimeTypes.VIDEO_MATROSKA
                lowerPath.endsWith(".mp4") -> MimeTypes.VIDEO_MP4
                else -> null
            }
            StreamType.UNKNOWN -> null
        }

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(stream.url))
            .apply {
                if (mimeType != null) setMimeType(mimeType)
                if (validSubtitles.isNotEmpty()) {
                    setSubtitleConfigurations(
                        validSubtitles.map { sub ->
                            val subPath = sub.url.lowercase().substringBefore('?')
                            val subMime = when {
                                subPath.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                                subPath.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                                subPath.endsWith(".ass") || subPath.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                                else -> null
                            }
                            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                                .setLanguage(sub.language)
                                .setLabel(sub.language)
                                .apply { if (subMime != null) setMimeType(subMime) }
                                .build()
                        }
                    )
                }
            }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(volumeBoostProcessor))
                .build()
        }

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setMediaItem(mediaItemBuilder.build())
                setPlaybackSpeed(playbackSpeed)
                if (state.resumePositionMs > 0L) {
                    seekTo(state.resumePositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(playbackSpeed, exoPlayer) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Ensure audio offload is disabled while Volume Boost is enabled so decoded PCM
    // always passes through VolumeBoostAudioProcessor. Reset gain if disabled mid-session.
    LaunchedEffect(volumeBoostEnabled, exoPlayer) {
        val offloadMode = if (volumeBoostEnabled) {
            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
        } else {
            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
        }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setAudioOffloadPreferences(
                TrackSelectionParameters.AudioOffloadPreferences.Builder()
                    .setAudioOffloadMode(offloadMode)
                    .build()
            )
            .build()
        if (!volumeBoostEnabled) {
            if (activeVolumePercent > VolumeBoostLogic.NORMAL_MAX_PERCENT) {
                activeVolumePercent = VolumeBoostLogic.NORMAL_MAX_PERCENT
            }
            volumeBooster.reset()
        }
    }

    LaunchedEffect(selectedSubtitleUrl, exoPlayer) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (selectedSubtitleUrl == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val lang = validSubtitles.firstOrNull { it.url == selectedSubtitleUrl }?.language
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            if (!lang.isNullOrBlank()) {
                builder.setPreferredTextLanguage(lang)
            }
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    val lastWatchTickRef = remember(exoPlayer) { longArrayOf(0L) }
    val accumulatedWatchRef = remember(exoPlayer) { longArrayOf(0L) }
    val sessionWatchAccumulatedRef = remember(exoPlayer) { longArrayOf(0L) }
    val sessionLastWatchedReportedRef = remember(exoPlayer) { booleanArrayOf(false) }
    fun flushProgress(positionMs: Long, durationMs: Long, lastWatchedQualified: Boolean = false) {
        val delta = accumulatedWatchRef[0]
        accumulatedWatchRef[0] = 0L
        lastWatchTickRef[0] = 0L
        onSaveProgress(positionMs, durationMs, delta, lastWatchedQualified)
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                } else {
                    lastWatchTickRef[0] = System.currentTimeMillis()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    if (!readyReportedRef[0] && episode != null) {
                        readyReportedRef[0] = true
                        onPlaybackReady(episode, stream)
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    flushProgress(exoPlayer.duration.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
                    if (state.playerPrefs.autoPlayNext && hasNextEpisode) {
                        onSelectEpisode(upNextList[currentIndex + 1])
                    }
                } else if (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE) {
                    lastWatchTickRef[0] = 0L
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val options = mutableListOf<OtakuAudioTrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (tIdx in 0 until group.length) {
                            val format = group.getTrackFormat(tIdx)
                            val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }
                            val displayLang = lang?.let { normalizeSubtitleLanguage(it) }
                            val label = format.label?.takeIf { it.isNotBlank() }
                                ?: displayLang
                                ?: "Track ${options.size + 1}"
                            val channels = if (format.channelCount > 0) "${format.channelCount}ch" else null
                            options += OtakuAudioTrackOption(
                                id = "g${gIdx}_t$tIdx",
                                label = label,
                                subtitle = listOfNotNull(channels, format.codecs).joinToString(" · ").takeIf { it.isNotBlank() },
                                language = lang,
                                isDefault = group.isTrackSelected(tIdx)
                            )
                        }
                    }
                }
                audioTrackOptions = options
                if (!autoAudioAppliedForStream && options.isNotEmpty()) {
                    autoAudioAppliedForStream = true
                    val smartResult = SmartLanguageLogic.resolveBestAudioTrack(
                        tracks = options.map { AudioTrackCandidate(it.id, it.label, it.language, it.isDefault) },
                        preferredVersion = state.playerPrefs.preferredAnimeVersion
                    )
                    val chosenOption = options.firstOrNull { it.id == smartResult.trackId }
                    if (chosenOption != null) {
                        selectedAudioId = chosenOption.id
                        val chosenLang = chosenOption.language
                        if (smartResult.matchesPreference && !chosenLang.isNullOrBlank()) {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setPreferredAudioLanguage(chosenLang)
                                .build()
                        }
                    }
                } else if (selectedAudioId == null) {
                    selectedAudioId = options.firstOrNull { it.isDefault }?.id
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                currentRawCues = cueGroup.cues
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val par = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
                    videoAspectRatio = (videoSize.width.toFloat() * par) / videoSize.height.toFloat()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (onAttemptStreamFallback(stream, pos)) {
                    playerError = null
                    return
                }
                playerError = PlaybackErrorClassifier.classify(error)
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                volumeBooster.attachToSession(audioSessionId)
                volumeBooster.applyPercent(activeVolumePercent, latestBoostEnabled)
            }
        }
        exoPlayer.addListener(listener)
        volumeBooster.attachToSession(exoPlayer.audioSessionId)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            if (latestActiveEpisodeId == boundEpisodeId) {
                flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            volumeBooster.release()
            exoPlayer.release()
        }
    }

    LaunchedEffect(currentPositionMs, durationMs, upNextTrigger, nextEpisode?.id, upNextDismissedForEpisode, isAdvancingToNext, exoPlayer) {
        upNextPromptVisible = UpNextPromptLogic.shouldShowPrompt(
            positionMs = currentPositionMs,
            durationMs = durationMs,
            trigger = upNextTrigger,
            hasNextEpisode = nextEpisode != null,
            dismissedForEpisode = upNextDismissedForEpisode,
            currentlyVisible = upNextPromptVisible,
            isPlayingAd = exoPlayer.isPlayingAd,
            isTransitioning = isAdvancingToNext
        )
    }

    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            val nowMs = System.currentTimeMillis()
            val activelyPlaying = exoPlayer.isPlaying &&
                exoPlayer.playbackState == Player.STATE_READY &&
                !isBuffering &&
                !isSeeking &&
                activeGesture != OtakuGestureMode.PRECISE_SEEK
            if (activelyPlaying) {
                val delta = EpisodeCompletionLogic.computeValidWatchTimeDelta(
                    lastTickMs = lastWatchTickRef[0],
                    nowMs = nowMs,
                    isPlaying = true,
                    isBuffering = false,
                    isSeeking = false
                )
                accumulatedWatchRef[0] += delta
                sessionWatchAccumulatedRef[0] += delta
                lastWatchTickRef[0] = nowMs
                if (!sessionLastWatchedReportedRef[0] &&
                    sessionWatchAccumulatedRef[0] >= com.jeiziproductions.yipyip.otaku.core.library.ContinueWatchingLogic.LAST_WATCHED_ACTIVITY_THRESHOLD_MS
                ) {
                    sessionLastWatchedReportedRef[0] = true
                    flushProgress(
                        exoPlayer.currentPosition,
                        exoPlayer.duration.coerceAtLeast(0L),
                        lastWatchedQualified = true
                    )
                }
            } else {
                lastWatchTickRef[0] = 0L
            }

            if (!isSeeking && activeGesture != OtakuGestureMode.PRECISE_SEEK) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                // Re-enable manual Skip OP if user rewinds back near the beginning
                if (skipOpUsedForEpisode && currentPositionMs < 15_000L) {
                    skipOpUsedForEpisode = false
                }
            }
            tick++
            if (tick % 10 == 0 && activelyPlaying) {
                flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            delay(450L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, isLocked, showSettingsOverlay, showSubtitleAppearance, showUpNextDrawer) {
        if (controlsVisible && isPlaying && !isLocked && !showSettingsOverlay && !showSubtitleAppearance && !showUpNextDrawer) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapFeedback) {
        if (doubleTapFeedback != null) {
            delay(650L)
            doubleTapFeedback = null
        }
    }

    val latestLocked by rememberUpdatedState(isLocked)
    val latestOverlayOpen by rememberUpdatedState(showSettingsOverlay || showSubtitleAppearance || showUpNextDrawer)
    val latestDuration by rememberUpdatedState(durationMs)
    val touchSlopPx = remember(density) { with(density) { 12.dp.toPx() } }
    val edgeGuardPx = remember(density) { with(density) { 28.dp.toPx() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged {
                viewportWidthPx = it.width.toFloat().coerceAtLeast(1f)
                viewportHeightPx = it.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(exoPlayer, activity) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    val startY = down.position.y
                    // Avoid fighting Android edge back/home gestures
                    val nearEdge = startX < edgeGuardPx || startX > viewportWidthPx - edgeGuardPx
                    var mode = OtakuGestureMode.PENDING
                    var originBrightness = OtakuPlayerHardwareControls.readEffectiveBrightness(activity)
                    val (startVol, maxVol) = OtakuPlayerHardwareControls.readVolumeState(context)
                    var startNormalizedVol = VolumeBoostLogic.computeStartingNormalizedPercent(
                        hardwareVolumeStep = startVol,
                        maxHardwareStep = maxVol,
                        activeBoostPercent = activeVolumePercent,
                        boostEnabled = latestBoostEnabled,
                        boostAvailable = volumeBooster.isBoostAvailable
                    )
                    var originPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    var moved = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (mode == OtakuGestureMode.PRECISE_SEEK && latestDuration > 0L) {
                                exoPlayer.seekTo(preciseSeekTargetMs)
                                currentPositionMs = preciseSeekTargetMs
                            } else if (!moved && mode == OtakuGestureMode.PENDING) {
                                val now = System.currentTimeMillis()
                                if (!latestLocked &&
                                    (now - lastTapMs) <= DOUBLE_TAP_WINDOW_MS &&
                                    abs(startX - lastTapX) < viewportWidthPx * 0.4f
                                ) {
                                    // Double tap left = rewind 10s, right = forward 10s
                                    if (startX < viewportWidthPx * 0.5f) {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - SEEK_DELTA_MS).coerceAtLeast(0L))
                                        doubleTapFeedback = "-10s"
                                    } else {
                                        val target = exoPlayer.currentPosition + SEEK_DELTA_MS
                                        exoPlayer.seekTo(if (latestDuration > 0L) target.coerceAtMost(latestDuration) else target)
                                        doubleTapFeedback = "+10s"
                                    }
                                    lastTapMs = 0L
                                } else {
                                    controlsVisible = !controlsVisible
                                    lastTapMs = now
                                    lastTapX = startX
                                }
                            }
                            activeGesture = OtakuGestureMode.IDLE
                            break
                        }

                        if (latestLocked || latestOverlayOpen || nearEdge) continue

                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (mode == OtakuGestureMode.PENDING && (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx)) {
                            moved = true
                            mode = if (abs(dx) > abs(dy) * 1.25f) {
                                originPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                OtakuGestureMode.PRECISE_SEEK
                            } else if (startX < viewportWidthPx * 0.5f) {
                                originBrightness = OtakuPlayerHardwareControls.readEffectiveBrightness(activity)
                                OtakuGestureMode.VERTICAL_BRIGHTNESS
                            } else {
                                startNormalizedVol = VolumeBoostLogic.computeStartingNormalizedPercent(
                                    hardwareVolumeStep = startVol,
                                    maxHardwareStep = maxVol,
                                    activeBoostPercent = activeVolumePercent,
                                    boostEnabled = latestBoostEnabled,
                                    boostAvailable = volumeBooster.isBoostAvailable
                                )
                                OtakuGestureMode.VERTICAL_VOLUME
                            }
                            activeGesture = mode
                        }

                        when (mode) {
                            OtakuGestureMode.PRECISE_SEEK -> {
                                change.consume()
                                val target = OtakuPlayerHardwareControls.computePreciseSeekTarget(
                                    originPositionMs = originPosMs,
                                    durationMs = latestDuration,
                                    deltaXPx = dx,
                                    containerWidthPx = viewportWidthPx
                                )
                                preciseSeekTargetMs = target
                                preciseSeekDeltaMs = target - originPosMs
                                currentPositionMs = target
                            }
                            OtakuGestureMode.VERTICAL_BRIGHTNESS -> {
                                change.consume()
                                val deltaFraction = (-dy / (viewportHeightPx * 0.65f))
                                val next = (originBrightness + deltaFraction).coerceIn(
                                    OtakuPlayerHardwareControls.MIN_BRIGHTNESS,
                                    OtakuPlayerHardwareControls.MAX_BRIGHTNESS
                                )
                                gestureFraction = next
                                OtakuPlayerHardwareControls.applyWindowBrightness(activity, next)
                            }
                            OtakuGestureMode.VERTICAL_VOLUME -> {
                                change.consume()
                                volumeBooster.attachToSession(exoPlayer.audioSessionId)
                                val boostAvailable = volumeBooster.isBoostAvailable
                                val maxPct = VolumeBoostLogic.effectiveMaxPercent(latestBoostEnabled, boostAvailable)
                                val deltaPercent = (-dy / (viewportHeightPx * 0.65f)) * 100f
                                val nextPercent = VolumeBoostLogic.clampNormalizedPercent(
                                    percent = startNormalizedVol + deltaPercent,
                                    boostEnabled = latestBoostEnabled,
                                    boostAvailable = boostAvailable
                                )
                                activeVolumePercent = nextPercent
                                gestureFraction = (nextPercent / maxPct).coerceIn(0f, 1f)
                                OtakuPlayerHardwareControls.applyVolumeStep(
                                    context,
                                    VolumeBoostLogic.computeHardwareVolumeStep(nextPercent, maxVol),
                                    maxVol
                                )
                                volumeBooster.applyPercent(nextPercent, latestBoostEnabled)
                            }
                            else -> Unit
                        }
                    }
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    // Render subtitles through the single dedicated viewport-aware SubtitleView below
                    // so explicit cue line positioning is never overwritten by PlayerView's ComponentListener.
                    subtitleView?.visibility = View.GONE
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.subtitleView?.visibility = View.GONE
                view.resizeMode = if (isZoomFill) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Single viewport-aware native Media3 SubtitleView:
        // - In FIT mode with known videoAspectRatio, constrains to the actual video frame
        //   (excluding black letterbox bars).
        // - Transforms cues with explicit `line` coordinates so vertical position slider always works live.
        val transformedCues = remember(currentRawCues, subtitleAppearance) {
            SubtitleAppearanceHelper.transformCuesForPosition(currentRawCues, subtitleAppearance)
        }
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 16f / 9f
            val subModifier = if (!isZoomFill && videoAspectRatio > 0f) {
                if (videoAspectRatio > containerRatio) {
                    Modifier
                        .fillMaxWidth()
                        .height(maxWidth / videoAspectRatio)
                } else {
                    Modifier
                        .fillMaxHeight()
                        .width(maxHeight * videoAspectRatio)
                }
            } else {
                Modifier.fillMaxSize()
            }
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        SubtitleAppearanceHelper.applyToSubtitleView(
                            this,
                            subtitleAppearance,
                            useExplicitCuePosition = true
                        )
                        setCues(transformedCues)
                    }
                },
                update = { sv ->
                    SubtitleAppearanceHelper.applyToSubtitleView(
                        sv,
                        subtitleAppearance,
                        useExplicitCuePosition = true
                    )
                    sv.setCues(transformedCues)
                },
                modifier = subModifier
            )
        }

        // Buffering spinner with progressive slow-connection hint after 4 seconds
        LaunchedEffect(isBuffering, playerError) {
            if (isBuffering && playerError == null) {
                delay(4_000L)
                showExtendedBufferingHint = true
            } else {
                showExtendedBufferingHint = false
            }
        }
        if (isBuffering && playerError == null && activeGesture == OtakuGestureMode.IDLE) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = OtakuColors.Accent,
                    modifier = Modifier.size(42.dp),
                    strokeWidth = 3.dp
                )
                AnimatedVisibility(
                    visible = showExtendedBufferingHint,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            text = "Video is taking longer to load...",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Gesture Overlays (original Yipyip visual feedback)
        OtakuVerticalGestureIndicator(
            visible = activeGesture == OtakuGestureMode.VERTICAL_BRIGHTNESS,
            fraction = gestureFraction,
            isBrightness = true,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp)
        )
        OtakuVerticalGestureIndicator(
            visible = activeGesture == OtakuGestureMode.VERTICAL_VOLUME,
            fraction = VolumeBoostLogic.computeBaseWhiteFillFraction(
                normalizedPercent = activeVolumePercent,
                boostEnabled = volumeBoostEnabled,
                boostAvailable = volumeBooster.isBoostAvailable
            ),
            isBrightness = false,
            boostOverlayFraction = VolumeBoostLogic.computeBoostRedOverlayFraction(
                normalizedPercent = activeVolumePercent,
                boostEnabled = volumeBoostEnabled,
                boostAvailable = volumeBooster.isBoostAvailable
            ),
            labelOverride = VolumeBoostLogic.formatVolumeLabel(
                normalizedPercent = activeVolumePercent,
                boostEnabled = volumeBoostEnabled,
                boostAvailable = volumeBooster.isBoostAvailable
            ),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp)
        )
        OtakuPreciseSeekOverlay(
            visible = activeGesture == OtakuGestureMode.PRECISE_SEEK,
            targetPositionMs = preciseSeekTargetMs,
            deltaMs = preciseSeekDeltaMs,
            modifier = Modifier.align(Alignment.Center)
        )

        // Double-tap seek badge
        AnimatedVisibility(
            visible = doubleTapFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = CircleShape
            ) {
                Text(
                    text = doubleTapFeedback.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = OtakuColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Friendly Playback Error card with contextual recovery actions
        playerError?.let { err ->
            Surface(
                color = OtakuColors.SurfaceElevated.copy(alpha = 0.96f),
                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                border = BorderStroke(0.8.dp, OtakuColors.StatusError.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = OtakuMetrics.Space24)
            ) {
                Column(
                    modifier = Modifier.padding(OtakuMetrics.Space20),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    Text(err.title, style = MaterialTheme.typography.titleMedium, color = OtakuColors.TextPrimary)
                    Text(err.message, style = MaterialTheme.typography.bodySmall, color = OtakuColors.TextSecondary)
                    err.recoveryHint?.let { hint ->
                        Text(hint, style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextMuted)
                    }
                    if (showErrorDetails) {
                        Text(
                            text = listOfNotNull(err.technicalCode, err.technicalDetail).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                        OtakuTextButton(
                            onClick = {
                                playerError = null
                                onRetryEpisode()
                            },
                            label = "Retry",
                            color = OtakuColors.TextPrimary
                        )
                        if (err.recommendServerOrSource && state.resolvedStreams.size > 1) {
                            OtakuTextButton(
                                onClick = { showSettingsOverlay = true },
                                label = "Change Server",
                                color = OtakuColors.TextPrimary
                            )
                        }
                        if (err.recommendServerOrSource && state.animeSources.size > 1) {
                            OtakuTextButton(
                                onClick = { showPlayerSourceSheet = true },
                                label = "Change Source",
                                color = OtakuColors.TextPrimary
                            )
                        }
                        OtakuTextButton(
                            onClick = { showErrorDetails = !showErrorDetails },
                            label = if (showErrorDetails) "Hide" else "Details",
                            color = OtakuColors.TextMuted
                        )
                        OtakuTextButton(
                            onClick = onBack,
                            label = "Back",
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Main Yipyip-style controls overlay with visible full-player dimming scrim + edge gradients
        // Layer order: PlayerView (bottom) -> Dimming scrim & edge gradients -> Controls -> Overlays
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
            ) {
                // Top edge gradient matching original Yipyip PlayerScreen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscape) 110.dp else 72.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = if (isLandscape) 0.78f else 0.62f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Bottom edge gradient matching original Yipyip PlayerScreen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscape) 170.dp else 110.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = if (isLandscape) 0.88f else 0.76f)
                                )
                            )
                        )
                )
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                        onBack()
                    }) {
                        Icon(
                            imageVector = OtakuIcons.Back,
                            contentDescription = "Back",
                            tint = OtakuColors.TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = episode?.name ?: "Episode",
                            style = MaterialTheme.typography.titleSmall,
                            color = OtakuColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        anime?.let {
                            Text(
                                text = it.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Original Yipyip-style top right actions: Fit, Settings
                    IconButton(onClick = { isZoomFill = !isZoomFill }) {
                        Icon(
                            imageVector = OtakuIcons.AspectRatio,
                            contentDescription = if (isZoomFill) "Fit" else "Fill",
                            tint = if (isZoomFill) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                            modifier = Modifier.size(OtakuMetrics.IconAction)
                        )
                    }
                    IconButton(onClick = {
                        controlsVisible = false
                        showSettingsOverlay = true
                    }) {
                        Icon(
                            imageVector = OtakuIcons.Settings,
                            contentDescription = "Playback settings",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Episode List edge chevron (swappable with Lock/Unlock via Swap Side Buttons preference)
                val swapSides = state.playerPrefs.swapSideButtons
                if (upNextList.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(if (swapSides) Alignment.CenterStart else Alignment.CenterEnd)
                            .displayCutoutPadding()
                            .padding(
                                start = if (swapSides) 12.dp else 0.dp,
                                end = if (swapSides) 0.dp else 6.dp
                            )
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.22f))
                            .clickable {
                                controlsVisible = false
                                showUpNextDrawer = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = OtakuIcons.ChevronLeft,
                            contentDescription = "Episode List",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Center Playback Controls matching original Yipyip PlayerScreen:
                // [ Rewind 10s ] [ Play/Pause ] [ Forward 10s ] with 38dp spacing
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - SEEK_DELTA_MS).coerceAtLeast(0L))
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_replay_10),
                            contentDescription = "Rewind 10 seconds",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier.size(68.dp)
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.88f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.88f))
                            },
                            label = "otaku_play_pause_icon"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) OtakuIcons.Pause else OtakuIcons.Play,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val target = exoPlayer.currentPosition + SEEK_DELTA_MS
                            exoPlayer.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_forward_10),
                            contentDescription = "Forward 10 seconds",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // Bottom Controls (Yipyip CinematicSeekBar + compact action strip)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    OtakuCinematicSeekBar(
                        positionMs = currentPositionMs,
                        bufferedPositionMs = bufferedPositionMs,
                        durationMs = durationMs,
                        enabled = durationMs > 0L,
                        skipMarkers = seekBarSkipMarkers,
                        onScrubStart = { isSeeking = true },
                        onScrubChange = { ms -> currentPositionMs = ms },
                        onScrubEnd = { ms ->
                            exoPlayer.seekTo(ms)
                            currentPositionMs = ms
                            isSeeking = false
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDurationMs(currentPositionMs)} / ${formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = OtakuColors.TextPrimary
                        )
                        val showSkipOp = !skipOpUsedForEpisode &&
                            currentPositionMs < SKIP_OP_WINDOW_MS &&
                            (durationMs <= 0L || currentPositionMs + 10_000L < durationMs)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    controlsVisible = false
                                    showSettingsOverlay = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${stream.quality.ifBlank { "Auto" }} · ${playbackSpeed}x",
                                    color = OtakuColors.TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (showSkipOp && activeSkipInterval?.isOpening != true && aniSkipResult.opening == null) {
                                Surface(
                                    color = OtakuColors.Surface.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.8.dp, OtakuColors.BorderStrong)
                                ) {
                                    TextButton(
                                        onClick = {
                                            val target = exoPlayer.currentPosition + SKIP_OP_FALLBACK_MS
                                            val clamped = if (durationMs > 0L) target.coerceAtMost(durationMs) else target
                                            exoPlayer.seekTo(clamped)
                                            currentPositionMs = clamped
                                            skipOpUsedForEpisode = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Skip 95s (Manual)",
                                            color = OtakuColors.TextPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { isLandscape = !isLandscape }) {
                                Icon(
                                    imageVector = if (isLandscape) OtakuIcons.FullscreenExit else OtakuIcons.Fullscreen,
                                    contentDescription = "Toggle fullscreen orientation",
                                    tint = OtakuColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Single shared Lock/Unlock button pinned to left-center (or right-center when swapped)
        val swapSideButtons = state.playerPrefs.swapSideButtons
        if (controlsVisible && !showSettingsOverlay && !showSubtitleAppearance && !showUpNextDrawer) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = CircleShape,
                modifier = Modifier
                    .align(if (swapSideButtons) Alignment.CenterEnd else Alignment.CenterStart)
                    .displayCutoutPadding()
                    .padding(
                        start = if (swapSideButtons) 0.dp else 18.dp,
                        end = if (swapSideButtons) 18.dp else 0.dp
                    )
            ) {
                IconButton(onClick = { isLocked = !isLocked }) {
                    Icon(
                        imageVector = if (isLocked) OtakuIcons.Lock else OtakuIcons.LockOpen,
                        contentDescription = if (isLocked) "Unlock gestures" else "Lock gestures",
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Controls-independent contextual overlay layer for AniSkip OP/ED and Up Next.
        // Coordinates shared corners into a vertical stack so buttons never overlap.
        val reducedMotionForActions = rememberReducedMotionEnabled()
        val overlaysClear = !isLocked &&
            !showSettingsOverlay &&
            !showSubtitleAppearance &&
            !showUpNextDrawer
        val activeSkipKey = activeSkipInterval?.let { "${it.skipType}:${it.startTimeSec.toLong()}" }
        val showContextualSkip = overlaysClear &&
            activeSkipInterval != null &&
            activeSkipKey != dismissedSkipKey
        val showFloatingUpNext = overlaysClear &&
            nextEpisode != null &&
            upNextPromptVisible
        val skipCorner = state.playerPrefs.skipButtonPosition
        val upNextCorner = state.playerPrefs.upNextPosition

        PlayerOverlayCorner.entries.forEach { corner ->
            val cornerHasSkip = showContextualSkip && skipCorner == corner
            val cornerHasUpNext = showFloatingUpNext && upNextCorner == corner
            if (cornerHasSkip || cornerHasUpNext) {
                val align = when (corner) {
                    PlayerOverlayCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
                    PlayerOverlayCorner.BOTTOM_LEFT -> Alignment.BottomStart
                    PlayerOverlayCorner.TOP_RIGHT -> Alignment.TopEnd
                    PlayerOverlayCorner.TOP_LEFT -> Alignment.TopStart
                }
                val isTop = corner == PlayerOverlayCorner.TOP_LEFT || corner == PlayerOverlayCorner.TOP_RIGHT
                val isEnd = corner == PlayerOverlayCorner.TOP_RIGHT || corner == PlayerOverlayCorner.BOTTOM_RIGHT
                val verticalPad = when {
                    isTop && controlsVisible -> 72.dp
                    isTop -> 24.dp
                    controlsVisible -> 108.dp
                    else -> 24.dp
                }
                Column(
                    modifier = Modifier
                        .align(align)
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                        .padding(
                            start = if (!isEnd) 16.dp else 0.dp,
                            end = if (isEnd) 16.dp else 0.dp,
                            top = if (isTop) verticalPad else 0.dp,
                            bottom = if (!isTop) verticalPad else 0.dp
                        ),
                    horizontalAlignment = if (isEnd) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = cornerHasSkip,
                        enter = if (reducedMotionForActions) fadeIn(tween(0)) else fadeIn(tween(OtakuMotion.FastMs)),
                        exit = if (reducedMotionForActions) fadeOut(tween(0)) else fadeOut(tween(OtakuMotion.FastMs))
                    ) {
                        activeSkipInterval?.let { interval ->
                            Surface(
                                color = OtakuColors.SelectedControl,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        val endMs = (interval.endTimeSec * 1000.0).toLong()
                                        val clamped = if (durationMs > 0L) endMs.coerceIn(0L, durationMs) else endMs.coerceAtLeast(0L)
                                        exoPlayer.seekTo(clamped)
                                        currentPositionMs = clamped
                                        dismissedSkipKey = activeSkipKey
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (interval.isOpening) "Skip Opening" else "Skip Ending",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.SelectedControlText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = OtakuIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = OtakuColors.SelectedControlText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = cornerHasUpNext,
                        enter = if (reducedMotionForActions) fadeIn(tween(0)) else fadeIn(tween(OtakuMotion.FastMs)) + slideInVertically(tween(OtakuMotion.FastMs)) { it / 3 },
                        exit = if (reducedMotionForActions) fadeOut(tween(0)) else fadeOut(tween(OtakuMotion.FastMs))
                    ) {
                        nextEpisode?.let { targetNext ->
                            UpNextPromptCard(
                                nextEpisodeLabel = UpNextPromptLogic.formatNextEpisodeLabel(targetNext),
                                isAdvancing = isAdvancingToNext,
                                onPlayNext = {
                                    if (isAdvancingToNext) return@UpNextPromptCard
                                    isAdvancingToNext = true
                                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                                    flushProgress(pos, dur)
                                    onSelectEpisode(targetNext)
                                },
                                onDismiss = {
                                    upNextDismissedForEpisode = true
                                    upNextPromptVisible = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Original Yipyip full-page Playback settings overlay (Quality, Audio, Subtitles, Speed)
        val scope = rememberCoroutineScope()
        val activeSubTrack = validSubtitles.firstOrNull { it.url == selectedSubtitleUrl }
        val activeSubLang = activeSubTrack?.language.orEmpty()
        val activeOffsetKey = if (episode != null && activeSubLang.isNotBlank()) {
            "${episode.id}|${activeSubLang.trim().lowercase()}"
        } else ""
        val activeSubtitleOffsetMs = if (activeOffsetKey.isNotEmpty()) {
            state.subtitleOffsets[activeOffsetKey] ?: 0L
        } else 0L

        OtakuPlaybackSettingsOverlay(
            visible = showSettingsOverlay,
            isFullscreen = isLandscape,
            resolvedStreams = state.resolvedStreams,
            currentStream = stream,
            preferredQuality = animePrefs.preferredQuality ?: state.playerPrefs.preferredQuality,
            preferredServerHost = animePrefs.preferredServerHost ?: state.playerPrefs.preferredServerHost,
            audioTracks = audioTrackOptions,
            selectedAudioId = selectedAudioId,
            subtitles = validSubtitles,
            selectedSubtitleUrl = selectedSubtitleUrl,
            currentSpeed = playbackSpeed,
            currentSubtitleOffsetMs = activeSubtitleOffsetMs,
            aniSkipResult = aniSkipResult,
            onRetryAniSkip = { aniSkipRetryNonce += 1 },
            upNextDiagnostics = upNextDiagnostics,
            onApply = { newStream, newAudioId, audioChanged, newSubUrl, subChanged, newSpeed, newSubtitleOffsetMs ->
                if (newSpeed != null) {
                    playbackSpeed = newSpeed
                }
                if (subChanged) {
                    selectedSubtitleUrl = newSubUrl
                    val subLang = validSubtitles.firstOrNull { it.url == newSubUrl }?.language
                    onSaveSubtitlePref(subLang, newSubUrl != null)
                }
                if (audioChanged && newAudioId != null) {
                    selectedAudioId = newAudioId
                    val lang = audioTrackOptions.firstOrNull { it.id == newAudioId }?.language
                    if (!lang.isNullOrBlank()) {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setPreferredAudioLanguage(lang)
                            .build()
                    }
                }
                if (newSubtitleOffsetMs != null && newStream == null) {
                    val targetSub = validSubtitles.firstOrNull { it.url == (if (subChanged) newSubUrl else selectedSubtitleUrl) }
                    if (episode != null && targetSub != null && SubtitleSyncHelper.isOffsetSupported(targetSub)) {
                        scope.launch {
                            val shiftedUri = SubtitleSyncHelper.buildOffsetSubtitleUri(
                                context = context,
                                okHttpClient = okHttpClient,
                                track = targetSub,
                                headers = stream.headers,
                                offsetMs = newSubtitleOffsetMs
                            )
                            if (shiftedUri != null) {
                                val currentItem = exoPlayer.currentMediaItem ?: return@launch
                                val resumePos = exoPlayer.currentPosition
                                val wasPlaying = exoPlayer.isPlaying
                                val updatedConfigs = validSubtitles.map { sub ->
                                    val subPath = sub.url.lowercase().substringBefore('?')
                                    val subMime = when {
                                        subPath.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                                        subPath.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                                        subPath.endsWith(".ass") || subPath.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                                        else -> null
                                    }
                                    val uri = if (sub.url == targetSub.url) shiftedUri else Uri.parse(sub.url)
                                    MediaItem.SubtitleConfiguration.Builder(uri)
                                        .setLanguage(sub.language)
                                        .setLabel(sub.language)
                                        .apply { if (subMime != null) setMimeType(subMime) }
                                        .build()
                                }
                                val rebuilt = currentItem.buildUpon()
                                    .setSubtitleConfigurations(updatedConfigs)
                                    .build()
                                exoPlayer.replaceMediaItem(0, rebuilt)
                                if (resumePos > 0L) exoPlayer.seekTo(resumePos)
                                exoPlayer.setPlaybackSpeed(playbackSpeed)
                                exoPlayer.playWhenReady = wasPlaying
                                onSaveSubtitleOffset(episode.id, targetSub.language, newSubtitleOffsetMs)
                            }
                        }
                    }
                }
                if (newStream != null) {
                    onSaveQualityPref(newStream)
                    onSwitchStream(newStream, exoPlayer.currentPosition)
                }
            },
            onOpenSubtitleAppearance = { showSubtitleAppearance = true },
            onDismiss = {
                showSubtitleAppearance = false
                showSettingsOverlay = false
            }
        )

        SubtitleAppearanceOverlay(
            visible = showSubtitleAppearance,
            prefs = subtitleAppearance,
            onUpdatePrefs = onUpdateSubtitleAppearance,
            onBack = { showSubtitleAppearance = false }
        )

        // Original Yipyip right-side Up Next drawer (filtered to active Sub/Dub variant)
        OtakuUpNextDrawer(
            visible = showUpNextDrawer,
            isFullscreen = isLandscape,
            animeTitle = anime?.title.orEmpty(),
            activeVariantLabel = activeVariantLabel,
            episodes = upNextList,
            currentEpisodeId = episode?.id,
            loadingEpisodeId = state.loadingEpisode?.id,
            episodeStatuses = episodeStatuses,
            progressByEpisodeId = progressByEpisodeId,
            onSelectEpisode = { target ->
                flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                exoPlayer.pause()
                onSelectEpisode(target)
            },
            onDismiss = { showUpNextDrawer = false }
        )

        if (showPlayerSourceSheet) {
            PlayerSourceSelectorSheet(
                sources = state.animeSources,
                currentSourceId = anime?.sourceId,
                onSelectSource = { src ->
                    showPlayerSourceSheet = false
                    flushProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    exoPlayer.pause()
                    onSwitchSource(src)
                },
                onDismiss = { showPlayerSourceSheet = false }
            )
        }
    }
}

@Composable
private fun PlayerSourceSelectorSheet(
    sources: List<SourceDescriptor>,
    currentSourceId: String?,
    onSelectSource: (SourceDescriptor) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(OtakuMetrics.Space16),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Change Source",
                    style = MaterialTheme.typography.titleMedium,
                    color = OtakuColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (sources.isEmpty()) {
                    Text(
                        text = "No active streaming sources available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(220.dp)
                    ) {
                        items(sources, key = { it.id }) { src ->
                            val isCurrent = src.id == currentSourceId
                            Surface(
                                color = if (isCurrent) OtakuColors.SurfaceHighlight else OtakuColors.Surface,
                                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                border = BorderStroke(
                                    if (isCurrent) 1.dp else 0.7.dp,
                                    if (isCurrent) OtakuColors.SelectedControl else OtakuColors.Border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSource(src) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = src.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isCurrent) {
                                        OtakuBadge(
                                            label = "Current",
                                            color = OtakuColors.SelectedControlText,
                                            background = OtakuColors.SelectedControl
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuTextButton(
                        onClick = onDismiss,
                        label = "Cancel",
                        color = OtakuColors.TextSecondary
                    )
                }
            }
        }
    }
}

private fun normalizeSubtitleLanguage(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.equals("und", ignoreCase = true)) return "Unknown"
    val parsed = runCatching {
        java.util.Locale.forLanguageTag(trimmed.replace('_', '-')).displayLanguage
    }.getOrNull()
    return parsed?.takeIf { it.isNotBlank() && !it.equals(trimmed, ignoreCase = true) }
        ?.replaceFirstChar { it.uppercase() }
        ?: trimmed
}

/**
 * Compact monochrome AMOLED floating prompt shown near the end of an episode
 * (using validated AniSkip ED timestamps when available, otherwise duration fallback).
 */
@Composable
private fun UpNextPromptCard(
    nextEpisodeLabel: String,
    isAdvancing: Boolean,
    onPlayNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated.copy(alpha = 0.94f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
        modifier = modifier.widthIn(min = 210.dp, max = 280.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "UP NEXT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1
                )
                Text(
                    text = nextEpisodeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = OtakuColors.SelectedControl,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable(enabled = !isAdvancing, onClick = onPlayNext)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAdvancing) "Loading..." else "Play Next",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.SelectedControlText,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!isAdvancing) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = OtakuIcons.ChevronRight,
                                contentDescription = null,
                                tint = OtakuColors.SelectedControlText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = OtakuColors.Surface,
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, OtakuColors.Border),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = OtakuIcons.Close,
                            contentDescription = "Dismiss Up Next",
                            tint = OtakuColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
