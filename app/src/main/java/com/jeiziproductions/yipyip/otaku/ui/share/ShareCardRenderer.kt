package com.jeiziproductions.yipyip.otaku.ui.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.core.share.ShareAnimeItem
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardFormat
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardLogic
import com.jeiziproductions.yipyip.otaku.core.share.ShelfShareCardRequest
import com.jeiziproductions.yipyip.otaku.core.share.ShelfTemplate
import com.jeiziproductions.yipyip.otaku.core.share.SingleAnimeTemplate
import com.jeiziproductions.yipyip.otaku.core.share.SingleShareCardRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Shared high-resolution Android Canvas renderer and exporter for both:
 * - Phase 1: Single-anime recommendation cards (1080x1920 Story / 1080x1350 Post)
 * - Phase 2: My Anime Shelf multi-poster cards (1080x1920 Story / 1080x1350 Post)
 *
 * Keeps chrome/branding strictly monochrome AMOLED while preserving original anime poster colors.
 */
object ShareCardRenderer {

    private const val COLOR_BG = 0xFF000000.toInt()
    private const val COLOR_SURFACE = 0xFF141416.toInt()
    private const val COLOR_ELEVATED = 0xFF202024.toInt()
    private const val COLOR_BORDER = 0xFF333338.toInt()
    private const val COLOR_BORDER_STRONG = 0xFF4A4A52.toInt()
    private const val COLOR_TEXT_PRIMARY = 0xFFF5F5F5.toInt()
    private const val COLOR_TEXT_SECONDARY = 0xFFA3A3A8.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF68686D.toInt()
    private const val COLOR_WATERMARK = 0x12FFFFFF

    fun renderSingle(
        context: Context,
        request: SingleShareCardRequest,
        posterBitmap: Bitmap?
    ): Bitmap {
        val w = request.format.widthPx
        val h = request.format.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(COLOR_BG)

        val isStory = request.format == ShareCardFormat.STORY
        val logo = loadBrandLogoBitmap(context, 64)
        val cleanQuote = ShareCardLogic.sanitizeRecommendationText(request.recommendationText)
        val meta = ShareCardLogic.formatMetadataLine(request.anime)

        when (request.template) {
            SingleAnimeTemplate.SPOTLIGHT -> drawSpotlightSingle(canvas, w, h, isStory, request.anime, posterBitmap, meta, cleanQuote, logo)
            SingleAnimeTemplate.EDITORIAL -> drawEditorialSingle(canvas, w, h, isStory, request.anime, posterBitmap, meta, cleanQuote, logo)
            SingleAnimeTemplate.MINIMAL -> drawMinimalSingle(canvas, w, h, isStory, request.anime, posterBitmap, meta, cleanQuote, logo)
        }
        return bitmap
    }

    fun renderShelf(
        context: Context,
        request: ShelfShareCardRequest,
        posterMap: Map<String, Bitmap?>
    ): Bitmap {
        val w = request.format.widthPx
        val h = request.format.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(COLOR_BG)

        val isStory = request.format == ShareCardFormat.STORY
        val logo = loadBrandLogoBitmap(context, 60)
        val heading = ShareCardLogic.sanitizeShelfHeading(request.heading)
        val items = request.items.take(ShareCardLogic.MAX_SHELF_ITEMS)

        when (request.template) {
            ShelfTemplate.MY_TOP_PICKS -> drawTopPicksShelf(canvas, w, h, isStory, heading, request.sourceLabel, items, posterMap, logo)
            ShelfTemplate.MY_OTAKU_SHELF -> drawOtakuShelf(canvas, w, h, isStory, heading, request.sourceLabel, items, posterMap, logo)
            ShelfTemplate.ANIME_COLLECTION -> drawCollectionShelf(canvas, w, h, isStory, heading, request.sourceLabel, items, posterMap, logo)
        }
        return bitmap
    }

