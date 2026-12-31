package com.jeiziproductions.yipyip.otaku.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.core.settings.HelpCenterCatalog
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingAction
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingFilter
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingIcon
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private const val GITHUB_REPO_URL = "https://github.com/jczamora-git/Yipyip-Otaku"
private const val DEV_UNLOCK_TAPS = 7

enum class HelpTopic(val title: String, val subtitle: String) {
    GETTING_STARTED("Getting Started", "How Yipyip Otaku works"),
    PLAYER_GESTURES("Player Gestures", "Controls and touch shortcuts"),
    EXTENSION_SETUP("Extension Setup Guide", "Install, approve, and load sources"),
    TROUBLESHOOTING("Troubleshooting", "Common issues and recovery"),
    SHARE_CARDS("Share Cards", "Create and share your anime picks")
}

private data class LicenseEntry(
    val name: String,
    val artifact: String,
    val license: String,
    val purpose: String
)

private val OPEN_SOURCE_LICENSES = listOf(
    LicenseEntry(
        name = "CloudStream Library",
        artifact = "com.github.recloudstream.cloudstream:library-android:4.9.1",
        license = "GPL-3.0",
        purpose = "Host plugin ABI (MainAPI, BasePlugin, APIHolder, ExtractorLink)"
    ),
    LicenseEntry(
        name = "CloudStream Plugin Base",
        artifact = "Adapted UI-free Plugin superclass",
        license = "GPL-3.0",
        purpose = "Required superclass for compatible .cs3 plugins"
    ),
    LicenseEntry(
        name = "NiceHttp",
        artifact = "com.github.Blatzar:NiceHttp:0.4.18",
        license = "Apache 2.0",
        purpose = "HTTP client wrapper for extensions"
    ),
    LicenseEntry(
        name = "jsoup",
        artifact = "org.jsoup:jsoup:1.22.1",
        license = "MIT",
        purpose = "HTML parsing used by extensions"
    ),
    LicenseEntry(
        name = "Gson",
        artifact = "com.google.code.gson:gson:2.11.0",
        license = "Apache 2.0",
        purpose = "JSON parsing compatibility for extensions"
    ),
    LicenseEntry(
        name = "Jackson Kotlin / Databind",
        artifact = "com.fasterxml.jackson.module:2.13.1",
        license = "Apache 2.0",
        purpose = "JSON serialization used by extensions"
    ),
    LicenseEntry(
        name = "Rhino",
        artifact = "org.mozilla:rhino:1.8.1",
        license = "MPL-2.0",
        purpose = "JavaScript engine dependency"
    ),
    LicenseEntry(
        name = "cryptography-kotlin",
        artifact = "dev.whyoleg.cryptography:*:0.6.0",
        license = "Apache 2.0",
        purpose = "Cryptography provider dependency"
    ),
    LicenseEntry(
        name = "kotlin-reflect",
        artifact = "org.jetbrains.kotlin:kotlin-reflect:2.4.21",
        license = "Apache 2.0",
        purpose = "Kotlin reflection runtime"
    ),
    LicenseEntry(
        name = "AndroidX, OkHttp, Media3 & Coil",
        artifact = "Compose, Media3 1.7.1, OkHttp 4.12.0, Coil 3.3.0",
        license = "Apache 2.0",
        purpose = "UI, playback, networking, image loading, coroutines"
    )
)

/**
 * Polished AMOLED monochrome About page with centered Yipyip Otaku branding,
 * BuildConfig version pill with 7-tap hidden Developer Mode unlock, GitHub link,
 * open-source licenses link, and third-party service attribution.
 */
