package com.jeiziproductions.yipyip.otaku.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Consistent rounded 24dp vector icon system for Yipyip Otaku.
 * Uniform stroke weight (1.9f), rounded caps and joins throughout.
 */
object OtakuIcons {
    private fun roundedIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private val stroke = SolidColor(Color.White)

    val Home: ImageVector by lazy {
        roundedIcon("Home") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.5f, 10.8f); lineTo(12f, 3.5f); lineTo(20.5f, 10.8f)
                moveTo(5.5f, 9.8f); lineTo(5.5f, 19.5f)
                quadTo(5.5f, 20.5f, 6.5f, 20.5f); lineTo(17.5f, 20.5f)
                quadTo(18.5f, 20.5f, 18.5f, 19.5f); lineTo(18.5f, 9.8f)
                moveTo(9.8f, 20.5f); lineTo(9.8f, 14.5f); lineTo(14.2f, 14.5f); lineTo(14.2f, 20.5f)
            }
        }
    }

    val Search: ImageVector by lazy {
        roundedIcon("Search") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 4.2f)
                arcTo(6.8f, 6.8f, 0f, true, true, 10.99f, 4.2f)
                close()
                moveTo(19.8f, 19.8f); lineTo(16f, 16f)
            }
        }
    }

    val Library: ImageVector by lazy {
        roundedIcon("Library") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 4f); lineTo(17.8f, 4f)
                quadTo(19f, 4f, 19f, 5.2f); lineTo(19f, 19.8f)
                lineTo(12f, 15.2f); lineTo(5f, 19.8f)
                lineTo(5f, 5.2f); quadTo(5f, 4f, 6.2f, 4f); close()
            }
        }
    }

    val Extensions: ImageVector by lazy {
        roundedIcon("Extensions") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Rounded puzzle-grid mark representing extensions
                moveTo(5.5f, 4.5f); lineTo(8.5f, 4.5f); quadTo(10f, 4.5f, 10f, 6f); lineTo(10f, 9f); quadTo(10f, 10.5f, 8.5f, 10.5f); lineTo(5.5f, 10.5f); quadTo(4f, 10.5f, 4f, 9f); lineTo(4f, 6f); quadTo(4f, 4.5f, 5.5f, 4.5f); close()
                moveTo(15.5f, 4.5f); lineTo(18.5f, 4.5f); quadTo(20f, 4.5f, 20f, 6f); lineTo(20f, 9f); quadTo(20f, 10.5f, 18.5f, 10.5f); lineTo(15.5f, 10.5f); quadTo(14f, 10.5f, 14f, 9f); lineTo(14f, 6f); quadTo(14f, 4.5f, 15.5f, 4.5f); close()
                moveTo(5.5f, 13.5f); lineTo(8.5f, 13.5f); quadTo(10f, 13.5f, 10f, 15f); lineTo(10f, 18f); quadTo(10f, 19.5f, 8.5f, 19.5f); lineTo(5.5f, 19.5f); quadTo(4f, 19.5f, 4f, 18f); lineTo(4f, 15f); quadTo(4f, 13.5f, 5.5f, 13.5f); close()
                moveTo(17f, 13.5f); lineTo(17f, 19.5f)
                moveTo(14f, 16.5f); lineTo(20f, 16.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        roundedIcon("Settings") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(13f, 7f)
                moveTo(17f, 7f); lineTo(20f, 7f)
                moveTo(15f, 5f); arcTo(2f, 2f, 0f, true, true, 14.99f, 5f); close()
                moveTo(4f, 12f); lineTo(7f, 12f)
                moveTo(11f, 12f); lineTo(20f, 12f)
                moveTo(9f, 10f); arcTo(2f, 2f, 0f, true, true, 8.99f, 10f); close()
                moveTo(4f, 17f); lineTo(14f, 17f)
                moveTo(18f, 17f); lineTo(20f, 17f)
                moveTo(16f, 15f); arcTo(2f, 2f, 0f, true, true, 15.99f, 15f); close()
            }
        }
    }

    val Back: ImageVector by lazy {
        roundedIcon("Back") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        roundedIcon("Close") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        roundedIcon("Play") {
            path(fill = stroke) {
                // Soft, plump rounded triangle (optically centered in 24x24 viewport)
                moveTo(7.3f, 6.8f)
                quadTo(7.3f, 3.6f, 10.03f, 5.27f)
                lineTo(18.27f, 10.33f)
                quadTo(21.0f, 12.0f, 18.27f, 13.67f)
                lineTo(10.03f, 18.73f)
                quadTo(7.3f, 20.4f, 7.3f, 17.2f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        roundedIcon("Pause") {
            path(fill = stroke) {
                // Left full-pill rounded bar (width 4.4, radius 2.2)
                moveTo(8.4f, 4.6f)
                arcTo(2.2f, 2.2f, 0f, false, true, 10.6f, 6.8f)
                lineTo(10.6f, 17.2f)
                arcTo(2.2f, 2.2f, 0f, false, true, 6.2f, 17.2f)
                lineTo(6.2f, 6.8f)
                arcTo(2.2f, 2.2f, 0f, false, true, 8.4f, 4.6f)
                close()
                // Right full-pill rounded bar (width 4.4, radius 2.2)
                moveTo(15.6f, 4.6f)
                arcTo(2.2f, 2.2f, 0f, false, true, 17.8f, 6.8f)
                lineTo(17.8f, 17.2f)
                arcTo(2.2f, 2.2f, 0f, false, true, 13.4f, 17.2f)
                lineTo(13.4f, 6.8f)
                arcTo(2.2f, 2.2f, 0f, false, true, 15.6f, 4.6f)
                close()
            }
        }
    }

    /** Rounded stacked library cards with a subtle plus sign (Add to Library). */
    val LibraryAdd: ImageVector by lazy {
        roundedIcon("LibraryAdd") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Front rounded card
                moveTo(8f, 4.2f); lineTo(18f, 4.2f)
                quadTo(19.8f, 4.2f, 19.8f, 6f); lineTo(19.8f, 15.2f)
                quadTo(19.8f, 17f, 18f, 17f); lineTo(8f, 17f)
                quadTo(6.2f, 17f, 6.2f, 15.2f); lineTo(6.2f, 6f)
                quadTo(6.2f, 4.2f, 8f, 4.2f); close()
                // Back stacked edge
                moveTo(4f, 7.8f); lineTo(4f, 18.2f)
                quadTo(4f, 20f, 5.8f, 20f); lineTo(16.2f, 20f)
                // Plus sign inside card
                moveTo(13f, 8f); lineTo(13f, 13.2f)
                moveTo(10.4f, 10.6f); lineTo(15.6f, 10.6f)
            }
        }
    }

    /** Rounded stacked library cards with a checkmark (Added to Library). */
    val LibraryAdded: ImageVector by lazy {
        roundedIcon("LibraryAdded") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 4.2f); lineTo(18f, 4.2f)
                quadTo(19.8f, 4.2f, 19.8f, 6f); lineTo(19.8f, 15.2f)
                quadTo(19.8f, 17f, 18f, 17f); lineTo(8f, 17f)
                quadTo(6.2f, 17f, 6.2f, 15.2f); lineTo(6.2f, 6f)
                quadTo(6.2f, 4.2f, 8f, 4.2f); close()
                moveTo(4f, 7.8f); lineTo(4f, 18.2f)
                quadTo(4f, 20f, 5.8f, 20f); lineTo(16.2f, 20f)
                // Checkmark inside card
                moveTo(9.8f, 10.8f); lineTo(12f, 13f); lineTo(16.2f, 8.4f)
            }
        }
    }

    val Replay10: ImageVector by lazy {
        roundedIcon("Replay10") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 5.8f); lineTo(7f, 8.8f); lineTo(11f, 11.8f)
                moveTo(12f, 5f)
                arcTo(7f, 7f, 0f, true, true, 5.2f, 13.8f)
            }
        }
    }

    val Forward10: ImageVector by lazy {
        roundedIcon("Forward10") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13f, 5.8f); lineTo(17f, 8.8f); lineTo(13f, 11.8f)
                moveTo(12f, 5f)
                arcTo(7f, 7f, 0f, true, false, 18.8f, 13.8f)
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        roundedIcon("SkipNext") {
            path(fill = stroke) {
                moveTo(5.5f, 5.5f); lineTo(14.5f, 12f); lineTo(5.5f, 18.5f); close()
                moveTo(16.5f, 5.5f); lineTo(19f, 5.5f); lineTo(19f, 18.5f); lineTo(16.5f, 18.5f); close()
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        roundedIcon("Bookmark") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 4f); lineTo(17.8f, 4f)
                quadTo(19f, 4f, 19f, 5.2f); lineTo(19f, 19.8f)
                lineTo(12f, 15.2f); lineTo(5f, 19.8f)
                lineTo(5f, 5.2f); quadTo(5f, 4f, 6.2f, 4f); close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        roundedIcon("BookmarkFilled") {
            path(fill = stroke) {
                moveTo(6.2f, 4f); lineTo(17.8f, 4f)
                quadTo(19f, 4f, 19f, 5.2f); lineTo(19f, 19.8f)
                lineTo(12f, 15.2f); lineTo(5f, 19.8f)
                lineTo(5f, 5.2f); quadTo(5f, 4f, 6.2f, 4f); close()
            }
        }
    }

    val Heart: ImageVector by lazy {
        roundedIcon("Heart") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 20.2f)
                curveTo(12f, 20.2f, 4f, 15.1f, 4f, 9.2f)
                curveTo(4f, 6.4f, 6.1f, 4.4f, 8.6f, 4.4f)
                curveTo(10.1f, 4.4f, 11.4f, 5.2f, 12f, 6.3f)
                curveTo(12.6f, 5.2f, 13.9f, 4.4f, 15.4f, 4.4f)
                curveTo(17.9f, 4.4f, 20f, 6.4f, 20f, 9.2f)
                curveTo(20f, 15.1f, 12f, 20.2f, 12f, 20.2f)
                close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        roundedIcon("HeartFilled") {
            path(fill = stroke) {
                moveTo(12f, 20.2f)
                curveTo(12f, 20.2f, 4f, 15.1f, 4f, 9.2f)
                curveTo(4f, 6.4f, 6.1f, 4.4f, 8.6f, 4.4f)
                curveTo(10.1f, 4.4f, 11.4f, 5.2f, 12f, 6.3f)
                curveTo(12.6f, 5.2f, 13.9f, 4.4f, 15.4f, 4.4f)
                curveTo(17.9f, 4.4f, 20f, 6.4f, 20f, 9.2f)
                curveTo(20f, 15.1f, 12f, 20.2f, 12f, 20.2f)
                close()
            }
        }
    }

    val Pin: ImageVector by lazy {
        roundedIcon("Pin") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 4f); lineTo(15f, 4f)
                lineTo(14.5f, 10f); lineTo(17.5f, 13f)
                lineTo(17.5f, 14.5f); lineTo(6.5f, 14.5f)
                lineTo(6.5f, 13f); lineTo(9.5f, 10f); close()
                moveTo(12f, 14.5f); lineTo(12f, 20.5f)
            }
        }
    }

    val PinFilled: ImageVector by lazy {
        roundedIcon("PinFilled") {
            path(fill = stroke) {
                moveTo(9f, 4f); lineTo(15f, 4f)
                lineTo(14.5f, 10f); lineTo(17.5f, 13f)
                lineTo(17.5f, 14.5f); lineTo(6.5f, 14.5f)
                lineTo(6.5f, 13f); lineTo(9.5f, 10f); close()
            }
            path(stroke = stroke, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 14.2f); lineTo(12f, 20.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        roundedIcon("Share") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15.2f, 6.4f); lineTo(8.8f, 10.6f)
                moveTo(8.8f, 13.4f); lineTo(15.2f, 17.6f)
            }
            path(fill = stroke) {
                moveTo(20.2f, 5.2f); arcTo(2.4f, 2.4f, 0f, true, true, 15.4f, 5.2f); arcTo(2.4f, 2.4f, 0f, true, true, 20.2f, 5.2f); close()
                moveTo(9.0f, 12.0f); arcTo(2.4f, 2.4f, 0f, true, true, 4.2f, 12.0f); arcTo(2.4f, 2.4f, 0f, true, true, 9.0f, 12.0f); close()
                moveTo(20.2f, 18.8f); arcTo(2.4f, 2.4f, 0f, true, true, 15.4f, 18.8f); arcTo(2.4f, 2.4f, 0f, true, true, 20.2f, 18.8f); close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        roundedIcon("Refresh") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, true, true, 17f, 6.4f)
                moveTo(17f, 3.5f); lineTo(17f, 6.8f); lineTo(20.3f, 6.8f)
            }
        }
    }

    val Download: ImageVector by lazy {
        roundedIcon("Download") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4.5f); lineTo(12f, 15f)
                moveTo(7.5f, 10.8f); lineTo(12f, 15.2f); lineTo(16.5f, 10.8f)
                moveTo(5f, 19.2f); lineTo(19f, 19.2f)
            }
        }
    }

    val Check: ImageVector by lazy {
        roundedIcon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.2f, 12.6f); lineTo(9.8f, 17.2f); lineTo(18.8f, 7.6f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        roundedIcon("ChevronLeft") {
            path(stroke = stroke, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.5f, 6.2f); lineTo(8.8f, 12f); lineTo(14.5f, 17.8f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        roundedIcon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 6.2f); lineTo(15.2f, 12f); lineTo(9.5f, 17.8f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        roundedIcon("ChevronDown") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 9.5f); lineTo(12f, 15.2f); lineTo(17.8f, 9.5f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        roundedIcon("ChevronUp") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.2f, 14.5f); lineTo(12f, 8.8f); lineTo(17.8f, 14.5f)
            }
        }
    }

    val Server: ImageVector by lazy {
        roundedIcon("Server") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 5f); lineTo(19f, 5f); quadTo(20f, 5f, 20f, 6f); lineTo(20f, 9f); quadTo(20f, 10f, 19f, 10f); lineTo(5f, 10f); quadTo(4f, 10f, 4f, 9f); lineTo(4f, 6f); quadTo(4f, 5f, 5f, 5f); close()
                moveTo(5f, 14f); lineTo(19f, 14f); quadTo(20f, 14f, 20f, 15f); lineTo(20f, 18f); quadTo(20f, 19f, 19f, 19f); lineTo(5f, 19f); quadTo(4f, 19f, 4f, 18f); lineTo(4f, 15f); quadTo(4f, 14f, 5f, 14f); close()
                moveTo(7.5f, 7.5f); lineTo(7.6f, 7.5f)
                moveTo(7.5f, 16.5f); lineTo(7.6f, 16.5f)
            }
        }
    }

    val Subtitles: ImageVector by lazy {
        roundedIcon("Subtitles") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 5.5f); lineTo(19f, 5.5f); quadTo(20.5f, 5.5f, 20.5f, 7f); lineTo(20.5f, 17f); quadTo(20.5f, 18.5f, 19f, 18.5f); lineTo(5f, 18.5f); quadTo(3.5f, 18.5f, 3.5f, 17f); lineTo(3.5f, 7f); quadTo(3.5f, 5.5f, 5f, 5.5f); close()
                moveTo(7f, 11.5f); lineTo(11f, 11.5f)
                moveTo(13.5f, 11.5f); lineTo(17f, 11.5f)
                moveTo(7f, 15f); lineTo(13f, 15f)
                moveTo(15.2f, 15f); lineTo(17f, 15f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        roundedIcon("Trash") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 7f); lineTo(19.5f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
                moveTo(6.8f, 7f); lineTo(7.6f, 19.5f); lineTo(16.4f, 19.5f); lineTo(17.2f, 7f)
            }
        }
    }

    val Fullscreen: ImageVector by lazy {
        roundedIcon("Fullscreen") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 9f); lineTo(4.5f, 5.5f); quadTo(4.5f, 4.5f, 5.5f, 4.5f); lineTo(9f, 4.5f)
                moveTo(15f, 4.5f); lineTo(18.5f, 4.5f); quadTo(19.5f, 4.5f, 19.5f, 5.5f); lineTo(19.5f, 9f)
                moveTo(19.5f, 15f); lineTo(19.5f, 18.5f); quadTo(19.5f, 19.5f, 18.5f, 19.5f); lineTo(15f, 19.5f)
                moveTo(9f, 19.5f); lineTo(5.5f, 19.5f); quadTo(4.5f, 19.5f, 4.5f, 18.5f); lineTo(4.5f, 15f)
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        roundedIcon("SkipPrevious") {
            path(fill = stroke) {
                moveTo(5f, 5.5f); lineTo(7.5f, 5.5f); lineTo(7.5f, 18.5f); lineTo(5f, 18.5f); close()
                moveTo(18.5f, 5.5f); lineTo(9.5f, 12f); lineTo(18.5f, 18.5f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        roundedIcon("Lock") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 11f); lineTo(17.5f, 11f); quadTo(19f, 11f, 19f, 12.5f); lineTo(19f, 19f); quadTo(19f, 20.5f, 17.5f, 20.5f); lineTo(6.5f, 20.5f); quadTo(5f, 20.5f, 5f, 19f); lineTo(5f, 12.5f); quadTo(5f, 11f, 6.5f, 11f); close()
                moveTo(8.5f, 11f); lineTo(8.5f, 7.8f); arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 7.8f); lineTo(15.5f, 11f)
            }
        }
    }

    val LockOpen: ImageVector by lazy {
        roundedIcon("LockOpen") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 11f); lineTo(17.5f, 11f); quadTo(19f, 11f, 19f, 12.5f); lineTo(19f, 19f); quadTo(19f, 20.5f, 17.5f, 20.5f); lineTo(6.5f, 20.5f); quadTo(5f, 20.5f, 5f, 19f); lineTo(5f, 12.5f); quadTo(5f, 11f, 6.5f, 11f); close()
                moveTo(8.5f, 11f); lineTo(8.5f, 7.8f); arcTo(3.5f, 3.5f, 0f, true, true, 15.2f, 6.5f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        roundedIcon("Brightness") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8.2f); arcTo(3.8f, 3.8f, 0f, true, true, 11.99f, 8.2f); close()
                moveTo(12f, 3.2f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 20.8f)
                moveTo(3.2f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(20.8f, 12f)
                moveTo(5.8f, 5.8f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.2f, 18.2f)
                moveTo(18.2f, 5.8f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.8f, 18.2f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        roundedIcon("VolumeUp") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 9.5f); lineTo(8f, 9.5f); lineTo(12.5f, 5.5f); lineTo(12.5f, 18.5f); lineTo(8f, 14.5f); lineTo(4.5f, 14.5f); close()
                moveTo(15.8f, 9f); arcTo(4f, 4f, 0f, false, true, 15.8f, 15f)
                moveTo(18.5f, 6.5f); arcTo(7.5f, 7.5f, 0f, false, true, 18.5f, 17.5f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        roundedIcon("VolumeOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 9.5f); lineTo(8f, 9.5f); lineTo(12.5f, 5.5f); lineTo(12.5f, 18.5f); lineTo(8f, 14.5f); lineTo(4.5f, 14.5f); close()
                moveTo(15.5f, 9.5f); lineTo(20f, 14.5f)
                moveTo(20f, 9.5f); lineTo(15.5f, 14.5f)
            }
        }
    }

    val AspectRatio: ImageVector by lazy {
        roundedIcon("AspectRatio") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 6f); lineTo(19.5f, 6f); quadTo(21f, 6f, 21f, 7.5f); lineTo(21f, 16.5f); quadTo(21f, 18f, 19.5f, 18f); lineTo(4.5f, 18f); quadTo(3f, 18f, 3f, 16.5f); lineTo(3f, 7.5f); quadTo(3f, 6f, 4.5f, 6f); close()
                moveTo(6.5f, 11.5f); lineTo(6.5f, 9f); lineTo(9f, 9f)
                moveTo(17.5f, 12.5f); lineTo(17.5f, 15f); lineTo(15f, 15f)
            }
        }
    }

    val FullscreenExit: ImageVector by lazy {
        roundedIcon("FullscreenExit") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 4.5f); lineTo(9f, 9f); lineTo(4.5f, 9f)
                moveTo(19.5f, 9f); lineTo(15f, 9f); lineTo(15f, 4.5f)
                moveTo(15f, 19.5f); lineTo(15f, 15f); lineTo(19.5f, 15f)
                moveTo(4.5f, 15f); lineTo(9f, 15f); lineTo(9f, 19.5f)
            }
        }
    }

    val Info: ImageVector by lazy {
        roundedIcon("Info") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
                moveTo(12f, 11f); lineTo(12f, 16.2f)
                moveTo(12f, 7.6f); lineTo(12f, 7.9f)
            }
        }
    }

    val LibraryShelf: ImageVector by lazy {
        roundedIcon("LibraryShelf") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Three rounded vertical book/shelf spines representing a full anime library
                moveTo(4.5f, 5.5f); lineTo(7.5f, 5.5f); quadTo(8.3f, 5.5f, 8.3f, 6.3f); lineTo(8.3f, 18.7f); quadTo(8.3f, 19.5f, 7.5f, 19.5f); lineTo(4.5f, 19.5f); quadTo(3.7f, 19.5f, 3.7f, 18.7f); lineTo(3.7f, 6.3f); quadTo(3.7f, 5.5f, 4.5f, 5.5f); close()
                moveTo(10.8f, 4.5f); lineTo(13.6f, 4.5f); quadTo(14.4f, 4.5f, 14.4f, 5.3f); lineTo(14.4f, 18.7f); quadTo(14.4f, 19.5f, 13.6f, 19.5f); lineTo(10.8f, 19.5f); quadTo(10f, 19.5f, 10f, 18.7f); lineTo(10f, 5.3f); quadTo(10f, 4.5f, 10.8f, 4.5f); close()
                moveTo(16.6f, 6.2f); lineTo(19.9f, 5.5f); lineTo(21f, 18.4f); lineTo(17.7f, 19.1f); close()
            }
        }
    }

    val History: ImageVector by lazy {
        roundedIcon("History") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.2f, 12f)
                arcTo(7.8f, 7.8f, 0f, true, true, 6.5f, 17.5f)
                moveTo(4.2f, 7.2f); lineTo(4.2f, 12f); lineTo(8.5f, 12f)
                moveTo(12f, 7.8f); lineTo(12f, 12.2f); lineTo(15f, 14f)
            }
        }
    }

    /** Horizontal reorder/list lines icon for Edit Home (not a filter/slider icon). */
    val ReorderList: ImageVector by lazy {
        roundedIcon("ReorderList") {
            path(stroke = stroke, strokeLineWidth = 1.95f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6.5f); lineTo(20f, 6.5f)
                moveTo(4f, 12f); lineTo(16f, 12f)
                moveTo(4f, 17.5f); lineTo(20f, 17.5f)
            }
        }
    }

    val DragHandle: ImageVector by lazy {
        roundedIcon("DragHandle") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 9f); lineTo(18f, 9f)
                moveTo(6f, 15f); lineTo(18f, 15f)
            }
        }
    }

    val DataStats: ImageVector by lazy {
        roundedIcon("DataStats") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f); lineTo(20f, 20f)
                moveTo(7f, 16f); lineTo(7f, 11f)
                moveTo(12f, 16f); lineTo(12f, 6f)
                moveTo(17f, 16f); lineTo(17f, 9f)
            }
        }
    }

    val MoreVertical: ImageVector by lazy {
        roundedIcon("MoreVertical") {
            path(fill = stroke) {
                moveTo(12f, 5.2f); arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 5.2f); close()
                moveTo(12f, 10.5f); arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 10.5f); close()
                moveTo(12f, 15.8f); arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 15.8f); close()
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        roundedIcon("CheckCircle") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f); close()
                moveTo(8.4f, 12.2f); lineTo(11f, 14.8f); lineTo(15.8f, 9.4f)
            }
        }
    }

    val CircleOutline: ImageVector by lazy {
        roundedIcon("CircleOutline") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.8f); arcTo(8.2f, 8.2f, 0f, true, true, 11.99f, 3.8f); close()
            }
        }
    }

    val Sparkle: ImageVector by lazy {
        roundedIcon("Sparkle") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); lineTo(14.1f, 9.9f); lineTo(20.5f, 12f); lineTo(14.1f, 14.1f); lineTo(12f, 20.5f); lineTo(9.9f, 14.1f); lineTo(3.5f, 12f); lineTo(9.9f, 9.9f); close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        roundedIcon("Bell") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 15.5f); lineTo(18f, 10.5f)
                arcTo(6f, 6f, 0f, true, false, 6f, 10.5f)
                lineTo(6f, 15.5f); lineTo(4f, 17.5f); lineTo(20f, 17.5f); close()
                moveTo(10f, 19.5f); arcTo(2f, 2f, 0f, false, false, 14f, 19.5f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        roundedIcon("Clock") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.8f); arcTo(8.2f, 8.2f, 0f, true, true, 11.99f, 3.8f); close()
                moveTo(12f, 7.6f); lineTo(12f, 12.2f); lineTo(15.2f, 14f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        roundedIcon("Flame") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.2f)
                curveTo(14.5f, 6.4f, 18.2f, 8.6f, 18.2f, 13.6f)
                arcTo(6.2f, 6.2f, 0f, true, true, 5.8f, 13.6f)
                curveTo(5.8f, 11.4f, 6.8f, 9.7f, 8.1f, 8.5f)
                curveTo(8.0f, 10.3f, 8.9f, 11.1f, 9.7f, 11.1f)
                curveTo(10.6f, 11.1f, 10.2f, 7.6f, 12f, 3.2f)
                close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        roundedIcon("Calendar") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 6f); lineTo(18.5f, 6f)
                quadTo(20f, 6f, 20f, 7.5f); lineTo(20f, 18.5f)
                quadTo(20f, 20f, 18.5f, 20f); lineTo(5.5f, 20f)
                quadTo(4f, 20f, 4f, 18.5f); lineTo(4f, 7.5f)
                quadTo(4f, 6f, 5.5f, 6f); close()
                moveTo(4f, 10f); lineTo(20f, 10f)
                moveTo(8.2f, 3.8f); lineTo(8.2f, 6.2f)
                moveTo(15.8f, 3.8f); lineTo(15.8f, 6.2f)
                moveTo(8.5f, 14f); lineTo(10f, 14f)
                moveTo(14f, 14f); lineTo(15.5f, 14f)
            }
        }
    }

    val Star: ImageVector by lazy {
        roundedIcon("Star") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.6f)
                lineTo(14.55f, 8.75f); lineTo(20.2f, 9.55f)
                lineTo(16.1f, 13.55f); lineTo(17.05f, 19.2f)
                lineTo(12f, 16.5f); lineTo(6.95f, 19.2f)
                lineTo(7.9f, 13.55f); lineTo(3.8f, 9.55f)
                lineTo(9.45f, 8.75f); close()
            }
        }
    }

    val Compass: ImageVector by lazy {
        roundedIcon("Compass") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f); close()
                moveTo(15.4f, 8.6f); lineTo(13.6f, 13.6f); lineTo(8.6f, 15.4f); lineTo(10.4f, 10.4f); close()
            }
        }
    }

    val Clapperboard: ImageVector by lazy {
        roundedIcon("Clapperboard") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 9.5f); lineTo(19.5f, 9.5f)
                lineTo(19.5f, 18.2f); quadTo(19.5f, 19.5f, 18.2f, 19.5f)
                lineTo(5.8f, 19.5f); quadTo(4.5f, 19.5f, 4.5f, 18.2f); close()
                moveTo(4.5f, 9.5f); lineTo(5.5f, 5.5f); lineTo(19f, 5.5f); lineTo(19.5f, 9.5f)
                moveTo(9.2f, 5.5f); lineTo(7.8f, 9.5f)
                moveTo(14.6f, 5.5f); lineTo(13.2f, 9.5f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        roundedIcon("EyeOff") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); lineTo(20f, 20f)
                moveTo(9.9f, 9.9f); arcTo(3f, 3f, 0f, false, false, 14.1f, 14.1f)
                moveTo(10.7f, 5.3f); curveTo(14.8f, 4.6f, 18.8f, 7.6f, 21f, 12f)
                curveTo(20.1f, 13.7f, 18.9f, 15.2f, 17.5f, 16.3f)
                moveTo(6.6f, 6.9f); curveTo(5f, 8.1f, 3.8f, 9.9f, 3f, 12f)
                curveTo(5.2f, 16.4f, 9.2f, 19.4f, 13.3f, 18.7f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        roundedIcon("Eye") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f)
                curveTo(5.2f, 7.4f, 8.5f, 5.2f, 12f, 5.2f)
                curveTo(15.5f, 5.2f, 18.8f, 7.4f, 21f, 12f)
                curveTo(18.8f, 16.6f, 15.5f, 18.8f, 12f, 18.8f)
                curveTo(8.5f, 18.8f, 5.2f, 16.6f, 3f, 12f); close()
                moveTo(12f, 9f); arcTo(3f, 3f, 0f, true, true, 11.99f, 9f); close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        roundedIcon("Plus") {
            path(stroke = stroke, strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        roundedIcon("Shuffle") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(7.6f, 7f)
                curveTo(10.8f, 7f, 12.6f, 17f, 15.8f, 17f); lineTo(20f, 17f)
                moveTo(17.2f, 14.2f); lineTo(20f, 17f); lineTo(17.2f, 19.8f)
                moveTo(4f, 17f); lineTo(7.6f, 17f)
                curveTo(10.8f, 17f, 12.6f, 7f, 15.8f, 7f); lineTo(20f, 7f)
                moveTo(17.2f, 4.2f); lineTo(20f, 7f); lineTo(17.2f, 9.8f)
            }
        }
    }

    val Filter: ImageVector by lazy {
        roundedIcon("Filter") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5.5f); lineTo(20f, 5.5f)
                lineTo(14f, 12.6f); lineTo(14f, 18.2f)
                lineTo(10f, 20f); lineTo(10f, 12.6f)
                close()
            }
        }
    }
}
