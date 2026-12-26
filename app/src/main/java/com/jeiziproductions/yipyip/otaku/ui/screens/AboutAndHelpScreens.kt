package com.jeiziproductions.yipyip.otaku.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private const val GITHUB_REPO_URL = "https://github.com/jczamora-git/Yipyip-Otaku"
private const val DEV_UNLOCK_TAPS = 7

enum class HelpTopic(val title: String, val subtitle: String) {
    GETTING_STARTED("Getting Started", "How Yipyip Otaku works"),
    PLAYER_GESTURES("Player Gestures", "Controls and touch shortcuts"),
    EXTENSION_SETUP("Extension Setup Guide", "Install, approve, and load sources"),
    TROUBLESHOOTING("Troubleshooting", "Common issues and recovery")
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
@Composable
fun AboutOtakuScreen(
    developerModeEnabled: Boolean,
    onEnableDeveloperMode: () -> Unit,
    onBack: () -> Unit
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
            // Centered Branding
            item(key = "branding") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = OtakuMetrics.Space8),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                        contentDescription = "Yipyip Otaku logo",
                        modifier = Modifier.size(68.dp)
                    )
                    Text(
                        text = "Yipyip Otaku",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OtakuColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Watch your way.",
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "An independent, local-first anime experience.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        color = OtakuColors.SurfaceElevated,
                        shape = CircleShape,
                        border = BorderStroke(0.7.dp, OtakuColors.BorderStrong),
                        modifier = Modifier
                            .clip(CircleShape)
                            .semantics { contentDescription = "Version ${BuildConfig.VERSION_NAME}" }
                            .clickable(role = Role.Button) {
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
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = OtakuColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // App Info Card
            item(key = "info_card") {
                AboutGroupCard(title = "APPLICATION") {
                    AboutRow(
                        label = "Developed by",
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

            // Third-Party Services Disclaimer
            item(key = "third_party") {
                AboutGroupCard(title = "THIRD-PARTY SERVICES") {
                    Column(
                        modifier = Modifier.padding(OtakuMetrics.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Anime discovery metadata is retrieved from AniList's public API. Streaming sources are provided solely by independent third-party extensions that you choose to install and approve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                        Text(
                            text = "Yipyip Otaku is an independent project and is not affiliated with, endorsed by, or partnered with AniList, CloudStream, or any extension provider.",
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

@Composable
fun HelpGuideScreen(
    topic: HelpTopic,
    onOpenExtensions: () -> Unit,
    onBack: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
        ) {
            when (topic) {
                HelpTopic.GETTING_STARTED -> {
                    item {
                        AboutGroupCard(title = "QUICK START") {
                            val steps = listOf(
                                "Use the preconfigured repository or add your own in Extensions.",
                                "Download a compatible extension.",
                                "Review and approve the extension prompt when required.",
                                "Load the installed extension to activate its streaming sources.",
                                "Search or browse anime via Discover and Search.",
                                "Select a matching streaming source for the anime.",
                                "Pick an episode and enjoy playback."
                            )
                            NumberedStepsContent(steps)
                        }
                    }
                    item {
                        AboutGroupCard(title = "EXTENSION STATUSES") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusExplanation("Available", "The extension can be downloaded from a configured repository.")
                                StatusExplanation("Downloaded", "The extension is installed locally but not currently active.")
                                StatusExplanation("Loaded", "The extension is active and its streaming sources are ready to use.")
                            }
                        }
                    }
                    item {
                        OtakuCompactButton(
                            label = "Manage Extensions",
                            onClick = onOpenExtensions,
                            primary = true
                        )
                    }
                }

                HelpTopic.PLAYER_GESTURES -> {
                    item {
                        AboutGroupCard(title = "TOUCH GESTURES") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusExplanation("Single tap", "Show or hide player controls.")
                                StatusExplanation("Double tap left / right", "Rewind or forward 10 seconds.")
                                StatusExplanation("Horizontal drag", "Precise timeline scrubbing. Release to seek.")
                                StatusExplanation("Vertical drag (left)", "Adjust screen brightness.")
                                StatusExplanation("Vertical drag (right)", "Adjust media volume.")
                                StatusExplanation("Right-edge chevron", "Open the Up Next episode drawer.")
                                StatusExplanation("Lock icon", "Lock touch gestures to prevent accidental taps.")
                            }
                        }
                    }
                    item {
                        AboutGroupCard(title = "PLAYBACK CONTROLS") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusExplanation("Skip OP (+95s)", "Appears during the first 5 minutes of an episode.")
                                StatusExplanation("Playback settings", "Switch quality/server, audio track, subtitles, timing, and speed.")
                                StatusExplanation("Subtitle Appearance", "Customize vertical position, size, style, color, and background.")
                            }
                        }
                    }
                }

                HelpTopic.EXTENSION_SETUP -> {
                    item {
                        AboutGroupCard(title = "SETUP & ACTIVATION") {
                            NumberedStepsContent(
                                listOf(
                                    "Open Extensions from the bottom navigation bar.",
                                    "Open Available and browse Recommended picks or search by name.",
                                    "Tap Install & Load, review the integrity note, and confirm approval.",
                                    "If an extension is already Downloaded, tap Load to activate it.",
                                    "Use Unload to temporarily disable an extension without deleting it.",
                                    "Use Remove to delete the plugin file while keeping library and watch history."
                                )
                            )
                        }
                    }
                    item {
                        OtakuCompactButton(
                            label = "Manage Extensions",
                            onClick = onOpenExtensions,
                            primary = true
                        )
                    }
                }

                HelpTopic.TROUBLESHOOTING -> {
                    item {
                        AboutGroupCard(title = "SOURCE NOT ACTIVE") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "This streaming source is not currently loaded.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextSecondary
                                )
                                Text(
                                    text = "Tap Load Extension to activate it, Change Source to pick another provider, or Retry after loading.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }
                        }
                    }
                    item {
                        AboutGroupCard(title = "SOURCE NO LONGER AVAILABLE") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "The previously selected source could not be found.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextSecondary
                                )
                                Text(
                                    text = "Use Find Sources to link another matching provider, or check Manage Extensions to reinstall it.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }
                        }
                    }
                    item {
                        AboutGroupCard(title = "EXTENSION COMPATIBILITY ERROR") {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "This extension may be incompatible with the current runtime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextSecondary
                                )
                                Text(
                                    text = "Check Extensions for updates, or select a different working source.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }
                        }
                    }
                    item {
                        OtakuCompactButton(
                            label = "Manage Extensions",
                            onClick = onOpenExtensions,
                            primary = true
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space16)) }
        }
    }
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