    private fun drawSpotlightSingle(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        item: ShareAnimeItem,
        poster: Bitmap?,
        meta: String,
        quote: String,
        logo: Bitmap?
    ) {
        // Subtle monochrome background frame
        val cardMargin = 54f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SURFACE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val frame = RectF(cardMargin, cardMargin, w - cardMargin, h - cardMargin)
        canvas.drawRoundRect(frame, 44f, 44f, bgPaint)
        canvas.drawRoundRect(frame, 44f, 44f, borderPaint)

        // Top subtle label
        val pad = 104f
        val labelY = if (isStory) 142f else 118f
        drawSingleLineText(canvas, "ANIME RECOMMENDATION", pad, labelY, 24f, COLOR_TEXT_MUTED, true, letterSpacing = 0.14f)

        // Large poster dominant centerpiece
        val posterTop = if (isStory) 196f else 160f
        val posterW = w - pad * 2f
        val maxPosterH = if (isStory) 1040f else 690f
        val posterH = minOf(posterW * 1.42f, maxPosterH)
        val actualPosterW = posterH / 1.42f
        val posterLeft = (w - actualPosterW) / 2f
        val posterRect = RectF(posterLeft, posterTop, posterLeft + actualPosterW, posterTop + posterH)
        drawPosterBox(canvas, posterRect, poster, item.title, radius = 34f)

        // Title + Metadata + Quote
        var cursorY = posterRect.bottom + if (isStory) 68f else 48f
        val titleSize = if (isStory) 58f else 48f
        cursorY += drawMultilineText(
            canvas, item.title, pad, cursorY, (w - pad * 2).toInt(),
            titleSize, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2, align = Layout.Alignment.ALIGN_CENTER
        )
        if (meta.isNotBlank()) {
            cursorY += 18f
            cursorY += drawMultilineText(
                canvas, meta, pad, cursorY, (w - pad * 2).toInt(),
                26f, COLOR_TEXT_SECONDARY, bold = false, maxLines = 1, align = Layout.Alignment.ALIGN_CENTER
            )
        }
        if (quote.isNotBlank()) {
            cursorY += if (isStory) 42f else 28f
            drawMultilineText(
                canvas, "“$quote”", pad + 18f, cursorY, (w - (pad + 18f) * 2).toInt(),
                if (isStory) 34f else 29f, COLOR_TEXT_PRIMARY, bold = false, italic = true, maxLines = 3,
                align = Layout.Alignment.ALIGN_CENTER
            )
        }

        // Bottom Yipyip branding
        drawBrandFooter(canvas, w, h - if (isStory) 128f else 108f, logo, centered = true)
    }

    private fun drawEditorialSingle(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        item: ShareAnimeItem,
        poster: Bitmap?,
        meta: String,
        quote: String,
        logo: Bitmap?
    ) {
        val pad = 76f
        // Oversized subtle editorial numeral watermark
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WATERMARK
            textSize = if (isStory) 360f else 280f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("01", w - 34f, if (isStory) 330f else 260f, wmPaint)

        // Editorial Masthead
        var y = if (isStory) 138f else 108f
        drawSingleLineText(canvas, "MY ANIME PICK", pad, y, 26f, COLOR_TEXT_SECONDARY, true, letterSpacing = 0.16f)
        y += 28f
        drawHorizontalRule(canvas, pad, w - pad, y, COLOR_BORDER_STRONG, 2.5f)
        y += if (isStory) 48f else 34f

        // Title at top in editorial magazine style
        y += drawMultilineText(
            canvas, item.title, pad, y, (w - pad * 2).toInt(),
            if (isStory) 66f else 54f, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2
        )
        if (meta.isNotBlank()) {
            y += 16f
            y += drawMultilineText(canvas, meta, pad, y, (w - pad * 2).toInt(), 25f, COLOR_TEXT_SECONDARY, maxLines = 1)
        }
        y += if (isStory) 44f else 30f

        // Prominent offset poster + structured rule
        val maxPosterH = if (isStory) 980f else 660f
        val posterH = maxPosterH
        val posterW = minOf(posterH * 0.69f, w - pad * 2f)
        val posterRect = RectF(pad, y, pad + posterW, y + posterH)
        drawPosterBox(canvas, posterRect, poster, item.title, radius = 26f)

        // Right-edge minimal vertical accent rule on wider Story/Post space
        val sideLeft = posterRect.right + 36f
        if (w - pad - sideLeft > 120f) {
            drawHorizontalRule(canvas, sideLeft, w - pad, posterRect.top + 8f, COLOR_TEXT_PRIMARY, 4f)
            if (quote.isNotBlank()) {
                drawMultilineText(
                    canvas, "“$quote”", sideLeft, posterRect.top + 38f, (w - pad - sideLeft).toInt(),
                    28f, COLOR_TEXT_PRIMARY, italic = true, maxLines = 6
                )
            }
        } else if (quote.isNotBlank()) {
            drawMultilineText(
                canvas, "“$quote”", pad, posterRect.bottom + 36f, (w - pad * 2).toInt(),
                30f, COLOR_TEXT_PRIMARY, italic = true, maxLines = 3
            )
        }

        drawHorizontalRule(canvas, pad, w - pad, h - if (isStory) 168f else 136f, COLOR_BORDER, 1.5f)
        drawBrandFooter(canvas, w, h - if (isStory) 114f else 88f, logo, centered = false, leftPad = pad)
    }

