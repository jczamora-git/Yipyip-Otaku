package com.jeiziproductions.yipyip.otaku.ui.player

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleBackgroundStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleEdgeStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleFontFamily
import kotlin.math.roundToInt

data class SubtitleColorPreset(
    val label: String,
    val argb: Int
)

/**
 * Applies user-configurable subtitle appearance preferences and reliable vertical positioning
 * to Media3's native `SubtitleView` (verified against `media3-common:1.7.1` & `media3-ui:1.7.1`).
 *
 * Why cue transformation is required:
 * `SubtitleView.setBottomPaddingFraction()` only affects cues where `cue.line == Cue.DIMEN_UNSET`.
 * Subtitles carrying explicit line coordinates (common in WebVTT/SRT/HLS conversions) ignore
 * `bottomPaddingFraction`. Transforming text cues with `Cue.Builder.setLine(1f - bottomPadding,
 * LINE_TYPE_FRACTION)` and `ANCHOR_TYPE_END` moves subtitles reliably while preserving text,
 * spans, alignment, timing, and multi-line layout.
 */
object SubtitleAppearanceHelper {
    const val POSITION_LOW = 0.05f
    const val POSITION_DEFAULT = 0.14f
    const val POSITION_HIGH = 0.24f
    const val POSITION_MIN = 0.05f
    const val POSITION_MAX = 0.35f

    const val FONT_SCALE_MIN = 0.65f
    const val FONT_SCALE_MAX = 1.65f

    const val OPACITY_MIN = 0.10f
    const val OPACITY_MAX = 0.95f

    // Matches Media3 SubtitleView's internal DEFAULT_TEXT_SIZE_FRACTION
    private const val MEDIA3_BASE_TEXT_SIZE_FRACTION = 0.0533f

    val COLOR_PRESETS: List<SubtitleColorPreset> = listOf(
        SubtitleColorPreset("White", 0xFFFFFFFF.toInt()),
        SubtitleColorPreset("Yellow", 0xFFFFE066.toInt()),
        SubtitleColorPreset("Gray", 0xFFC8C8CE.toInt()),
        SubtitleColorPreset("Cyan", 0xFF7CE8FF.toInt()),
        SubtitleColorPreset("Green", 0xFF8CE99A.toInt()),
        SubtitleColorPreset("Pink", 0xFFFFA8D5.toInt())
    )

    fun resolveTypeface(prefs: SubtitleAppearancePrefs): Typeface {
        val base = when (prefs.fontFamily) {
            SubtitleFontFamily.DEFAULT -> Typeface.DEFAULT
            SubtitleFontFamily.SANS -> Typeface.SANS_SERIF
            SubtitleFontFamily.SERIF -> Typeface.SERIF
            SubtitleFontFamily.MONO -> Typeface.MONOSPACE
        }
        val style = when {
            prefs.isBold && prefs.isItalic -> Typeface.BOLD_ITALIC
            prefs.isBold -> Typeface.BOLD
            prefs.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    fun resolveBackgroundColorArgb(prefs: SubtitleAppearancePrefs): Int {
        val opacity = prefs.backgroundOpacity.coerceIn(OPACITY_MIN, OPACITY_MAX)
        return when (prefs.backgroundStyle) {
            SubtitleBackgroundStyle.NONE -> AndroidColor.TRANSPARENT
            SubtitleBackgroundStyle.DARK -> AndroidColor.argb(
                (opacity * 0.65f * 255f).roundToInt().coerceIn(0, 255),
                14,
                14,
                18
            )
            SubtitleBackgroundStyle.SEMI_BLACK -> AndroidColor.argb(
                (opacity * 255f).roundToInt().coerceIn(0, 255),
                0,
                0,
                0
            )
        }
    }

    @OptIn(UnstableApi::class)
    fun resolveEdgeType(edgeStyle: SubtitleEdgeStyle): Int = when (edgeStyle) {
        SubtitleEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
        SubtitleEdgeStyle.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        SubtitleEdgeStyle.SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
    }

    fun positionPercent(bottomPaddingFraction: Float): Int =
        (bottomPaddingFraction.coerceIn(POSITION_MIN, POSITION_MAX) * 100f).roundToInt()

    fun fontSizePercent(fontScale: Float): Int =
        (fontScale.coerceIn(FONT_SCALE_MIN, FONT_SCALE_MAX) * 100f).roundToInt()

    fun opacityPercent(opacity: Float): Int =
        (opacity.coerceIn(OPACITY_MIN, OPACITY_MAX) * 100f).roundToInt()

    /**
     * Returns new immutable `Cue` instances repositioned according to [prefs.bottomPaddingFraction]
     * (measured from the bottom of the actual video viewport: higher = higher on screen).
     *
     * - Bitmap cues are preserved untouched.
     * - Top-aligned sign/karaoke cues (top 35% of frame) are preserved untouched when
     *   `overrideEmbeddedStyles` is false or when they are explicitly anchored to the top.
     * - Never mutates input cues.
     */
    @OptIn(UnstableApi::class)
    fun transformCuesForPosition(
        cues: List<Cue>,
        prefs: SubtitleAppearancePrefs
    ): List<Cue> {
        if (cues.isEmpty()) return cues
        val clampedBottom = prefs.bottomPaddingFraction.coerceIn(POSITION_MIN, POSITION_MAX)
        val targetLine = (1f - clampedBottom).coerceIn(0.55f, 0.95f)

        return cues.map { cue ->
            if (cue.bitmap != null || cue.text == null) {
                cue
            } else {
                val isExplicitlyTopPositioned =
                    cue.line != Cue.DIMEN_UNSET &&
                        cue.lineType == Cue.LINE_TYPE_FRACTION &&
                        cue.line < 0.35f
                if (isExplicitlyTopPositioned && !prefs.overrideEmbeddedStyles) {
                    cue
                } else {
                    cue.buildUpon()
                        .setLine(targetLine, Cue.LINE_TYPE_FRACTION)
                        .setLineAnchor(Cue.ANCHOR_TYPE_END)
                        .build()
                }
            }
        }
    }

    /**
     * Applies font size, colors, background, edge style, and embedded style override settings.
     * When [useExplicitCuePosition] is true (paired with [transformCuesForPosition]), bottom
     * padding is set to 0f so Media3 does not double-apply bottom offset.
     */
    @OptIn(UnstableApi::class)
    fun applyToSubtitleView(
        subtitleView: SubtitleView?,
        prefs: SubtitleAppearancePrefs,
        useExplicitCuePosition: Boolean = false
    ) {
        if (subtitleView == null) return
        val clampedBottom = prefs.bottomPaddingFraction.coerceIn(POSITION_MIN, POSITION_MAX)
        val clampedScale = prefs.fontScale.coerceIn(FONT_SCALE_MIN, FONT_SCALE_MAX)

        subtitleView.setBottomPaddingFraction(if (useExplicitCuePosition) 0f else clampedBottom)
        subtitleView.setFractionalTextSize(MEDIA3_BASE_TEXT_SIZE_FRACTION * clampedScale)
        subtitleView.setApplyEmbeddedStyles(!prefs.overrideEmbeddedStyles)
        subtitleView.setApplyEmbeddedFontSizes(!prefs.overrideEmbeddedStyles)

        val style = CaptionStyleCompat(
            prefs.textColorArgb,
            resolveBackgroundColorArgb(prefs),
            AndroidColor.TRANSPARENT,
            resolveEdgeType(prefs.edgeStyle),
            AndroidColor.BLACK,
            resolveTypeface(prefs)
        )
        subtitleView.setStyle(style)
    }
}
