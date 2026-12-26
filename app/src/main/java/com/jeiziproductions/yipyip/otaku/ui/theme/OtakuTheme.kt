package com.jeiziproductions.yipyip.otaku.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.R

/**
 * Yipyip Otaku strict monochrome design system tokens:
 * Pure AMOLED black background, layered neutral surfaces, crisp off-white selection,
 * and restrained semantic colors only for success/warning/error/status states.
 */
object OtakuColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF171719)
    val SurfaceElevated = Color(0xFF232326)
    val SurfaceHighlight = Color(0xFF2D2D31)
    val Border = Color(0xFF333338)
    val BorderStrong = Color(0xFF4A4A52)

    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFFA3A3A8)
    val TextMuted = Color(0xFF68686D)

    val PrimaryButton = Color(0xFFF5F5F5)
    val PrimaryButtonText = Color(0xFF111111)
    val SelectedControl = Color(0xFFF5F5F5)
    val SelectedControlText = Color(0xFF111111)
    val SwitchTrackOn = Color(0xFFF5F5F5)
    val SwitchThumbOn = Color(0xFF111111)
    val SwitchTrackOff = Color(0xFF1D1D20)
    val SwitchThumbOff = Color(0xFFA3A3A8)
    val SwitchBorderOff = Color(0xFF4A4A52)
    val DisabledContainer = Color(0xFF232326)
    val DisabledContent = Color(0xFF68686D)

    // Strict monochrome accent (LavenderAccent kept as alias for compatibility)
    val Accent = PrimaryButton
    val AccentMuted = TextSecondary
    val LavenderAccent = PrimaryButton

    val StatusSuccess = Color(0xFF52B788)
    val StatusWarning = Color(0xFFE0A458)
    val StatusError = Color(0xFFFF6B7A)

    val Scrim = Color(0xCC000000)
    val PlayerOverlay = Color(0x99000000)
}

object OtakuMetrics {
    // Spacing scale
    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space20 = 20.dp
    val Space24 = 24.dp
    val Space28 = 28.dp
    val Space32 = 32.dp

    // Layout spacing
    val ScreenHorizontal = 20.dp
    val SectionSpacing = 28.dp
    val SectionContentGap = 12.dp
    val CardGap = 12.dp
    val CardPadding = 14.dp
    val CardPaddingCompact = 12.dp

    // Shape radii
    val CardRadiusLarge = 20.dp
    val CardRadius = 16.dp
    val PosterRadius = 16.dp
    val SearchRadius = 24.dp
    val SheetRadius = 28.dp
    val DialogRadius = 24.dp
    val ButtonRadius = 999.dp

    // Compact, intentional component dimensions
    val SearchHeight = 48.dp
    val PrimaryButtonHeight = 46.dp
    val ButtonHeight = 44.dp
    val CompactButtonHeight = 36.dp
    val ChipHeight = 34.dp
    val SegmentedHeight = 44.dp
    val MinTouchTarget = 48.dp
    val NavBarHeight = 58.dp

    // Icon sizes
    val IconInline = 18.dp
    val IconSmall = 18.dp
    val IconSearch = 20.dp
    val IconAction = 20.dp
    val IconSetting = 20.dp
    val IconMedium = 22.dp
    val IconNav = 22.dp
}

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private val OtakuColorScheme = darkColorScheme(
    primary = OtakuColors.PrimaryButton,
    onPrimary = OtakuColors.PrimaryButtonText,
    secondary = OtakuColors.PrimaryButton,
    onSecondary = OtakuColors.PrimaryButtonText,
    background = OtakuColors.Background,
    onBackground = OtakuColors.TextPrimary,
    surface = OtakuColors.Surface,
    onSurface = OtakuColors.TextPrimary,
    surfaceVariant = OtakuColors.SurfaceElevated,
    onSurfaceVariant = OtakuColors.TextSecondary,
    outline = OtakuColors.Border,
    outlineVariant = OtakuColors.BorderStrong,
    error = OtakuColors.StatusError,
    onError = OtakuColors.Background
)

private val BaseTypography = Typography()

/**
 * NOTE: TextStyle colors are intentionally omitted (Color.Unspecified) so Material3
 * components always propagate `LocalContentColor.current` properly.
 *
 * Hierarchy:
 * - Display / Page Title: displayMedium (36sp Bold), displaySmall (34sp Bold), headlineMedium (32sp Bold)
 * - Section Heading: headlineSmall (22sp SemiBold), titleLarge (20sp SemiBold)
 * - Card Title: titleMedium (16sp SemiBold), titleSmall (15sp Medium)
 * - Body: bodyLarge (15sp Regular), bodyMedium (14sp Regular)
 * - Secondary Metadata: bodySmall (13sp Regular), labelMedium (12.5sp Medium)
 * - Button Text: labelLarge (14sp SemiBold)
 * - Micro Label: labelSmall (11.5sp Medium)
 */
private val OtakuTypography = Typography(
    displayMedium = BaseTypography.displayMedium.copy(
        fontFamily = InterFontFamily,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        fontWeight = FontWeight.Bold
    ),
    displaySmall = BaseTypography.displaySmall.copy(
        fontFamily = InterFontFamily,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun OtakuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OtakuColorScheme,
        typography = OtakuTypography,
        content = content
    )
}
