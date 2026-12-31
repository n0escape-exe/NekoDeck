package com.noescape.nekodeck.ui.component.share

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class ShareVideoFormat(
    val label: String,
    val width: Int,
    val height: Int,
) {
    SQUARE("1:1 Square", 1080, 1080),
    STORY("9:16 Story", 1080, 1920),
    WIDE("16:9 Wide", 1920, 1080),
}

data class ShareVideoLine(
    val text: String,
    val startMs: Long?,
    val endMs: Long?,
)

data class LensVideoConfig(
    val songId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val lines: List<ShareVideoLine>,
    val artwork: Bitmap?,
    val format: ShareVideoFormat,
    val durationMs: Long,
    val accentColor: Int,
    val glowColor: Int,
)

/**
 * Pure Canvas renderer for the Lens Liquid Glass music + lyrics share video card.
 * Designed to run efficiently inside a Media3 BitmapOverlay on the export GL thread
 * as well as in the live preview dialog.
 */
class LensLyricsVideoRenderer(
    private val config: LensVideoConfig,
) {
    val width: Int = config.format.width
    val height: Int = config.format.height

    private val barCount = 48
    private val barHeights: FloatArray = generateWaveform(config.songId.hashCode(), barCount)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val cardInnerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(26, 255, 255, 255)
        strokeWidth = 1.4f
    }
    private val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val artBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = Color.argb(56, 255, 255, 255)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 255, 255, 255)
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 46f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(168, 255, 255, 255)
        textSize = 26f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(145, 255, 255, 255)
        textSize = 20f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    private val lyricActivePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 31f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val lyricDimPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(92, 255, 255, 255)
        textSize = 25f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val shelfLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(122, 255, 255, 255)
        textSize = 19f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private val rect = RectF()
    private val clipPath = Path()
    private val shaderMatrix = Matrix()
    private val artworkShader: BitmapShader? =
        config.artwork?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }

    fun render(canvas: Canvas, elapsedMs: Long) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dur = config.durationMs.coerceAtLeast(1L)
        val progress = (elapsedMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

        // 1. Deep near-black canvas
        canvas.drawColor(Color.rgb(6, 4, 5))

        // 2. Ambient radial glow echoing album cover (upper-left hero glow + subtle right balance)
        val cardW =
            when (config.format) {
                ShareVideoFormat.WIDE -> w * 0.84f
                ShareVideoFormat.STORY -> w * 0.88f
                ShareVideoFormat.SQUARE -> w * 0.88f
            }
        val cardH =
            when (config.format) {
                ShareVideoFormat.WIDE -> h * 0.74f
                ShareVideoFormat.STORY -> cardW * 1.18f
                ShareVideoFormat.SQUARE -> cardW * 0.80f
            }
        val cardLeft = (w - cardW) / 2f
        val cardTop = (h - cardH) / 2f
        val cardRight = cardLeft + cardW
        val cardBottom = cardTop + cardH
        val cardRadius = if (config.format == ShareVideoFormat.WIDE) 40f else 36f

        // 2. Animated orbital aurora glow echoing the album cover
        val orbitT = elapsedMs * 0.00055f
        val pulse = 0.90f + 0.10f * sin(elapsedMs * 0.0024f)
        val primaryGlow = ColorUtils.setAlphaComponent(config.glowColor, (185 * pulse).toInt().coerceIn(0, 232))
        val secondaryGlow = ColorUtils.setAlphaComponent(config.accentColor, (74 * pulse).toInt().coerceIn(0, 120))
        val glow1X = cardLeft + cardW * (0.18f + 0.10f * sin(orbitT))
        val glow1Y = cardTop + cardH * (0.14f + 0.08f * kotlin.math.cos(orbitT * 0.85f))
        val glow2X = cardRight - cardW * (0.14f + 0.11f * kotlin.math.cos(orbitT * 0.7f))
        val glow2Y = cardBottom - cardH * (0.12f + 0.09f * sin(orbitT * 1.1f))

        bgPaint.shader = RadialGradient(
            glow1X,
            glow1Y,
            maxOf(w, h) * 0.68f,
            intArrayOf(primaryGlow, ColorUtils.setAlphaComponent(config.glowColor, 68), Color.TRANSPARENT),
            floatArrayOf(0f, 0.44f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        bgPaint.shader = RadialGradient(
            glow2X,
            glow2Y,
            maxOf(w, h) * 0.54f,
            intArrayOf(secondaryGlow, ColorUtils.setAlphaComponent(config.accentColor, 20), Color.TRANSPARENT),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle atmospheric backdrop blur wash for vertical 9:16 stories & 16:9 widescreen (no cheesy top text!)
        if (config.format == ShareVideoFormat.STORY || config.format == ShareVideoFormat.WIDE) {
            val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    maxOf(w, h) * 0.78f,
                    Color.TRANSPARENT,
                    Color.argb(145, 0, 0, 0),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w, h, vignette)
        }

        // 3. Soft ambient outer shadow + smoked translucent Liquid Glass container
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 0, 0, 0)
        }
        rect.set(cardLeft + 10f, cardTop + 26f, cardRight - 10f, cardBottom + 24f)
        canvas.drawRoundRect(rect, cardRadius + 4f, cardRadius + 4f, shadowPaint)

        cardFillPaint.shader = LinearGradient(
            cardLeft,
            cardTop,
            cardRight,
            cardBottom,
            intArrayOf(
                Color.argb(192, 28, 22, 25),
                Color.argb(214, 15, 13, 17),
                Color.argb(228, 9, 8, 12),
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardFillPaint)

        // Subtle warm light bleed inside upper-left corner of the glass card + top glass sheen
        canvas.save()
        clipPath.reset()
        clipPath.addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        canvas.clipPath(clipPath)
        bgPaint.shader = RadialGradient(
            cardLeft + cardW * 0.20f,
            cardTop + cardH * 0.22f,
            cardW * 0.52f,
            intArrayOf(ColorUtils.setAlphaComponent(config.glowColor, 78), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(cardRect, bgPaint)

        // Specular drifting diagonal glass refraction sheen
        val sheenShift = (sin(elapsedMs * 0.0009f) * 0.18f)
        bgPaint.shader = LinearGradient(
            cardLeft + cardW * sheenShift,
            cardTop,
            cardRight + cardW * sheenShift,
            cardTop + cardH * 0.68f,
            intArrayOf(
                Color.argb(40, 255, 255, 255),
                Color.argb(16, 178, 228, 255),
                Color.TRANSPARENT,
                Color.argb(18, 255, 194, 220),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.24f, 0.48f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(cardRect, bgPaint)
        canvas.restore()

        // Delicate chromatic dispersion edge around the Liquid Glass card rim
        val cardChromaCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.argb(46, 98, 212, 255)
        }
        val cardChromaRose = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.argb(44, 255, 118, 152)
        }
        rect.set(cardLeft - 1.2f, cardTop - 0.8f, cardRight - 1.2f, cardBottom - 0.8f)
        canvas.drawRoundRect(rect, cardRadius, cardRadius, cardChromaCyan)
        rect.set(cardLeft + 1.2f, cardTop + 0.8f, cardRight + 1.2f, cardBottom + 0.8f)
        canvas.drawRoundRect(rect, cardRadius, cardRadius, cardChromaRose)

        // Specular 1px glass border (brightest along top-left edge)
        cardBorderPaint.shader = LinearGradient(
            cardLeft,
            cardTop,
            cardRight,
            cardBottom,
            intArrayOf(
                Color.argb(132, 255, 255, 255),
                Color.argb(48, 255, 255, 255),
                Color.argb(24, 255, 255, 255),
                Color.argb(58, 255, 255, 255),
            ),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBorderPaint)

        val innerInset = 2.5f
        rect.set(cardLeft + innerInset, cardTop + innerInset, cardRight - innerInset, cardBottom - innerInset)
        cardInnerRimPaint.shader = LinearGradient(
            cardLeft,
            cardTop,
            cardLeft,
            cardTop + cardH * 0.35f,
            Color.argb(42, 255, 255, 255),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cardRadius - 2f, cardRadius - 2f, cardInnerRimPaint)

        // Internal layout: generous editorial spacing scaled per aspect ratio
        val isWide = config.format == ShareVideoFormat.WIDE
        val isStory = config.format == ShareVideoFormat.STORY
        val pad = if (isWide) 60f else 46f
        val colGap = if (isWide) 86f else 68f
        val shelfHeight = cardH * (if (isWide) 0.24f else 0.23f)
        val upperBottom = cardBottom - shelfHeight

        // 4. Upper-left Album Artwork + live spinning peeking vinyl disc
        val artMaxH = (upperBottom - cardTop) - pad * 1.9f
        val artSize = minOf(cardW * (if (isWide) 0.34f else 0.375f), artMaxH)
        val artLeft = cardLeft + pad
        val artTop = cardTop + (upperBottom - cardTop - artSize) / 2f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        drawSpinningVinyl(canvas, artRect, elapsedMs)
        drawArtwork(canvas, artRect, if (isWide) 28f else 24f)

        // 5. Upper-right Metadata, Word-by-Word Lyrics, Refractive Waveform & Transport
        val rightLeft = artRect.right + colGap
        val rightRight = cardRight - pad
        val rightWidth = (rightRight - rightLeft).coerceAtLeast(180f)

        // Micro header (clean — no repetitive app branding)
        val headerY = artTop + (if (isWide) 26f else 18f)
        val headerText =
            if (!config.album.isNullOrBlank()) "Now playing · ${config.album}"
            else "Now playing"
        metaPaint.color = Color.argb(148, 255, 255, 255)
        metaPaint.textSize = if (isWide) 22f else 19f
        val truncatedHeader = TextUtils.ellipsize(headerText, TextPaint(metaPaint), rightWidth - 68f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(truncatedHeader, rightLeft, headerY, metaPaint)
        drawHeartIcon(canvas, rightRight - 14f, headerY - 7f, if (isWide) 12f else 10f)

        // Title & artist with crisp vertical rhythm
        titlePaint.textSize = if (isWide) 58f else 46f
        artistPaint.textSize = if (isWide) 30f else 25f
        val titleTop = headerY + (if (isWide) 28f else 22f)
        val titleText = TextUtils.ellipsize(config.title, titlePaint, rightWidth, TextUtils.TruncateAt.END).toString()
        val titleBaseline = titleTop + (if (isWide) 52f else 42f)
        canvas.drawText(titleText, rightLeft, titleBaseline, titlePaint)

        val artistText = TextUtils.ellipsize(config.artist, artistPaint, rightWidth, TextUtils.TruncateAt.END).toString()
        val artistBaseline = titleBaseline + (if (isWide) 42f else 36f)
        canvas.drawText(artistText, rightLeft, artistBaseline, artistPaint)

        // Transport & refractive waveform anchored comfortably at bottom of upper-right column
        val controlsCenterY = artRect.bottom - (if (isWide) 30f else 22f)
        val timeBaseline = controlsCenterY - (if (isWide) 58f else 52f)
        val waveBottom = timeBaseline - (if (isWide) 30f else 26f)
        val waveHeight = if (isWide) 56f else 46f
        val waveTop = waveBottom - waveHeight

        // Single-line word-by-word lyrics stage clipped strictly above waveform capsule
        val lyricsTop = artistBaseline + (if (isWide) 30f else if (isStory) 32f else 22f)
        val lyricsBottom = waveTop - (if (isWide) 28f else 22f)
        if (lyricsBottom - lyricsTop > 32f) {
            canvas.save()
            canvas.clipRect(rightLeft - 4f, lyricsTop - 6f, rightRight + 4f, lyricsBottom + 4f)
            drawLyricsStage(canvas, rightLeft, lyricsTop, rightWidth, lyricsBottom - lyricsTop, elapsedMs)
            canvas.restore()
        }

        // Refractive waveform scrubber
        drawWaveform(canvas, rightLeft, waveTop, rightWidth, waveHeight, progress, elapsedMs)

        // Timestamps aligned cleanly beneath capsule
        timePaint.textSize = if (isWide) 22f else 20f
        timePaint.textAlign = Paint.Align.LEFT
        canvas.drawText(formatClock(elapsedMs), rightLeft, timeBaseline, timePaint)
        timePaint.textAlign = Paint.Align.RIGHT
        val remaining = (dur - elapsedMs).coerceAtLeast(0L)
        canvas.drawText("-${formatClock(remaining)}", rightRight, timeBaseline, timePaint)

        // Transport glyph row (Shuffle · Prev · Solid White Play/Pause · Next · Repeat)
        drawTransportRow(canvas, (rightLeft + rightRight) / 2f, controlsCenterY)

        // 6. Hairline divider + lower Lens shelf
        canvas.drawLine(cardLeft + pad, upperBottom, cardRight - pad, upperBottom, hairlinePaint)
        drawLowerShelf(canvas, cardLeft + pad, upperBottom, cardRight - pad, cardBottom, progress, elapsedMs)
    }

    private fun drawSpinningVinyl(canvas: Canvas, artRect: RectF, elapsedMs: Long) {
        val radius = artRect.height() * 0.44f
        val cx = artRect.right - radius * 0.56f
        val cy = artRect.centerY()

        canvas.save()
        canvas.rotate((elapsedMs * 0.048f) % 360f, cx, cy)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(
                    Color.rgb(34, 34, 40),
                    Color.rgb(10, 10, 13),
                    Color.rgb(26, 26, 32),
                    Color.rgb(9, 9, 12),
                ),
                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius, discPaint)

        // Concentric vinyl micro-grooves
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.argb(28, 255, 255, 255)
        }
        for (i in 1..6) {
            canvas.drawCircle(cx, cy, radius * (0.40f + i * 0.088f), groovePaint)
        }

        // Specular light sheen wedge rotating on the vinyl
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - radius,
                cy - radius * 0.4f,
                cx + radius,
                cy + radius * 0.4f,
                intArrayOf(Color.TRANSPARENT, Color.argb(38, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0.28f, 0.50f, 0.72f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius, sheenPaint)

        // Accent center label + spindle hole
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        canvas.drawCircle(cx, cy, radius * 0.28f, labelPaint)
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 9, 12) }
        canvas.drawCircle(cx, cy, radius * 0.08f, holePaint)
        canvas.restore()

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.argb(48, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, radius, rimPaint)
    }

    private fun drawArtwork(canvas: Canvas, rect: RectF, radius: Float) {
        // Soft layered elevation shadow beneath the cover so it floats over the glass
        val coverShadow = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 1..3) {
            coverShadow.color = Color.argb(38 - i * 8, 0, 0, 0)
            val spread = i * 5f
            val sr = RectF(rect.left - spread * 0.35f, rect.top + spread * 1.4f, rect.right + spread * 0.35f, rect.bottom + spread * 1.9f)
            canvas.drawRoundRect(sr, radius + spread * 0.5f, radius + spread * 0.5f, coverShadow)
        }

        val shader = artworkShader
        val bmp = config.artwork
        if (shader != null && bmp != null) {
            val scale = maxOf(rect.width() / bmp.width.toFloat(), rect.height() / bmp.height.toFloat())
            val dx = rect.left + (rect.width() - bmp.width * scale) / 2f
            val dy = rect.top + (rect.height() - bmp.height * scale) / 2f
            shaderMatrix.setScale(scale, scale)
            shaderMatrix.postTranslate(dx, dy)
            shader.setLocalMatrix(shaderMatrix)
            artPaint.shader = shader
            canvas.drawRoundRect(rect, radius, radius, artPaint)
        } else {
            artPaint.shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                config.glowColor,
                Color.rgb(20, 16, 20),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(rect, radius, radius, artPaint)
        }

        // Subtle glass blind seams + faint top specular reflection
        val slats = 5
        val slatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(16, 0, 0, 0)
            strokeWidth = 1.4f
        }
        for (i in 1 until slats) {
            val sx = rect.left + rect.width() * (i / slats.toFloat())
            canvas.drawLine(sx, rect.top + 8f, sx, rect.bottom - 8f, slatPaint)
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = LinearGradient(
                rect.left,
                rect.top,
                rect.left,
                rect.top + rect.height() * 0.32f,
                Color.argb(30, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, radius, radius, sheenPaint)
        canvas.drawRoundRect(rect, radius, radius, artBorderPaint)
    }

    private fun drawLyricsStage(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        elapsedMs: Long,
    ) {
        val lines = config.lines
        if (lines.isEmpty()) return

        val activeIdx = activeLineIndex(lines, elapsedMs)
        val wInt = width.toInt().coerceAtLeast(100)

        val activeLine = lines[activeIdx]
        val currentText = activeLine.text.trim()
        if (currentText.isEmpty()) return

        val words = currentText.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return

        // Word-by-word timing across the active line window
        val lineStart = activeLine.startMs ?: (activeIdx * (config.durationMs / lines.size.coerceAtLeast(1)))
        val lineEnd = activeLine.endMs ?: (lineStart + (config.durationMs / lines.size.coerceAtLeast(1)).coerceAtLeast(1400L))
        val lineDur = (lineEnd - lineStart).coerceAtLeast(500L)
        val lineProgress = ((elapsedMs - lineStart).toFloat() / lineDur.toFloat()).coerceIn(0f, 1f)

        val lyricSize = if (config.format == ShareVideoFormat.WIDE) 44f else 34f
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = lyricSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = lyricSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = ColorUtils.setAlphaComponent(config.accentColor, 95)
        }

        // Compute wrapped rows for this SINGLE active line only
        val spaceW = wordPaint.measureText(" ")
        val rowHeight = if (config.format == ShareVideoFormat.WIDE) 58f else 46f
        data class PlacedWord(val text: String, val x: Float, val row: Int, val w: Float, val idx: Int)
        val placed = mutableListOf<PlacedWord>()
        var cx = 0f
        var row = 0
        words.forEachIndexed { idx, wText ->
            val ww = wordPaint.measureText(wText)
            if (cx > 0f && cx + ww > width) {
                row += 1
                cx = 0f
            }
            if (row <= 1) {
                placed += PlacedWord(wText, cx, row, ww, idx)
            }
            cx += ww + spaceW
        }

        val totalChars = words.sumOf { it.length.coerceAtLeast(1) }.coerceAtLeast(1)
        var charCursor = 0
        val rowCount = (placed.maxOfOrNull { it.row } ?: 0) + 1
        val totalH = rowCount * rowHeight
        val entranceLift = ((1f - (lineProgress * 5.5f).coerceIn(0f, 1f)) * 11f)
        val baseTop = top + ((height - totalH) / 2f).coerceAtLeast(0f) + entranceLift + 28f

        for (pw in placed) {
            val wLen = words[pw.idx].length.coerceAtLeast(1)
            val startFrac = charCursor.toFloat() / totalChars.toFloat()
            val endFrac = (charCursor + wLen).toFloat() / totalChars.toFloat()
            charCursor += wLen

            val wordProg = ((lineProgress - startFrac) / (endFrac - startFrac).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            val isSinging = lineProgress >= startFrac && lineProgress <= endFrac
            val isSung = lineProgress > endFrac

            val y = baseTop + pw.row * rowHeight - (if (isSinging) 3.5f * sin(wordProg * Math.PI).toFloat() else 0f)
            val x = left + pw.x

            if (isSinging) {
                glowPaint.alpha = (78 * sin(wordProg * Math.PI).toFloat()).toInt().coerceIn(0, 110)
                canvas.drawText(pw.text, x, y + 1.5f, glowPaint)
            }

            wordPaint.color =
                when {
                    isSung -> Color.WHITE
                    isSinging -> Color.argb((125 + 130 * wordProg).toInt().coerceIn(0, 255), 255, 255, 255)
                    else -> Color.argb(72, 255, 255, 255)
                }
            canvas.drawText(pw.text, x, y, wordPaint)
        }
    }

    private fun activeLineIndex(lines: List<ShareVideoLine>, elapsedMs: Long): Int {
        if (lines.isEmpty()) return 0
        var lastStarted = -1
        for (i in lines.indices) {
            val s = lines[i].startMs
            if (s != null && s <= elapsedMs + 120L) {
                lastStarted = i
            }
        }
        if (lastStarted >= 0) return lastStarted
        // For unsynced lyrics, cycle smoothly through lines over the video duration
        val segDur = (config.durationMs / lines.size.coerceAtLeast(1)).coerceAtLeast(1L)
        return (elapsedMs / segDur).toInt().coerceIn(0, lines.lastIndex)
    }

    private fun drawWaveform(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        progress: Float,
        elapsedMs: Long,
    ) {
        // Recessed Liquid Glass track capsule behind the waveform
        val capPadX = 10f
        val capPadY = 8f
        val capsule = RectF(left - capPadX, top - capPadY, left + width + capPadX, top + height + capPadY)
        val capRadius = capsule.height() / 2f

        val capFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                capsule.left,
                capsule.top,
                capsule.left,
                capsule.bottom,
                Color.argb(72, 255, 255, 255),
                Color.argb(18, 0, 0, 0),
                Shader.TileMode.CLAMP,
            )
            alpha = 46
        }
        canvas.drawRoundRect(capsule, capRadius, capRadius, capFill)

        val capBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
            color = Color.argb(36, 255, 255, 255)
        }
        canvas.drawRoundRect(capsule, capRadius, capRadius, capBorder)

        // Subtle chromatic glass refraction wash along the capsule edge
        val playheadX = left + width * progress
        val lensHalfW = 30f
        val lensLeft = (playheadX - lensHalfW).coerceAtLeast(capsule.left + 2f)
        val lensRight = (playheadX + lensHalfW).coerceAtMost(capsule.right - 2f)
        val lensRect = RectF(lensLeft, capsule.top + 1.5f, lensRight, capsule.bottom - 1.5f)
        val lensRadius = lensRect.height() / 2f

        // 1. Chromatic dispersion tint around the refractive playhead lens (cyan left / warm red right)
        val prismCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 92, 210, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        val prismRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 255, 112, 138)
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        rect.set(lensRect.left - 1.8f, lensRect.top, lensRect.right - 1.8f, lensRect.bottom)
        canvas.drawRoundRect(rect, lensRadius, lensRadius, prismCyan)
        rect.set(lensRect.left + 1.8f, lensRect.top, lensRect.right + 1.8f, lensRect.bottom)
        canvas.drawRoundRect(rect, lensRadius, lensRadius, prismRed)

        // 2. Optical magnification waveform bars (bars inside the lens magnify and brighten!)
        val gap = 4.5f
        val barW = ((width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val centerY = top + height / 2f
        val playedBars = (progress * barCount).coerceIn(0f, barCount.toFloat())

        for (i in 0 until barCount) {
            val baseX = left + i * (barW + gap)
            val barCenter = baseX + barW / 2f
            val distPx = abs(barCenter - playheadX)
            val inLens = distPx < lensHalfW + 8f
            val lensFactor = (1f - (distPx / (lensHalfW + 8f))).coerceIn(0f, 1f)

            val isPlayed = i <= playedBars
            val bounce = if (inLens) {
                1f + 0.24f * lensFactor + 0.10f * sin(elapsedMs * 0.015f + i * 0.85f) * lensFactor
            } else {
                1f
            }
            val magnifiedW = barW * (1f + 0.34f * lensFactor * lensFactor)
            val bh = (barHeights[i] * height * bounce).coerceIn(5f, height + 8f * lensFactor)
            val yTop = centerY - bh / 2f

            // Subtle chromatic offset halo on bars refracted right inside the glass lens
            if (lensFactor > 0.35f) {
                val chromaAlpha = (72 * lensFactor).toInt()
                barPaint.color = Color.argb(chromaAlpha, 110, 215, 255)
                rect.set(barCenter - magnifiedW / 2f - 1.5f, yTop, barCenter + magnifiedW / 2f - 1.5f, yTop + bh)
                canvas.drawRoundRect(rect, magnifiedW / 2f, magnifiedW / 2f, barPaint)
                barPaint.color = Color.argb(chromaAlpha, 255, 118, 148)
                rect.set(barCenter - magnifiedW / 2f + 1.5f, yTop, barCenter + magnifiedW / 2f + 1.5f, yTop + bh)
                canvas.drawRoundRect(rect, magnifiedW / 2f, magnifiedW / 2f, barPaint)
            }

            barPaint.color =
                when {
                    lensFactor > 0.3f -> Color.WHITE
                    isPlayed -> Color.argb(232, 255, 255, 255)
                    else -> Color.argb(66, 255, 255, 255)
                }
            rect.set(barCenter - magnifiedW / 2f, yTop, barCenter + magnifiedW / 2f, yTop + bh)
            canvas.drawRoundRect(rect, magnifiedW / 2f, magnifiedW / 2f, barPaint)
        }

        // 3. Refractive glass playhead lens dome overlay (top caustic + crisp specular rim + prism line)
        val lensFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                lensRect.left,
                lensRect.top,
                lensRect.left,
                lensRect.bottom,
                intArrayOf(
                    Color.argb(74, 255, 255, 255),
                    Color.argb(14, 255, 255, 255),
                    Color.argb(38, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(lensRect, lensRadius, lensRadius, lensFill)

        val lensRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            shader = LinearGradient(
                lensRect.left,
                lensRect.top,
                lensRect.right,
                lensRect.bottom,
                intArrayOf(
                    Color.argb(215, 255, 255, 255),
                    Color.argb(58, 255, 255, 255),
                    Color.argb(165, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(lensRect, lensRadius, lensRadius, lensRim)

        // Bright curved top caustic reflection
        val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(190, 255, 255, 255)
        }
        canvas.drawLine(
            lensRect.left + lensRadius * 0.65f,
            lensRect.top + 3.2f,
            lensRect.right - lensRadius * 0.65f,
            lensRect.top + 3.2f,
            causticPaint,
        )

        // Razor-sharp optical playhead indicator line
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(playheadX, capsule.top + 5f, playheadX, capsule.bottom - 5f, headPaint)
    }

    private fun drawTransportRow(canvas: Canvas, centerX: Float, centerY: Float) {
        val playRadius = 29f
        iconPaint.color = Color.WHITE
        canvas.drawCircle(centerX, centerY, playRadius, iconPaint)

        // Dark pause bars inside white play circle
        iconPaint.color = Color.rgb(12, 10, 12)
        val barW = 5.5f
        val barH = 20f
        rect.set(centerX - 8f, centerY - barH / 2f, centerX - 8f + barW, centerY + barH / 2f)
        canvas.drawRoundRect(rect, 2f, 2f, iconPaint)
        rect.set(centerX + 2.5f, centerY - barH / 2f, centerX + 2.5f + barW, centerY + barH / 2f)
        canvas.drawRoundRect(rect, 2f, 2f, iconPaint)

        // Previous / Next glyphs
        iconPaint.color = Color.WHITE
        drawSkipGlyph(canvas, centerX - 72f, centerY, forward = false)
        drawSkipGlyph(canvas, centerX + 72f, centerY, forward = true)

        // Shuffle / Repeat subtle indicators
        iconStrokePaint.color = Color.argb(115, 255, 255, 255)
        iconStrokePaint.strokeWidth = 2.4f
        canvas.drawLine(centerX - 134f, centerY - 5f, centerX - 118f, centerY + 5f, iconStrokePaint)
        canvas.drawLine(centerX - 134f, centerY + 5f, centerX - 118f, centerY - 5f, iconStrokePaint)

        rect.set(centerX + 116f, centerY - 7f, centerX + 136f, centerY + 7f)
        canvas.drawRoundRect(rect, 4f, 4f, iconStrokePaint)
    }

    private fun drawSkipGlyph(canvas: Canvas, cx: Float, cy: Float, forward: Boolean) {
        val dir = if (forward) 1f else -1f
        val p = Path().apply {
            moveTo(cx - 7f * dir, cy - 9f)
            lineTo(cx + 6f * dir, cy)
            lineTo(cx - 7f * dir, cy + 9f)
            close()
        }
        canvas.drawPath(p, iconPaint)
        canvas.drawRect(
            cx + 6f * dir - 1.5f,
            cy - 9f,
            cx + 6f * dir + 1.5f,
            cy + 9f,
            iconPaint,
        )
    }

    private fun drawHeartIcon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        iconStrokePaint.color = Color.argb(180, 255, 255, 255)
        iconStrokePaint.strokeWidth = 2f
        val p = Path().apply {
            moveTo(cx, cy + r * 0.9f)
            cubicTo(cx - r * 1.4f, cy, cx - r * 1.2f, cy - r * 1.1f, cx, cy - r * 0.25f)
            cubicTo(cx + r * 1.2f, cy - r * 1.1f, cx + r * 1.4f, cy, cx, cy + r * 0.9f)
        }
        canvas.drawPath(p, iconStrokePaint)
    }

    private fun drawLowerShelf(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        progress: Float,
        elapsedMs: Long,
    ) {
        val headerY = top + 30f
        // Live mini equalizer spectrum beside NekoDeck
        val eqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        for (i in 0..3) {
            val hBar = 6f + 10f * abs(sin(elapsedMs * 0.008f + i * 1.25f))
            val bx = left + i * 6.5f
            rect.set(bx, headerY - 2f - hBar, bx + 3.8f, headerY - 2f)
            canvas.drawRoundRect(rect, 2f, 2f, eqPaint)
        }
        shelfLabelPaint.textAlign = Paint.Align.LEFT
        shelfLabelPaint.color = Color.argb(156, 255, 255, 255)
        canvas.drawText("NekoDeck", left + 34f, headerY, shelfLabelPaint)
        shelfLabelPaint.textAlign = Paint.Align.RIGHT
        shelfLabelPaint.color = Color.argb(122, 255, 255, 255)
        canvas.drawText("${config.lines.size} lines · ${formatClock(config.durationMs)}", right, headerY, shelfLabelPaint)

        // Recessed glass pill tray mirroring Lens Player's bottom shelf
        val trayTop = headerY + 18f
        val trayBottom = (bottom - 26f).coerceAtLeast(trayTop + 44f)
        val trayRect = RectF(left, trayTop, right, trayBottom)
        val trayRadius = (trayBottom - trayTop) / 2f

        val trayFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(96, 0, 0, 0)
        }
        canvas.drawRoundRect(trayRect, trayRadius, trayRadius, trayFill)
        val trayBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(trayRect, trayRadius, trayRadius, trayBorder)

        // Animated translucent Liquid Glass lens riding across the tray
        val lensW = (trayRect.width() * 0.19f).coerceIn(88f, 170f)
        val maxTravel = (trayRect.width() - lensW - 12f).coerceAtLeast(0f)
        val lensLeft = trayRect.left + 6f + maxTravel * progress
        val lensRect = RectF(lensLeft, trayRect.top + 4f, lensLeft + lensW, trayRect.bottom - 4f)
        val lensFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                lensRect.left,
                lensRect.top,
                lensRect.left,
                lensRect.bottom,
                Color.argb(58, 255, 255, 255),
                Color.argb(18, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(lensRect, trayRadius - 4f, trayRadius - 4f, lensFill)

        // Subtle chromatic dispersion fringes on the moving bottom glass lens
        val prismCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.argb(62, 92, 210, 255)
        }
        val prismRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.argb(62, 255, 112, 138)
        }
        rect.set(lensRect.left - 1.5f, lensRect.top, lensRect.right - 1.5f, lensRect.bottom)
        canvas.drawRoundRect(rect, trayRadius - 4f, trayRadius - 4f, prismCyan)
        rect.set(lensRect.left + 1.5f, lensRect.top, lensRect.right + 1.5f, lensRect.bottom)
        canvas.drawRoundRect(rect, trayRadius - 4f, trayRadius - 4f, prismRed)

        val lensRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            shader = LinearGradient(
                lensRect.left,
                lensRect.top,
                lensRect.right,
                lensRect.bottom,
                intArrayOf(Color.argb(175, 255, 255, 255), Color.argb(42, 255, 255, 255), Color.argb(120, 255, 255, 255)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(lensRect, trayRadius - 4f, trayRadius - 4f, lensRim)

        // Subtle lyrics dots inside tray showing verse progression
        val dotCount = config.lines.size.coerceIn(3, 12)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until dotCount) {
            val frac = (i + 0.5f) / dotCount.toFloat()
            val dx = trayRect.left + 20f + frac * (trayRect.width() - 40f)
            val dy = trayRect.centerY()
            val inLens = dx in lensRect.left..lensRect.right
            dotPaint.color = if (inLens) Color.WHITE else Color.argb(66, 255, 255, 255)
            canvas.drawCircle(dx, dy, if (inLens) 5.5f else 3.5f, dotPaint)
        }
    }

    companion object {
        private fun generateWaveform(seed: Int, count: Int): FloatArray {
            val rng = Random(seed)
            return FloatArray(count) { idx ->
                val edgeFade = 1f - (abs(idx - (count - 1) / 2f) / (count / 2f)) * 0.28f
                val base = 0.22f + rng.nextFloat() * 0.72f
                (base * edgeFade).coerceIn(0.16f, 0.96f)
            }
        }

        private fun formatClock(ms: Long): String {
            val sec = (ms / 1000L).coerceAtLeast(0L)
            return "%d:%02d".format(sec / 60L, sec % 60L)
        }
    }
}
