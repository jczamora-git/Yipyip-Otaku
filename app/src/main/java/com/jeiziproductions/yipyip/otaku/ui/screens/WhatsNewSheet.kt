package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingLogic
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Separate What's New sheet shown once per qualifying release upgrade for existing users.
 * When previewed manually while versionName is still 1.0.0, labels itself honestly as upcoming.
 */
@Composable
fun WhatsNewSheet(
    installedVersionName: String,
    onDismiss: () -> Unit
) {
    val isPreview = OnboardingLogic.compareSemver(
        installedVersionName,
        OnboardingLogic.TARGET_HIGHLIGHTS_VERSION
    ) < 0

    OtakuAdaptiveModal(
        title = if (isPreview) "What's Coming in v${OnboardingLogic.TARGET_HIGHLIGHTS_VERSION}" else "What's New in v$installedVersionName",
        subtitle = "Library & Playback Experience Update",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12)
            ) {
                OtakuPrimaryButton(
                    onClick = onDismiss,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isPreview) "Close" else "Got It", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OnboardingLogic.V1_2_0_HIGHLIGHTS.forEach { item ->
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.6.dp, OtakuColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextPrimary
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
