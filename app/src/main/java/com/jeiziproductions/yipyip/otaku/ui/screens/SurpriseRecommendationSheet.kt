package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationItem
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Compact monochrome bottom sheet shown occasionally on idle Home.
 * Dismiss / Maybe Later is strictly neutral (never negative feedback).
 */
@Composable
fun SurpriseRecommendationSheet(
    item: RecommendationItem,
    onOpenAnime: (AniListMedia) -> Unit,
    onInterested: (AniListMedia) -> Unit,
    onNotForMe: (AniListMedia) -> Unit,
    onDismissNeutral: () -> Unit
) {
    val media = item.media
    OtakuAdaptiveModal(
        title = "A pick for you",
        subtitle = item.reason,
        onDismiss = onDismissNeutral,
        footer = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(
                        onClick = { onNotForMe(media) },
                        compact = true
                    ) {
                        Text("Not for me", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = { onInterested(media) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Interested", maxLines = 1, softWrap = false)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    OtakuTextButton(
                        onClick = onDismissNeutral,
                        label = "Maybe Later",
                        color = OtakuColors.TextSecondary
                    )
                }
            }
        }
    ) {
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8)
                .clickable { onOpenAnime(media) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OtakuColors.Surface,
                    modifier = Modifier
                        .width(74.dp)
                        .aspectRatio(2f / 3f)
                ) {
                    if (!media.coverImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.coverImageUrl,
                            contentDescription = media.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = media.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        media.scoreOutOfTen?.let {
                            OtakuBadge(label = "★ ${"%.1f".format(it)}", color = OtakuColors.TextPrimary)
                        }
                        media.format?.let { OtakuBadge(label = it) }
                        media.seasonYear?.let { OtakuBadge(label = it.toString()) }
                    }
                    if (media.genres.isNotEmpty()) {
                        Text(
                            text = media.genres.take(3).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