    private fun drawMinimalSingle(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        item: ShareAnimeItem,
        poster: Bitmap?,
        meta: String,
        quote: String,
        logo: Bitmap?
    ) {
        val pad = 112f
        val posterW = if (isStory) 620f else 480f
        val posterH = posterW * 1.46f
        val posterTop = if (isStory) 240f else 148f
        val posterLeft = (w - posterW) / 2f
        val posterRect = RectF(posterLeft, posterTop, posterLeft + posterW, posterTop + posterH)
        drawPosterBox(canvas, posterRect, poster, item.title, radius = 24f)

        var y = posterRect.bottom + if (isStory) 80f else 52f
        drawHorizontalRule(canvas, w / 2f - 48f, w / 2f + 48f, y, COLOR_BORDER_STRONG, 2f)
        y += if (isStory) 48f else 34f

        y += drawMultilineText(
            canvas, item.title, pad, y, (w - pad * 2).toInt(),
            if (isStory) 54f else 46f, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2, align = Layout.Alignment.ALIGN_CENTER
        )
        if (meta.isNotBlank()) {
            y += 18f
            y += drawMultilineText(
                canvas, meta, pad, y, (w - pad * 2).toInt(),
                24f, COLOR_TEXT_MUTED, maxLines = 1, align = Layout.Alignment.ALIGN_CENTER
            )
        }
        if (quote.isNotBlank()) {
            y += if (isStory) 40f else 26f
            drawMultilineText(
                canvas, quote, pad, y, (w - pad * 2).toInt(),
                if (isStory) 30f else 26f, COLOR_TEXT_SECONDARY, maxLines = 3, align = Layout.Alignment.ALIGN_CENTER
            )
        }

        drawBrandFooter(canvas, w, h - if (isStory) 128f else 98f, logo, centered = true)
    }

    private fun drawTopPicksShelf(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        heading: String,
        sourceLabel: String,
        items: List<ShareAnimeItem>,
        posterMap: Map<String, Bitmap?>,
        logo: Bitmap?
    ) {
        val pad = 68f
        // Subtle editorial giant backdrop label
        val wm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WATERMARK
            textSize = 190f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SHELF", pad - 8f, if (isStory) 208f else 174f, wm)

        var y = if (isStory) 152f else 108f
        y += drawMultilineText(
            canvas, heading.uppercase(), pad, y, (w - pad * 2).toInt(),
            if (isStory) 64f else 54f, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2
        )
        val sub = sourceLabel.ifBlank { "An anime collection" }
        y += 10f
        y += drawMultilineText(canvas, sub, pad, y, (w - pad * 2).toInt(), 28f, COLOR_TEXT_SECONDARY, maxLines = 1)
        y += if (isStory) 54f else 34f

        val gridBottom = h - if (isStory) 190f else 148f
        drawPosterGrid(canvas, RectF(pad, y, w - pad, gridBottom), items, posterMap, isStory, showTitles = true, radius = 24f)

        drawBrandFooter(canvas, w, h - if (isStory) 110f else 84f, logo, centered = true)
    }

    private fun drawOtakuShelf(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        heading: String,
        sourceLabel: String,
        items: List<ShareAnimeItem>,
        posterMap: Map<String, Bitmap?>,
        logo: Bitmap?
    ) {
        val pad = 54f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SURFACE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(RectF(pad, pad, w - pad, h - pad), 44f, 44f, bgPaint)
        canvas.drawRoundRect(RectF(pad, pad, w - pad, h - pad), 44f, 44f, borderPaint)

        val innerPad = 94f
        var y = if (isStory) 136f else 108f
        drawSingleLineText(canvas, "MY OTAKU SHELF", innerPad, y, 22f, COLOR_TEXT_MUTED, true, letterSpacing = 0.14f)
        y += 40f
        y += drawMultilineText(
            canvas, heading, innerPad, y, (w - innerPad * 2).toInt(),
            if (isStory) 54f else 46f, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2
        )
        if (sourceLabel.isNotBlank()) {
            y += 10f
            y += drawMultilineText(canvas, sourceLabel, innerPad, y, (w - innerPad * 2).toInt(), 24f, COLOR_TEXT_SECONDARY, maxLines = 1)
        }
        y += if (isStory) 44f else 28f

        val gridBottom = h - if (isStory) 196f else 156f
        drawPosterGrid(canvas, RectF(innerPad, y, w - innerPad, gridBottom), items, posterMap, isStory, showTitles = true, radius = 22f)

        drawBrandFooter(canvas, w, h - if (isStory) 124f else 100f, logo, centered = true)
    }