/**
 * Pure About Yipyip Otaku destination (kept separate from Help & Guides).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutOtakuScreen(
    developerModeEnabled: Boolean,
    onEnableDeveloperMode: () -> Unit,
    onBack: () -> Unit,
    onOpenHelp: (HelpTopic) -> Unit = {},
    onShowOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    var versionTaps by remember { mutableIntStateOf(0) }
    var showLicensesSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "About Yipyip Otaku",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space16
            ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space20),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Friendly Hero Introduction
            item(key = "hero_intro") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = OtakuMetrics.Space8, bottom = OtakuMetrics.Space4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                        contentDescription = "Yipyip Otaku logo",
                        modifier = Modifier.size(72.dp)
                    )
                    Text(
                        text = "WELCOME TO YIPYIP OTAKU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = OtakuColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Hi, anime lovers!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = OtakuColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Your anime world. Your way.",
                            style = MaterialTheme.typography.titleSmall,
                            color = OtakuColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = "Yipyip Otaku is a free, local-first anime companion made for people who love discovering new stories, organizing their favorites, and watching anime their way.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = OtakuColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Text(
                        text = "Build your own anime space, keep track of what you love, and pick up right where you left off.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = OtakuColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.6.dp, OtakuColors.Border.copy(alpha = 0.8f)),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "No mandatory account. No app subscription. Just your anime space.",
                            style = MaterialTheme.typography.labelMedium,
                            color = OtakuColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // 2. Feature Showcase Bento Grid
            item(key = "feature_showcase") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Everything you love, in one place.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutFeatureBentoCard(
                            icon = OtakuIcons.Compass,
                            title = "Discover Anime",
                            description = "Explore trending titles, seasonal favorites, recently aired episodes, and new recommendations.",
                            motif = AboutCardMotif.RINGS,
                            modifier = Modifier.weight(1f)
                        )
                        AboutFeatureBentoCard(
                            icon = OtakuIcons.LibraryShelf,
                            title = "Your Anime Library",
                            description = "Keep your watchlist, favorites, pinned anime, and custom collections organized your way.",
                            motif = AboutCardMotif.STACK,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutFeatureBentoCard(
                            icon = OtakuIcons.Play,
                            title = "Watch Your Way",
                            description = "Continue where you left off with your preferred streaming sources and playback settings.",
                            motif = AboutCardMotif.ARCS,
                            modifier = Modifier.weight(1f)
                        )
                        AboutFeatureBentoCard(
                            icon = OtakuIcons.DataStats,
                            title = "Your Data, Your Space",
                            description = "Keep your viewing progress, activity, and preferences with a local-first experience.",
                            motif = AboutCardMotif.BARS,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Personal Collection Editorial Card
            item(key = "personal_collection") {
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.6.dp, OtakuColors.Border.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                            contentDescription = null,
                            tint = OtakuColors.TextPrimary.copy(alpha = 0.055f),
                            modifier = Modifier
                                .size(116.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 18.dp, y = 20.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "A library that's yours.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = "From your first favorite to your latest obsession, keep every anime you love together.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = OtakuColors.TextSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Watchlist",
                                    "Favorites",
                                    "Pinned Anime",
                                    "Custom Collections",
                                    "Continue Watching"
                                ).forEach { label ->
                                    Surface(
                                        color = OtakuColors.SurfaceElevated,
                                        shape = CircleShape,
                                        border = BorderStroke(0.5.dp, OtakuColors.Border)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Developer Signature
            item(key = "developer_story") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Made with love.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "A little passion project, built to make anime discovery and watching feel more personal.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = OtakuColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Heart,
                            contentDescription = null,
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Made with love by Jeizi Productions.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = OtakuColors.TextPrimary
                        )
                    }
                }
            }

            // 5. Application Information (Preserved Technical Details + 7-tap Developer Mode)
            item(key = "info_card") {
                AboutGroupCard(title = "APPLICATION INFORMATION") {
                    AboutRow(
                        label = "Version",
                        value = "v${BuildConfig.VERSION_NAME}",
                        onClick = {
                            if (developerModeEnabled) {
                                Toast.makeText(
                                    context,
                                    "Developer mode is already enabled",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val next = versionTaps + 1
                                if (next >= DEV_UNLOCK_TAPS) {
                                    versionTaps = 0
                                    onEnableDeveloperMode()
                                    Toast.makeText(
                                        context,
                                        "Developer mode enabled",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    versionTaps = next
                                }
                            }
                        }
                    )
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                    )
                    AboutRow(
                        label = "Developer",
                        value = "Jeizi Productions"
                    )
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                    )
                    AboutRow(
                        label = "Application ID",
                        value = BuildConfig.APPLICATION_ID
                    )
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                    )
                    AboutRow(
                        label = "GitHub",
                        value = "jczamora-git/Yipyip-Otaku",
                        showChevron = true,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
                                )
                            }
                        }
                    )
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                    )
                    AboutRow(
                        label = "Open-Source Licenses",
                        value = "View notices",
                        showChevron = true,
                        onClick = { showLicensesSheet = true }
                    )
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                    )
                    AboutRow(
                        label = "Application License",
                        value = "GPL-3.0"
                    )
                }
            }

            // 6. Third-Party Services Disclaimer & Attribution
            item(key = "third_party") {
                AboutGroupCard(title = "THIRD-PARTY SERVICES") {
                    Column(
                        modifier = Modifier.padding(OtakuMetrics.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Anime discovery metadata is supplied by AniList's public API. Streaming sources are provided solely by independent third-party extensions that you choose to install and approve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                        Text(
                            text = "Yipyip Otaku does not host anime video content and does not guarantee free availability of every title. It is an independent project and is not affiliated with, endorsed by, or partnered with AniList, CloudStream, or any extension provider.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
        }
    }

    if (showLicensesSheet) {
        OpenSourceLicensesSheet(onDismiss = { showLicensesSheet = false })
    }
}

private enum class AboutCardMotif { RINGS, STACK, ARCS, BARS }

@Composable
private fun AboutFeatureBentoCard(
    icon: ImageVector,
    title: String,
    description: String,
    motif: AboutCardMotif,
    modifier: Modifier = Modifier
) {
    val motifColor = OtakuColors.TextPrimary.copy(alpha = 0.055f)
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border.copy(alpha = 0.8f)),
        modifier = modifier.heightIn(min = 148.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                when (motif) {
                    AboutCardMotif.RINGS -> {
                        val center = Offset(size.width * 0.92f, size.height * 0.14f)
                        drawCircle(motifColor, radius = 34.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
                        drawCircle(motifColor, radius = 56.dp.toPx(), center = center, style = Stroke(1.2.dp.toPx()))
                    }
                    AboutCardMotif.STACK -> {
                        val x = size.width - 54.dp.toPx()
                        val y = size.height - 46.dp.toPx()
                        repeat(3) { idx ->
                            val offset = idx * 8.dp.toPx()
                            drawRoundRect(
                                color = motifColor,
                                topLeft = Offset(x + offset, y - offset),
                                size = Size(34.dp.toPx(), 42.dp.toPx()),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = Stroke(1.3.dp.toPx())
                            )
                        }
                    }
                    AboutCardMotif.ARCS -> {
                        val center = Offset(size.width * 0.88f, size.height * 0.86f)
                        drawCircle(motifColor, radius = 26.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
                        drawCircle(motifColor, radius = 48.dp.toPx(), center = center, style = Stroke(1.2.dp.toPx()))
                    }
                    AboutCardMotif.BARS -> {
                        val barW = 8.dp.toPx()
                        val gap = 6.dp.toPx()
                        val heights = listOf(18.dp, 30.dp, 24.dp, 40.dp)
                        val startX = size.width - (heights.size * (barW + gap)) - 8.dp.toPx()
                        heights.forEachIndexed { idx, h ->
                            val bh = h.toPx()
                            drawRoundRect(
                                color = motifColor,
                                topLeft = Offset(startX + idx * (barW + gap), size.height - bh - 10.dp.toPx()),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OtakuColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = OtakuColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Monochrome rounded modal bottom sheet presenting third-party library notices
 * and GPL-3.0 distribution compliance information.
 */
