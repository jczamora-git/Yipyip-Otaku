package com.jeiziproductions.yipyip.otaku.player

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import okhttp3.OkHttpClient

/**
 * Minimal diagnostic Media3 player using OkHttpDataSource (same architecture pattern as Yipyip Drama).
 * No advanced player controls or overlays are included in Phase 1.
 */
@OptIn(UnstableApi::class)
@Composable
fun MinimalMedia3Player(
    candidate: StreamCandidate,
    okHttpClient: OkHttpClient,
    onPlaybackStateChange: (status: String, error: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var statusText by remember(candidate.url) { mutableStateOf("Preparing...") }
    var errorText by remember(candidate.url) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(candidate.url, candidate.headers, candidate.subtitles) {
        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient).apply {
            if (candidate.headers.isNotEmpty()) {
                setDefaultRequestProperties(candidate.headers)
            }
        }
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val lowerPath = candidate.url.lowercase().substringBefore('?')
        val mimeType = when (candidate.streamType) {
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
            .setUri(Uri.parse(candidate.url))
            .apply {
                if (mimeType != null) setMimeType(mimeType)
                if (candidate.subtitles.isNotEmpty()) {
                    setSubtitleConfigurations(
                        candidate.subtitles.map { sub ->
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

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setMediaItem(mediaItemBuilder.build())
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val label = when (playbackState) {
                    Player.STATE_IDLE -> "IDLE"
                    Player.STATE_BUFFERING -> "BUFFERING"
                    Player.STATE_READY -> "READY"
                    Player.STATE_ENDED -> "ENDED"
                    else -> "UNKNOWN"
                }
                statusText = label
                errorText = null
                onPlaybackStateChange(label, null)
            }

            override fun onPlayerError(error: PlaybackException) {
                val message = "${error.errorCodeName}: ${error.message ?: "Playback error"}"
                statusText = "ERROR"
                errorText = message
                onPlaybackStateChange("ERROR", message)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )
        Text(
            text = "Media3 status: $statusText",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp)
        )
        errorText?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