    private fun drawCollectionShelf(
        canvas: Canvas,
        w: Int,
        h: Int,
        isStory: Boolean,
        heading: String,
        sourceLabel: String,
        items: List<ShareAnimeItem>,
        posterMap: Map<String, Bitmap?>,
        logo: Bitmap?
    ) {
        val pad = 80f
        var y = if (isStory) 126f else 92f
        drawBrandFooter(canvas, w, y, logo, centered = false, leftPad = pad)
        y += if (isStory) 88f else 66f
        drawHorizontalRule(canvas, pad, w - pad, y, COLOR_BORDER, 1.6f)
        y += if (isStory) 40f else 28f

        y += drawMultilineText(
            canvas, heading.uppercase(), pad, y, (w - pad * 2).toInt(),
            if (isStory) 56f else 48f, COLOR_TEXT_PRIMARY, bold = true, maxLines = 2
        )
        y += if (isStory) 44f else 30f

        val gridBottom = h - if (isStory) 186f else 142f
        drawPosterGrid(canvas, RectF(pad, y, w - pad, gridBottom), items, posterMap, isStory, showTitles = false, radius = 22f)

        drawHorizontalRule(canvas, pad, w - pad, h - if (isStory) 142f else 108f, COLOR_BORDER, 1.6f)
        val footerText = sourceLabel.ifBlank { "${items.size} selected anime" }
        drawSingleLineText(canvas, footerText, pad, h - if (isStory) 94f else 72f, 25f, COLOR_TEXT_SECONDARY, false)
    }

    private fun drawPosterGrid(
        canvas: Canvas,
        area: RectF,
        items: List<ShareAnimeItem>,
        posterMap: Map<String, Bitmap?>,
        isStory: Boolean,
        showTitles: Boolean,
        radius: Float
    ) {
        if (items.isEmpty()) return
        val cols = when {
            items.size == 1 -> 1
            items.size == 2 -> 2
            items.size == 4 -> 2
            isStory -> 2
            else -> 3
        }
        val rows = (items.size + cols - 1) / cols
        val gapX = 28f
        val gapY = if (showTitles) 34f else 24f
        val titleReserve = if (showTitles) 62f else 0f

        val cellW = (area.width() - gapX * (cols - 1)) / cols
        val maxPosterH = (area.height() - gapY * (rows - 1) - titleReserve * rows) / rows
        val posterH = minOf(cellW * 1.42f, maxPosterH).coerceAtLeast(100f)
        val actualPosterW = if (items.size == 1) minOf(cellW, posterH / 1.42f) else posterH / 1.42f
        val finalPosterW = minOf(cellW, actualPosterW)
        val totalGridH = rows * (posterH + titleReserve) + (rows - 1) * gapY
        val startY = area.top + ((area.height() - totalGridH) / 2f).coerceAtLeast(0f)

        items.forEachIndexed { idx, item ->
            val r = idx / cols
            val c = idx % cols
            val itemsInRow = if (r == rows - 1) items.size - r * cols else cols
            val rowTotalW = itemsInRow * finalPosterW + (itemsInRow - 1) * gapX
            val rowStartX = area.left + (area.width() - rowTotalW) / 2f
            val left = rowStartX + c * (finalPosterW + gapX)
            val top = startY + r * (posterH + titleReserve + gapY)
            val rect = RectF(left, top, left + finalPosterW, top + posterH)
            drawPosterBox(canvas, rect, posterMap[item.canonicalKey], item.title, radius)
            if (showTitles) {
                drawMultilineText(
                    canvas,
                    item.title,
                    left,
                    rect.bottom + 12f,
                    finalPosterW.toInt().coerceAtLeast(60),
                    21f,
                    COLOR_TEXT_PRIMARY,
                    bold = false,
                    maxLines = 2,
                    align = Layout.Alignment.ALIGN_CENTER
                )
            }
        }
    }