@Composable
fun OpenSourceLicensesSheet(
    onDismiss: () -> Unit
) {
    OtakuAdaptiveModal(
        title = "Open-Source Licenses",
        subtitle = "Third-party libraries and acknowledgments",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
                horizontalArrangement = Arrangement.End
            ) {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space8
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "gpl_notice") {
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(OtakuMetrics.CardPaddingCompact),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "GPL-3.0 Compliance",
                            style = MaterialTheme.typography.titleSmall,
                            color = OtakuColors.TextPrimary
                        )
                        Text(
                            text = "Yipyip Otaku is licensed under the GNU General Public License v3.0 (GPL-3.0) for compatibility with the integrated CloudStream plugin runtime. Complete corresponding source code, LICENSE, and NOTICE.md are available in the GitHub repository.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }

            items(OPEN_SOURCE_LICENSES.size) { index ->
                val item = OPEN_SOURCE_LICENSES[index]
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.6.dp, OtakuColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(OtakuMetrics.CardPaddingCompact),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            OtakuBadge(
                                label = item.license,
                                color = OtakuColors.TextPrimary
                            )
                        }
                        Text(
                            text = item.artifact,
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                        Text(
                            text = item.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Help & Guides landing page (kept separate from About Yipyip Otaku).
 */
@Composable
fun HelpCenterScreen(
    onOpenHelp: (HelpTopic) -> Unit,
    onShowOnboarding: () -> Unit,
    onBack: () -> Unit
) {
    var helpQuery by remember { mutableStateOf("") }
    var expandedQuickHelpId by remember { mutableStateOf<String?>(null) }

    val filteredQuickHelp = remember(helpQuery) { HelpCenterCatalog.filterQuickHelp(helpQuery) }
    val matchingTopics = remember(helpQuery) {
        val q = helpQuery.trim().lowercase()
        if (q.isEmpty()) HelpTopic.entries
        else HelpTopic.entries.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Help & Guides",
            subtitle = "Everything you need to enjoy Yipyip Otaku",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space12
            ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
        ) {
            item(key = "help_search") {
                OtakuSearchField(
                    value = helpQuery,
                    onValueChange = { helpQuery = it },
                    placeholder = "Search help..."
                )
            }

            if (matchingTopics.isNotEmpty() && helpQuery.isBlank()) {
                item(key = "help_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            HelpCenterTile(
                                icon = OtakuIcons.Sparkle,
                                title = "Getting Started",
                                subtitle = "3-step quick start",
                                onClick = { onOpenHelp(HelpTopic.GETTING_STARTED) },
                                modifier = Modifier.weight(1f)
                            )
                            HelpCenterTile(
                                icon = OtakuIcons.Play,
                                title = "Player Gestures",
                                subtitle = "Interactive demos",
                                onClick = { onOpenHelp(HelpTopic.PLAYER_GESTURES) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            HelpCenterTile(
                                icon = OtakuIcons.Extensions,
                                title = "Extensions",
                                subtitle = "Setup & states",
                                onClick = { onOpenHelp(HelpTopic.EXTENSION_SETUP) },
                                modifier = Modifier.weight(1f)
                            )
                            HelpCenterTile(
                                icon = OtakuIcons.Info,
                                title = "Troubleshooting",
                                subtitle = "Fix common issues",
                                onClick = { onOpenHelp(HelpTopic.TROUBLESHOOTING) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(OtakuMetrics.CardRadiusLarge))
                                .clickable { onOpenHelp(HelpTopic.SHARE_CARDS) }
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = OtakuMetrics.CardPadding,
                                    vertical = 14.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(OtakuColors.SurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = OtakuIcons.Share,
                                        contentDescription = null,
                                        tint = OtakuColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Share Cards",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextPrimary
                                    )
                                    Text(
                                        text = "Recommend & share anime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtakuColors.TextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = OtakuIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = OtakuColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredQuickHelp.isNotEmpty()) {
                item(key = "quick_help") {
                    AboutGroupCard(title = "QUICK HELP") {
                        filteredQuickHelp.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = OtakuColors.Border.copy(alpha = 0.7f),
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                                )
                            }
                            val expanded = expandedQuickHelpId == item.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedQuickHelpId = if (expanded) null else item.id }
                                    .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OtakuColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (expanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                                        contentDescription = if (expanded) "Collapse" else "Expand",
                                        tint = OtakuColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (expanded) {
                                    Text(
                                        text = item.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OtakuColors.TextSecondary
                                    )
                                }
                            }
                        }
                        if (helpQuery.isBlank()) {
                            HorizontalDivider(
                                color = OtakuColors.Border.copy(alpha = 0.7f),
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                            )
                            AboutRow(
                                label = "Show Onboarding",
                                value = "Replay",
                                showChevron = true,
                                onClick = onShowOnboarding
                            )
                        }
                    }
                }
            } else if (helpQuery.isNotBlank()) {
                item(key = "help_no_match") {
                    Text(
                        text = "No help topics matched \"$helpQuery\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextMuted,
                        modifier = Modifier.padding(vertical = OtakuMetrics.Space12)
                    )
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space16)) }
        }
    }
}

@Composable
fun HelpGuideScreen(
    topic: HelpTopic,
    onOpenExtensions: () -> Unit,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenHome: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenPlayerGestures: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenSubtitleSettings: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    activeExtensionCount: Int = 0,
    volumeBoostEnabled: Boolean = true
) {
    var expandedTroubleId by remember { mutableStateOf<String?>(null) }
    var expandedWhyId by remember { mutableStateOf<String?>(null) }
    var troubleQuery by remember { mutableStateOf("") }
    var selectedTroubleFilterName by rememberSaveable { mutableStateOf(TroubleshootingFilter.ALL.name) }
    val activeTroubleFilter = remember(selectedTroubleFilterName) {
        TroubleshootingFilter.entries.firstOrNull { it.name == selectedTroubleFilterName }
            ?: TroubleshootingFilter.ALL
    }
    val filteredTroubleIssues = remember(troubleQuery, activeTroubleFilter) {
        HelpCenterCatalog.filterTroubleshooting(troubleQuery, activeTroubleFilter)
    }
    var playerGuideMode by rememberSaveable { mutableIntStateOf(0) }
    var lastSelectedGestureName by rememberSaveable { mutableStateOf(com.jeiziproductions.yipyip.otaku.core.settings.PlayerGestureDemo.SINGLE_TAP.name) }
    var lastSelectedControlName by rememberSaveable { mutableStateOf(GuidePlayerControl.UP_NEXT.name) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = topic.title,
            subtitle = topic.subtitle,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space12
            ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
        ) {
            when (topic) {
                HelpTopic.GETTING_STARTED -> {
                    val hasActiveSources = activeExtensionCount > 0
                    item(key = "gs_sec_basics") {
                        Text(
                            text = "THE BASICS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextMuted,
                            modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
                        )
                    }
                    item(key = "gs_step1") {
                        VisualGuideStepCard(
                            stepLabel = "STEP 1",
                            icon = OtakuIcons.Extensions,
                            title = "Set Up Sources",
                            description = "Extensions provide streaming sources. Approved extensions can restore automatically.",
                            statusNote = if (hasActiveSources) {
                                "$activeExtensionCount active source${if (activeExtensionCount == 1) "" else "s"} ready"
                            } else "No active sources loaded yet",
                            isReady = hasActiveSources,
                            actionLabel = "Manage Extensions",
                            onAction = onOpenExtensions
                        )
                    }
                    item(key = "gs_step2") {
                        VisualGuideStepCard(
                            stepLabel = "STEP 2",
                            icon = OtakuIcons.Search,
                            title = "Find an Anime",
                            description = "Search by title, explore filters, or use Shuffle to discover anime.",
                            actionLabel = "Open Search",
                            onAction = onOpenSearch
                        )
                    }
                    item(key = "gs_step3") {
                        VisualGuideStepCard(
                            stepLabel = "STEP 3",
                            icon = OtakuIcons.Play,
                            title = "Start Watching",
                            description = "Open Anime Details, pick an episode, and tap Play. Yipyip auto-selects a compatible source — or switch servers manually if needed.",
                            actionLabel = "Learn Player Controls",
                            onAction = onOpenPlayerGestures
                        )
                    }
                    item(key = "gs_sec_yours") {
                        Text(
                            text = "MAKE IT YOURS (OPTIONAL)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextMuted,
                            modifier = Modifier.padding(start = OtakuMetrics.Space4, top = OtakuMetrics.Space4)
                        )
                    }
                    item(key = "gs_step4") {
                        VisualGuideStepCard(
                            stepLabel = "STEP 4",
                            icon = OtakuIcons.LibraryAdd,
                            title = "Save & Organize Anime",
                            description = "On Anime Details, tap the Library icon to set a Watchlist status, add to Collections, or bookmark Favorites.",
                            preview = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MiniGuideTag(label = "Watchlist", detail = "Status & Auto", modifier = Modifier.weight(1f))
                                        MiniGuideTag(label = "Collections", detail = "Custom groups", modifier = Modifier.weight(1f))
                                        MiniGuideTag(label = "Favorites", detail = "Quick access", modifier = Modifier.weight(1f))
                                    }
                                    Text(
                                        text = "Interested picks from recommendations stay separate from Favorites and Watchlist.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtakuColors.TextMuted
                                    )
                                }
                            },
                            actionLabel = "Open Library",
                            onAction = onOpenLibrary
                        )
                    }
                    item(key = "gs_step5") {
                        VisualGuideStepCard(
                            stepLabel = "STEP 5",
                            icon = OtakuIcons.Download,
                            title = "Download & Watch Offline",
                            description = "Open an episode's menu and choose Download Episode. Pick a quality — Yipyip selects a compatible stream automatically.",
                            preview = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MiniFlowPill("Episode Menu", modifier = Modifier.weight(1f))
                                        Text("›", color = OtakuColors.TextMuted, style = MaterialTheme.typography.labelSmall)
                                        MiniFlowPill("Download", modifier = Modifier.weight(1f))
                                        Text("›", color = OtakuColors.TextMuted, style = MaterialTheme.typography.labelSmall)
                                        MiniFlowPill("Downloads", modifier = Modifier.weight(1f))
                                        Text("›", color = OtakuColors.TextMuted, style = MaterialTheme.typography.labelSmall)
                                        MiniFlowPill("Play Offline", modifier = Modifier.weight(1f))
                                    }
                                    Text(
                                        text = "Availability depends on source and stream format. Some mirrors may reject downloads; HLS streams are cached for in-app playback.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtakuColors.TextMuted
                                    )
                                }
                            },
                            actionLabel = "Open Downloads",
                            onAction = onOpenDownloads
                        )
                    }
                }

                HelpTopic.PLAYER_GESTURES -> {
                    item(key = "pg_mode_selector") {
                        OtakuSegmentedControl(
                            options = listOf("Gestures", "Controls"),
                            selectedIndex = playerGuideMode,
                            onSelect = { playerGuideMode = it }
                        )
                    }
                    if (playerGuideMode == 0) {
                        val initialGesture = com.jeiziproductions.yipyip.otaku.core.settings.PlayerGestureDemo.entries
                            .firstOrNull { it.name == lastSelectedGestureName }
                            ?: com.jeiziproductions.yipyip.otaku.core.settings.PlayerGestureDemo.SINGLE_TAP
                        item(key = "pg_demo") {
                            PlayerGestureDemoCard(
                                volumeBoostEnabled = volumeBoostEnabled,
                                initialGesture = initialGesture,
                                onGestureChanged = { lastSelectedGestureName = it.name }
                            )
                        }
                    } else {
                        val initialControl = GuidePlayerControl.entries
                            .firstOrNull { it.name == lastSelectedControlName }
                            ?: GuidePlayerControl.UP_NEXT
                        item(key = "pg_controls_map") {
                            PlayerControlsMapCard(
                                initialControl = initialControl,
                                onControlChanged = { lastSelectedControlName = it.name }
                            )
                        }
                    }
                }

                HelpTopic.EXTENSION_SETUP -> {
                    item(key = "ext_flow") {
                        AboutGroupCard(title = "EXTENSION LIFECYCLE") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusFlowRow(icon = OtakuIcons.Compass, title = "Available", description = "Listed in a configured repository, ready to install.")
                                FlowConnector()
                                StatusFlowRow(icon = OtakuIcons.Download, title = "Downloaded", description = "Installed locally on device, not yet active.")
                                FlowConnector()
                                StatusFlowRow(icon = OtakuIcons.CheckCircle, title = "Loaded", description = "Active and ready for search & streaming. Approved plugins auto-restore on launch.")
                            }
                        }
                    }
                    item(key = "ext_actions") {
                        AboutGroupCard(title = "ACTIONS") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusExplanation("Open Extensions", "Access Extensions from the Yipyip hub tab.")
                                StatusExplanation("Install", "Download an extension from an approved repository and confirm the integrity prompt.")
                                StatusExplanation("Load", "Activate a Downloaded extension to enable its sources.")
                                StatusExplanation("Unload", "Temporarily deactivate without deleting the plugin file.")
                                StatusExplanation("Remove", "Delete the local extension while keeping library and watch history safe.")
                            }
                        }
                    }
                    item(key = "ext_cta") {
                        OtakuCompactButton(
                            label = "Manage Extensions",
                            onClick = onOpenExtensions,
                            primary = true
                        )
                    }
                }

                HelpTopic.SHARE_CARDS -> {
                    item(key = "sc_recommend_card") {
                        AboutGroupCard(title = "RECOMMEND THIS ANIME") {
                            val steps = listOf(
                                "Open an anime's Details page.",
                                "Tap the Share icon beside Pin in the top-right corner.",
                                "Choose a template: Spotlight, Editorial, or Minimal.",
                                "Select Story (9:16) or Post (4:5) format.",
                                "Optionally add a short recommendation note (up to 120 characters) or tap a preset.",
                                "Review the live preview, then tap Save Image or Share."
                            )
                            steps.forEachIndexed { idx, text ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = OtakuColors.Border.copy(alpha = 0.7f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = OtakuMetrics.CardPadding, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextSecondary
                                    )
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OtakuColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    item(key = "sc_shelf_card") {
                        AboutGroupCard(title = "MY ANIME SHELF") {
                            val steps = listOf(
                                "Open Library and tap the Share icon in the header (or open a non-empty Custom Collection and tap Share).",
                                "Choose a source: Favorites, Watchlist, or Collection.",
                                "Select up to 6 anime. Your selection order is preserved.",
                                "Pick a template: Top Picks, Otaku Shelf, or Collection.",
                                "Choose Story (9:16) or Post (4:5) format and an optional heading.",
                                "Review the live preview, then tap Save Image or Share."
                            )
                            steps.forEachIndexed { idx, text ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = OtakuColors.Border.copy(alpha = 0.7f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = OtakuMetrics.CardPadding, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextSecondary
                                    )
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OtakuColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = OtakuColors.Border.copy(alpha = 0.7f),
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                            )
                            Text(
                                text = "Creating a Share Card never modifies your Favorites, Watchlist, or Custom Collections.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding, vertical = 11.dp)
                            )
                        }
                    }
                    item(key = "sc_formats_card") {
                        AboutGroupCard(title = "STORY VS POST") {
                            Column(
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Story — 1080 × 1920 (9:16)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Tall vertical card suited for Stories and fullscreen sharing.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                                HorizontalDivider(
                                    color = OtakuColors.Border.copy(alpha = 0.7f),
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                Text(
                                    text = "Post — 1080 × 1350 (4:5)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Balanced portrait card suited for feeds and messages.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                        }
                    }
                    item(key = "sc_save_share_card") {
                        AboutGroupCard(title = "SAVE OR SHARE?") {
                            Column(
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Save Image",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Exports a PNG to your device. On Android 10 and newer, it saves to Pictures/Yipyip Otaku; on Android 8–9, you pick the save location.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                                HorizontalDivider(
                                    color = OtakuColors.Border.copy(alpha = 0.7f),
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Opens the Android Sharesheet so you can send the card directly to another compatible app. Sharing does not save a separate copy to your Gallery.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                        }
                    }
                }
                HelpTopic.TROUBLESHOOTING -> {
                    item(key = "tr_search") {
                        OtakuSearchField(
                            value = troubleQuery,
                            onValueChange = { troubleQuery = it },
                            placeholder = "Search issues..."
                        )
                    }
                    item(key = "tr_filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TroubleshootingFilter.entries.forEach { filter ->
                                OtakuFilterPill(
                                    label = filter.label,
                                    selected = activeTroubleFilter == filter,
                                    onClick = {
                                        selectedTroubleFilterName = filter.name
                                        if (expandedTroubleId != null) {
                                            val stillVisible = HelpCenterCatalog
                                                .filterTroubleshooting(troubleQuery, filter)
                                                .any { it.id == expandedTroubleId }
                                            if (!stillVisible) {
                                                expandedTroubleId = null
                                                expandedWhyId = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                    if (filteredTroubleIssues.isEmpty()) {
                        item(key = "tr_empty") {
                            OtakuEmptyState(
                                title = "No matching issues",
                                description = if (troubleQuery.isNotBlank()) {
                                    "Try a different keyword or switch back to All categories."
                                } else {
                                    "No troubleshooting items found in this category."
                                },
                                icon = OtakuIcons.Search
                            )
                        }
                    } else {
                        val grouped = filteredTroubleIssues.groupBy { it.category }
                        grouped.forEach { (category, issues) ->
                            item(key = "tr_cat_${category.name}") {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextMuted,
                                    modifier = Modifier.padding(start = OtakuMetrics.Space4, top = OtakuMetrics.Space4)
                                )
                            }
                            issues.forEach { issue ->
                                item(key = "tr_${issue.id}") {
                                    val expanded = expandedTroubleId == issue.id
                                    val whyExpanded = expandedWhyId == issue.id
                                    val resolvedSteps = remember(issue) { issue.resolvedSteps() }

                                    Surface(
                                        color = OtakuColors.Surface,
                                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                        border = BorderStroke(
                                            0.7.dp,
                                            if (expanded) OtakuColors.BorderStrong else OtakuColors.Border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                                            .clickable {
                                                if (expanded) {
                                                    expandedTroubleId = null
                                                    expandedWhyId = null
                                                } else {
                                                    expandedTroubleId = issue.id
                                                    expandedWhyId = null
                                                }
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(OtakuColors.SurfaceElevated),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = when (issue.icon) {
                                                            TroubleshootingIcon.EXTENSIONS -> OtakuIcons.Extensions
                                                            TroubleshootingIcon.SEARCH -> OtakuIcons.Search
                                                            TroubleshootingIcon.PLAY -> OtakuIcons.Play
                                                            TroubleshootingIcon.SUBTITLES -> OtakuIcons.Subtitles
                                                            TroubleshootingIcon.VOLUME -> OtakuIcons.VolumeUp
                                                            TroubleshootingIcon.DOWNLOAD -> OtakuIcons.Download
                                                            TroubleshootingIcon.LIBRARY -> OtakuIcons.Library
                                                            TroubleshootingIcon.SETTINGS -> OtakuIcons.Settings
                                                            TroubleshootingIcon.BELL -> OtakuIcons.Bell
                                                            TroubleshootingIcon.UPDATE -> OtakuIcons.Refresh
                                                            TroubleshootingIcon.SHARE -> OtakuIcons.Share
                                                        },
                                                        contentDescription = null,
                                                        tint = OtakuColors.TextPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = issue.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = OtakuColors.TextPrimary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = issue.summary,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OtakuColors.TextMuted,
                                                        maxLines = if (expanded) 2 else 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (expanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                                                    contentDescription = if (expanded) "Collapse ${issue.title}" else "Expand ${issue.title}",
                                                    tint = OtakuColors.TextMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            AnimatedVisibility(
                                                visible = expanded,
                                                enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(140)),
                                                exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(110))
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    HorizontalDivider(
                                                        color = OtakuColors.Border.copy(alpha = 0.7f),
                                                        thickness = 0.6.dp
                                                    )

                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text(
                                                            text = "What happened?",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = OtakuColors.TextPrimary
                                                        )
                                                        Text(
                                                            text = issue.explanation,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = OtakuColors.TextSecondary
                                                        )
                                                    }

                                                    HorizontalDivider(
                                                        color = OtakuColors.Border.copy(alpha = 0.55f),
                                                        thickness = 0.6.dp
                                                    )

                                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        Text(
                                                            text = "Try these fixes",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = OtakuColors.TextPrimary
                                                        )
                                                        resolvedSteps.forEachIndexed { idx, step ->
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                                verticalAlignment = Alignment.Top
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .padding(top = 1.dp)
                                                                        .size(22.dp)
                                                                        .clip(CircleShape)
                                                                        .background(OtakuColors.SurfaceElevated)
                                                                        .border(0.7.dp, OtakuColors.BorderStrong, CircleShape),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Text(
                                                                        text = "${idx + 1}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = OtakuColors.TextPrimary
                                                                    )
                                                                }
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                                                ) {
                                                                    Text(
                                                                        text = step.title,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = FontWeight.Medium,
                                                                        color = OtakuColors.TextPrimary
                                                                    )
                                                                    if (step.detail.isNotBlank()) {
                                                                        Text(
                                                                            text = step.detail,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = OtakuColors.TextSecondary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (!issue.whyThisHappens.isNullOrBlank()) {
                                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(min = 38.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .clickable {
                                                                        expandedWhyId = if (whyExpanded) null else issue.id
                                                                    }
                                                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "Why this happens",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = OtakuColors.TextSecondary
                                                                )
                                                                Icon(
                                                                    imageVector = if (whyExpanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                                                                    contentDescription = if (whyExpanded) "Hide technical details" else "Show technical details",
                                                                    tint = OtakuColors.TextMuted,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                            AnimatedVisibility(visible = whyExpanded) {
                                                                Text(
                                                                    text = issue.whyThisHappens,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = OtakuColors.TextMuted,
                                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    OtakuCompactButton(
                                                        label = issue.actionLabel,
                                                        onClick = {
                                                            when (issue.action) {
                                                                TroubleshootingAction.OPEN_EXTENSIONS -> onOpenExtensions()
                                                                TroubleshootingAction.OPEN_SEARCH -> onOpenSearch()
                                                                TroubleshootingAction.OPEN_DOWNLOADS -> onOpenDownloads()
                                                                TroubleshootingAction.OPEN_SUBTITLE_SETTINGS -> onOpenSubtitleSettings()
                                                                TroubleshootingAction.OPEN_LIBRARY -> onOpenLibrary()
                                                                TroubleshootingAction.OPEN_SETTINGS -> onOpenSettings()
                                                                TroubleshootingAction.OPEN_UPDATES -> onOpenUpdates()
                                                            }
                                                        },
                                                        primary = true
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

            item { Spacer(Modifier.height(OtakuMetrics.Space16)) }
        }
    }
}

@Composable
private fun HelpCenterTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VisualGuideStepCard(
    stepLabel: String,
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    statusNote: String? = null,
    isReady: Boolean = false,
    preview: (@Composable () -> Unit)? = null
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OtakuColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                }
                if (isReady) {
                    OtakuBadge(
                        label = "Ready",
                        color = OtakuColors.TextPrimary,
                        background = OtakuColors.SurfaceHighlight
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary
            )
            if (!statusNote.isNullOrBlank()) {
                Text(
                    text = statusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted
                )
            }
            if (preview != null) {
                preview()
            }
            OtakuCompactButton(
                label = actionLabel,
                onClick = onAction,
                primary = false
            )
        }
    }
}

@Composable
private fun MiniGuideTag(
    label: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = OtakuColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniFlowPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = androidx.compose.ui.unit.TextUnit(9.5f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                fontWeight = FontWeight.Medium,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusFlowRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = OtakuColors.TextPrimary)
            Text(text = description, style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextSecondary)
        }
    }
}

@Composable
private fun FlowConnector() {
    Box(
        modifier = Modifier
            .padding(start = 16.dp)
            .size(width = 2.dp, height = 10.dp)
            .background(OtakuColors.BorderStrong)
    )
}

@Composable
private fun AboutGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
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
private fun AboutRow(
    label: String,
    value: String,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = OtakuColors.TextPrimary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = OtakuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showChevron) {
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
private fun NumberedStepsContent(steps: List<String>) {
    Column(
        modifier = Modifier.padding(OtakuMetrics.CardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        steps.forEachIndexed { idx, step ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(OtakuColors.SurfaceHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                }
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatusExplanation(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = OtakuColors.TextPrimary
        )
        Text(
            text = description,
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
    }
}
