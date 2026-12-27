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
 * Why cue transformation is used:
 * - Cues carrying explicit positioning metadata (`line` or `position`, such as ASS/SSA signs
 *   and positioned WebVTT cues) are preserved verbatim so original sign placement is never
 *   flattened onto dialogue.
 * - Unpositioned text cues (`line == DIMEN_UNSET && position == DIMEN_UNSET`) are positioned
 *   using [SubtitleAppearancePrefs.bottomPaddingFraction] and stacked vertically when multiple
 *   cues are active simultaneously, avoiding the overlap caused by assigning every cue the same
 *   explicit fraction line.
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
    private const val LINE_HEIGHT_MULTIPLIER = 1.25f
    private const val CUE_GAP_FRACTION = 0.015f
    private const val MIN_STACKED_BOTTOM_LINE = 0.12f
    private const val ESTIMATED_CHARS_PER_LINE = 44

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
     * Returns true when a cue carries explicit vertical or horizontal positioning metadata
     * from its source format (e.g. ASS/SSA signs, WebVTT `line:` / `position:`, or karaoke).
     */
    @OptIn(UnstableApi::class)
    internal fun hasExplicitPosition(cue: Cue): Boolean {
        return cue.line != Cue.DIMEN_UNSET || cue.position != Cue.DIMEN_UNSET
    }

    /**
     * Estimates the vertical height (in fraction of viewport height) occupied by a text cue.
     * Used only for non-overlapping vertical stacking of unpositioned cues.
     */
    @OptIn(UnstableApi::class)
    internal fun estimateCueHeightFraction(cue: Cue, fontScale: Float): Float {
        val clampedScale = fontScale.coerceIn(FONT_SCALE_MIN, FONT_SCALE_MAX)
        val rawText = cue.text?.toString().orEmpty()
        val lineCount = if (rawText.isBlank()) {
            1
        } else {
            rawText.split('\n').sumOf { segment ->
                val len = segment.trim().length
                if (len <= ESTIMATED_CHARS_PER_LINE) 1
                else ((len + ESTIMATED_CHARS_PER_LINE - 1) / ESTIMATED_CHARS_PER_LINE)
            }.coerceIn(1, 6)
        }
        val effectiveTextSizeFraction = if (
            cue.textSize != Cue.DIMEN_UNSET &&
            cue.textSizeType == Cue.TEXT_SIZE_TYPE_FRACTIONAL
        ) {
            cue.textSize.coerceIn(0.02f, 0.25f)
        } else {
            MEDIA3_BASE_TEXT_SIZE_FRACTION * clampedScale
        }
        return (lineCount * effectiveTextSizeFraction * LINE_HEIGHT_MULTIPLIER).coerceIn(0.04f, 0.45f)
    }

    @OptIn(UnstableApi::class)
    private fun centeredFractionalBand(cue: Cue, fontScale: Float): Pair<Float, Float>? {
        if (cue.line == Cue.DIMEN_UNSET || cue.lineType != Cue.LINE_TYPE_FRACTION) return null
        val horizCenter = cue.position == Cue.DIMEN_UNSET || cue.position in 0.25f..0.75f
        if (!horizCenter) return null
        val height = estimateCueHeightFraction(cue, fontScale)
        val top = when (cue.lineAnchor) {
            Cue.ANCHOR_TYPE_MIDDLE -> cue.line - height / 2f
            Cue.ANCHOR_TYPE_END -> cue.line - height
            else -> cue.line
        }.coerceIn(0f, 1f)
        val bottom = (top + height).coerceIn(0f, 1f)
        return top to bottom
    }

    /**
     * Returns new immutable `Cue` instances that preserve source positioning and avoid
     * vertical overlap between simultaneous cues:
     *
     * - Bitmap cues and cues with explicit positioning metadata (`line` or `position`)
     *   are preserved untouched.
     * - Unpositioned text cues (`line == DIMEN_UNSET && position == DIMEN_UNSET`) use
     *   [prefs.bottomPaddingFraction] as their bottom anchor and stack upward cleanly
     *   when multiple cues are active simultaneously.
     * - Unpositioned cues nudge above colliding explicitly positioned centered fractional
     *   cues while keeping the positioned cue untouched.
     * - Never drops, hides, or mutates input cues.
     */
    @OptIn(UnstableApi::class)
    fun transformCuesForPosition(
        cues: List<Cue>,
        prefs: SubtitleAppearancePrefs
    ): List<Cue> {
        if (cues.isEmpty()) return cues
        val clampedBottom = prefs.bottomPaddingFraction.coerceIn(POSITION_MIN, POSITION_MAX)
        val clampedScale = prefs.fontScale.coerceIn(FONT_SCALE_MIN, FONT_SCALE_MAX)
        val targetLine = (1f - clampedBottom).coerceIn(0.55f, 0.95f)

        val occupiedBands = cues.mapNotNull { cue ->
            if (cue.bitmap != null || cue.text == null || !hasExplicitPosition(cue)) {
                null
            } else {
                centeredFractionalBand(cue, clampedScale)
            }
        }

        val placedByIndex = arrayOfNulls<Cue>(cues.size)
        var nextBottomLine = targetLine

        for (i in cues.indices.reversed()) {
            val cue = cues[i]
            if (cue.bitmap != null || cue.text == null || hasExplicitPosition(cue)) {
                placedByIndex[i] = cue
                continue
            }

            val height = estimateCueHeightFraction(cue, clampedScale)
            var candidateBottom = nextBottomLine.coerceAtLeast(MIN_STACKED_BOTTOM_LINE)

            var attempts = 0
            while (attempts < occupiedBands.size + 1) {
                val candidateTop = candidateBottom - height
                val collider = occupiedBands.firstOrNull { (bandTop, bandBottom) ->
                    candidateTop < bandBottom + CUE_GAP_FRACTION && candidateBottom > bandTop - CUE_GAP_FRACTION
                } ?: break
                val shiftedBottom = collider.first - CUE_GAP_FRACTION
                if (shiftedBottom < MIN_STACKED_BOTTOM_LINE) break
                candidateBottom = shiftedBottom
                attempts++
            }

            placedByIndex[i] = cue.buildUpon()
                .setLine(candidateBottom, Cue.LINE_TYPE_FRACTION)
                .setLineAnchor(Cue.ANCHOR_TYPE_END)
                .build()

            nextBottomLine = (candidateBottom - height - CUE_GAP_FRACTION)
                .coerceAtLeast(MIN_STACKED_BOTTOM_LINE)
        }

        return placedByIndex.mapIndexed { i, placed -> placed ?: cues[i] }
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