    private fun drawPosterBox(
        canvas: Canvas,
        rect: RectF,
        poster: Bitmap?,
        title: String,
        radius: Float
    ) {
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val save = canvas.save()
        canvas.clipPath(clipPath)
        if (poster != null) {
            val srcW = poster.width.toFloat()
            val srcH = poster.height.toFloat()
            val scale = maxOf(rect.width() / srcW, rect.height() / srcH)
            val cropW = rect.width() / scale
            val cropH = rect.height() / scale
            val srcLeft = ((srcW - cropW) / 2f).toInt().coerceAtLeast(0)
            val srcTop = ((srcH - cropH) / 2f).toInt().coerceAtLeast(0)
            val srcRect = Rect(srcLeft, srcTop, (srcLeft + cropW).toInt().coerceAtMost(poster.width), (srcTop + cropH).toInt().coerceAtMost(poster.height))
            canvas.drawBitmap(poster, srcRect, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawColor(COLOR_ELEVATED)
            val initials = title.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = minOf(rect.width(), rect.height()) * 0.24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(initials.ifBlank { "YO" }, rect.centerX(), rect.centerY() + paint.textSize / 3f, paint)
        }
        canvas.restoreToCount(save)

        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER_STRONG
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )
    }

    private fun drawBrandFooter(
        canvas: Canvas,
        canvasW: Int,
        centerY: Float,
        logo: Bitmap?,
        centered: Boolean,
        leftPad: Float = 0f
    ) {
        val text = "Yipyip Otaku"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val logoSize = 36f
        val gap = 14f
        val textW = textPaint.measureText(text)
        val totalW = (if (logo != null) logoSize + gap else 0f) + textW
        var startX = if (centered) (canvasW - totalW) / 2f else leftPad
        if (logo != null) {
            val dest = RectF(startX, centerY - logoSize / 2f, startX + logoSize, centerY + logoSize / 2f)
            canvas.drawBitmap(logo, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            startX += logoSize + gap
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(text, startX, centerY - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawHorizontalRule(canvas: Canvas, startX: Float, endX: Float, y: Float, color: Int, width: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(startX, y, endX, y, paint)
    }

    private fun drawSingleLineText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        sizePx: Float,
        color: Int,
        bold: Boolean,
        letterSpacing: Float = 0f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            this.letterSpacing = letterSpacing
        }
        canvas.drawText(text, x, y, paint)
    }

    private fun drawMultilineText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Int,
        sizePx: Float,
        color: Int,
        bold: Boolean = false,
        italic: Boolean = false,
        maxLines: Int = 2,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        if (maxWidth <= 0 || text.isBlank()) return 0f
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, style)
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxWidth)
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()
        val save = canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restoreToCount(save)
        return layout.height.toFloat()
    }

    private fun loadBrandLogoBitmap(context: Context, sizePx: Int): Bitmap? {
        return runCatching {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_yipyip_otaku) ?: return null
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(c)
            bmp
        }.getOrNull()
    }
}

/**
 * Handles background poster fetching, PNG encoding, MediaStore Gallery saving (API 29+),
 * and secure FileProvider Android Sharesheet launching.
 */
object ShareCardExporter {

    suspend fun loadPosterBitmap(
        okHttpClient: OkHttpClient,
        url: String?
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isNullOrBlank()) return@withContext null
        runCatching {
            val req = Request.Builder().url(url).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body.bytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1800) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        }.getOrNull()
    }

    suspend fun encodePng(bitmap: Bitmap): ByteArray = withContext(Dispatchers.Default) {
        ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
    }

    /**
     * Saves PNG into `Pictures/Yipyip Otaku` via scoped MediaStore (Android 10+).
     * Returns `Result.success(true)` on save; on API 26–28 callers should use ACTION_CREATE_DOCUMENT.
     */
    suspend fun saveToGalleryMediaStore(
        context: Context,
        pngBytes: ByteArray,
        fileName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Yipyip Otaku")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create Gallery entry.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(pngBytes)
                    out.flush()
                } ?: error("Could not open Gallery output stream.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        }
    }

    /**
     * Writes PNG into `cacheDir/share_cards/` and launches Android Sharesheet using FileProvider.
     */
    suspend fun shareViaSharesheet(
        context: Context,
        pngBytes: ByteArray,
        fileName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
            // Prune stale temp files older than 1 hour without invalidating active shares
            val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
            dir.listFiles()?.forEach { f ->
                if (f.lastModified() < cutoff) runCatching { f.delete() }
            }
            val target = File(dir, fileName)
            FileOutputStream(target).use { out ->
                out.write(pngBytes)
                out.flush()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share with").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }
}
