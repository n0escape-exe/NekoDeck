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

enum class VideoCardStyle(val label: String) {
    LENS_GLASS("Lens Glass"),
    POLAROID("Polaroid"),
    KINETIC("Kinetic"),
}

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
    val style: VideoCardStyle = VideoCardStyle.LENS_GLASS,
    val waveformPeaks: FloatArray? = null,
    val transparentBackdrop: Boolean = false,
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
    private val barHeights: FloatArray =
        config.waveformPeaks?.takeIf { it.size == barCount } ?: generateWaveform(config.songId.hashCode(), barCount)
    private val bokehSeeds: FloatArray = generateBokeh(config.songId.hashCode(), 18)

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
        setShadowLayer(8f, 0f, 2f, Color.argb(145, 0, 0, 0))
    }
    private val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(208, 255, 255, 255)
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
    private val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setShadowLayer(10f, 0f, 2f, Color.argb(165, 0, 0, 0))
    }
    private val wordGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = ColorUtils.setAlphaComponent(config.accentColor, 95)
    }
    private val motePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 0, 0)
    }
    private val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tempStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val metaTextPaint = TextPaint(metaPaint)
    private val whitespaceRegex = Regex("\\s+")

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

        // Dispatch alternate visual presets cleanly
        when (config.style) {
            VideoCardStyle.POLAROID -> {
                renderPolaroid(canvas, w, h, elapsedMs, progress, dur)
                return
            }
            VideoCardStyle.KINETIC -> {
                renderKinetic(canvas, w, h, elapsedMs, progress, dur)
                return
            }
            VideoCardStyle.LENS_GLASS -> Unit
        }

        // 1. Deep near-black canvas (or transparent when a Canvas motion video sits underneath)
        if (config.transparentBackdrop) {
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        } else {
            canvas.drawColor(Color.rgb(6, 4, 5))
        }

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

        // Subtle floating bokeh light motes drifting gently upward in the aurora
        val moteT = elapsedMs * 0.00008f
        for (i in 0 until 18) {
            val baseX = bokehSeeds[i * 3]
            val baseY = bokehSeeds[i * 3 + 1]
            val size = bokehSeeds[i * 3 + 2]
            val mx = w * ((baseX + 0.03f * sin(elapsedMs * 0.0004f + i)) % 1f)
            val my = h * (((baseY - moteT * (0.4f + (i % 4) * 0.18f)) % 1f + 1f) % 1f)
            val a = (18 + (i % 5) * 7) * (0.65f + 0.35f * sin(elapsedMs * 0.0018f + i * 1.4f))
            motePaint.color =
                if (i % 2 == 0) ColorUtils.setAlphaComponent(config.accentColor, a.toInt().coerceIn(8, 56))
                else Color.argb(a.toInt().coerceIn(8, 44), 255, 255, 255)
            canvas.drawCircle(mx, my, size, motePaint)
        }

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

        // Clean frosted album pill (no fake "Now playing" player chrome or dead heart icon!)
        val headerY = artTop + (if (isWide) 28f else 20f)
        val headerText = config.album?.takeIf { it.isNotBlank() } ?: "Single"
        metaPaint.color = Color.argb(196, 255, 255, 255)
        metaPaint.textSize = if (isWide) 19f else 17f
        metaPaint.letterSpacing = 0.04f
        val truncatedHeader = TextUtils.ellipsize(headerText, TextPaint(metaPaint), rightWidth - 52f, TextUtils.TruncateAt.END).toString()
        val headerW = metaPaint.measureText(truncatedHeader)
        val pillRect = RectF(rightLeft, headerY - (if (isWide) 23f else 20f), rightLeft + headerW + 38f, headerY + (if (isWide) 10f else 9f))
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(30, 255, 255, 255) }
        val pillRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.argb(60, 255, 255, 255)
        }
        canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillFill)
        canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillRim)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.accentColor }
        canvas.drawCircle(pillRect.left + 15f, pillRect.centerY(), 4f, dotPaint)
        canvas.drawText(truncatedHeader, pillRect.left + 26f, headerY, metaPaint)
        metaPaint.letterSpacing = 0f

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

        // Refractive waveform scrubber anchored cleanly at bottom of right column (no dead transport buttons!)
        val timeBaseline = artRect.bottom - 2f
        val waveBottom = timeBaseline - (if (isWide) 32f else 28f)
        val waveHeight = if (isWide) 62f else 52f
        val waveTop = waveBottom - waveHeight

        // Spacious single-line word-by-word lyrics stage using all the reclaimed room
        val lyricsTop = artistBaseline + (if (isWide) 28f else if (isStory) 30f else 20f)
        val lyricsBottom = waveTop - (if (isWide) 28f else 24f)
        if (lyricsBottom - lyricsTop > 32f) {
            canvas.save()
            canvas.clipRect(rightLeft - 4f, lyricsTop - 8f, rightRight + 4f, lyricsBottom + 8f)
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

        // 6. Hairline divider + lower Lens shelf
        canvas.drawLine(cardLeft + pad, upperBottom, cardRight - pad, upperBottom, hairlinePaint)
        drawLowerShelf(canvas, cardLeft + pad, upperBottom, cardRight - pad, cardBottom, progress, elapsedMs)
    }

    private fun renderPolaroid(
        canvas: Canvas,
        w: Float,
        h: Float,
        elapsedMs: Long,
        progress: Float,
        dur: Long,
    ) {
        if (config.transparentBackdrop) {
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        } else {
            canvas.drawColor(Color.rgb(10, 9, 12))
            bgPaint.shader = RadialGradient(
                w * 0.5f,
                h * 0.36f,
                maxOf(w, h) * 0.72f,
                intArrayOf(ColorUtils.setAlphaComponent(config.glowColor, 155), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        }

        val frameW = minOf(w * 0.70f, h * 0.56f)
        val frameH = frameW * 1.24f
        val left = (w - frameW) / 2f
        val top = (h - frameH) / 2f - h * 0.02f
        val right = left + frameW
        val bottom = top + frameH

        // Subtle tilted Polaroid sleeve
        canvas.save()
        canvas.rotate(-2.2f + 1.2f * sin(elapsedMs * 0.0007f), w / 2f, h / 2f)

        val artSize = frameW - 60f
        val artRect = RectF(left + 30f, top + 30f, left + 30f + artSize, top + 30f + artSize)
        drawSpinningVinyl(canvas, artRect, elapsedMs)

        // Matte cream-frosted Polaroid border
        rect.set(left, top, right, bottom)
        tempPaint.color = Color.rgb(245, 241, 234)
        canvas.drawRoundRect(rect, 22f, 22f, tempPaint)
        drawArtwork(canvas, artRect, 14f)

        // Editorial dark caption inside lower Polaroid lip
        val capLeft = left + 34f
        val capW = frameW - 68f
        titlePaint.color = Color.rgb(18, 16, 20)
        titlePaint.textSize = (frameW * 0.056f).coerceIn(28f, 44f)
        val tText = TextUtils.ellipsize(config.title, titlePaint, capW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(tText, capLeft, artRect.bottom + 54f, titlePaint)
        titlePaint.color = Color.WHITE

        artistPaint.color = Color.rgb(92, 86, 94)
        artistPaint.textSize = (frameW * 0.036f).coerceIn(18f, 28f)
        val aText = TextUtils.ellipsize(config.artist, artistPaint, capW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(aText, capLeft, artRect.bottom + 88f, artistPaint)
        artistPaint.color = Color.argb(168, 255, 255, 255)

        // Slim dark progress hairline inside Polaroid lip
        val barTop = bottom - 28f
        tempPaint.color = Color.argb(40, 20, 18, 22)
        rect.set(capLeft, barTop, capLeft + capW, barTop + 5f)
        canvas.drawRoundRect(rect, 3f, 3f, tempPaint)
        tempPaint.color = Color.rgb(18, 16, 20)
        rect.set(capLeft, barTop, capLeft + capW * progress, barTop + 5f)
        canvas.drawRoundRect(rect, 3f, 3f, tempPaint)
        canvas.restore()

        // Active single-line word-by-word lyric cleanly beneath the Polaroid
        val lyricTop = bottom + 42f
        val lyricH = (h - lyricTop - 36f).coerceAtLeast(60f)
        drawLyricsStage(canvas, w * 0.12f, lyricTop, w * 0.76f, lyricH, elapsedMs)
    }

    private fun renderKinetic(
        canvas: Canvas,
        w: Float,
        h: Float,
        elapsedMs: Long,
        progress: Float,
        dur: Long,
    ) {
        if (config.transparentBackdrop) {
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        } else {
            canvas.drawColor(Color.rgb(6, 5, 8))
            // Bold ambient cover wash
            bgPaint.shader = RadialGradient(
                w * 0.5f,
                h * 0.48f,
                maxOf(w, h) * 0.78f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(config.glowColor, 200),
                    ColorUtils.setAlphaComponent(config.accentColor, 64),
                    Color.rgb(6, 5, 8),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        }

        // Giant centered word-by-word kinetic typography
        val lines = config.lines
        if (lines.isNotEmpty()) {
            val activeIdx = activeLineIndex(lines, elapsedMs)
            val line = lines[activeIdx]
            val words = line.text.trim().split(whitespaceRegex).filter { it.isNotBlank() }
            if (words.isNotEmpty()) {
                val lineStart = line.startMs ?: (activeIdx * (dur / lines.size.coerceAtLeast(1)))
                val lineEnd = line.endMs ?: (lineStart + (dur / lines.size.coerceAtLeast(1)).coerceAtLeast(1400L))
                val lineProg = ((elapsedMs - lineStart).toFloat() / (lineEnd - lineStart).coerceAtLeast(450L)).coerceIn(0f, 1f)
                val size = if (config.format == ShareVideoFormat.WIDE) 82f else 68f
                wordPaint.textSize = size
                wordGlowPaint.textSize = size
                val maxW = w * 0.80f
                val spaceW = wordPaint.measureText(" ")
                val rows = mutableListOf<MutableList<Pair<Int, String>>>(mutableListOf())
                var rw = 0f
                words.forEachIndexed { idx, wText ->
                    val ww = wordPaint.measureText(wText)
                    if (rw > 0f && rw + ww > maxW && rows.size < 3) {
                        rows.add(mutableListOf())
                        rw = 0f
                    }
                    rows.last() += idx to wText
                    rw += ww + spaceW
                }
                val rowH = size * 1.24f
                val totalH = rows.size * rowH
                val startY = (h - totalH) / 2f + size * 0.7f
                val totalChars = words.sumOf { it.length.coerceAtLeast(1) }.coerceAtLeast(1)
                var charCursor = 0
                val enterRaw = (lineProg * 5.2f).coerceIn(0f, 1f)
                val enterEased = 1f - (1f - enterRaw) * (1f - enterRaw) * (1f - enterRaw)
                val lift = (1f - enterEased) * 20f
                val alphaScale = 0.3f + 0.7f * enterEased

                for ((rIdx, rWords) in rows.withIndex()) {
                    val lineWidth = rWords.sumOf { wordPaint.measureText(it.second).toDouble() }.toFloat() + spaceW * (rWords.size - 1).coerceAtLeast(0)
                    var cx = (w - lineWidth) / 2f
                    val baseY = startY + rIdx * rowH + lift
                    for ((_, wText) in rWords) {
                        val wLen = wText.length.coerceAtLeast(1)
                        val sf = charCursor.toFloat() / totalChars
                        val ef = (charCursor + wLen).toFloat() / totalChars
                        charCursor += wLen
                        val wp = ((lineProg - sf) / (ef - sf).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                        val singing = lineProg in sf..ef
                        val sung = lineProg > ef
                        val y = baseY - (if (singing) 6f * sin(wp * Math.PI).toFloat() else 0f)
                        if (singing) {
                            wordGlowPaint.alpha = (110 * sin(wp * Math.PI).toFloat() * alphaScale).toInt().coerceIn(0, 140)
                            canvas.drawText(wText, cx, y + 2f, wordGlowPaint)
                        }
                        val a = when {
                            sung -> 255f
                            singing -> 165f + 90f * wp
                            else -> 114f
                        }
                        wordPaint.color = Color.argb((a * alphaScale).toInt().coerceIn(0, 255), 255, 255, 255)
                        canvas.drawText(wText, cx, y, wordPaint)
                        cx += wordPaint.measureText(wText) + spaceW
                    }
                }
            }
        }

        // Minimal bottom track chip & refractive hairline progress bar
        val footY = h - (if (config.format == ShareVideoFormat.STORY) 130f else 82f)
        val thumbSize = 62f
        val thumbRect = RectF(w * 0.08f, footY - thumbSize / 2f, w * 0.08f + thumbSize, footY + thumbSize / 2f)
        drawArtwork(canvas, thumbRect, 14f)
        titlePaint.textSize = 28f
        canvas.drawText(TextUtils.ellipsize(config.title, titlePaint, w * 0.6f, TextUtils.TruncateAt.END).toString(), thumbRect.right + 20f, footY - 4f, titlePaint)
        artistPaint.textSize = 22f
        canvas.drawText(TextUtils.ellipsize(config.artist, artistPaint, w * 0.6f, TextUtils.TruncateAt.END).toString(), thumbRect.right + 20f, footY + 24f, artistPaint)

        val barLeft = w * 0.08f
        val barRight = w * 0.92f
        val barY = footY + 50f
        tempPaint.color = Color.argb(46, 255, 255, 255)
        rect.set(barLeft, barY, barRight, barY + 6f)
        canvas.drawRoundRect(rect, 3f, 3f, tempPaint)
        tempPaint.color = Color.WHITE
        rect.set(barLeft, barY, barLeft + (barRight - barLeft) * progress, barY + 6f)
        canvas.drawRoundRect(rect, 3f, 3f, tempPaint)
    }

    private fun drawSpinningVinyl(canvas: Canvas, artRect: RectF, elapsedMs: Long) {
        val radius = artRect.height() * 0.44f
        val cx = artRect.right - radius * 0.56f
        val cy = artRect.centerY()

        // Breathing ambient backlight halo ring right behind the spinning vinyl
        val haloPulse = 1f + 0.08f * sin(elapsedMs * 0.0042f)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius * 1.42f * haloPulse,
                intArrayOf(
                    ColorUtils.setAlphaComponent(config.accentColor, 88),
                    ColorUtils.setAlphaComponent(config.glowColor, 34),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0.45f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius * 1.42f * haloPulse, haloPaint)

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

        val words = currentText.split(whitespaceRegex).filter { it.isNotBlank() }
        if (words.isEmpty()) return

        // Word-by-word timing across the active line window
        val lineStart = activeLine.startMs ?: (activeIdx * (config.durationMs / lines.size.coerceAtLeast(1)))
        val lineEnd = activeLine.endMs ?: (lineStart + (config.durationMs / lines.size.coerceAtLeast(1)).coerceAtLeast(1400L))
        val lineDur = (lineEnd - lineStart).coerceAtLeast(500L)
        val lineProgress = ((elapsedMs - lineStart).toFloat() / lineDur.toFloat()).coerceIn(0f, 1f)

        val lyricSize = if (config.format == ShareVideoFormat.WIDE) 48f else 39f
        wordPaint.textSize = lyricSize
        wordGlowPaint.textSize = lyricSize

        // Compute wrapped rows for this SINGLE active line only
        val spaceW = wordPaint.measureText(" ")
        val rowHeight = if (config.format == ShareVideoFormat.WIDE) 62f else 52f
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
        // Silky iOS cubic ease-out entrance on every new lyric line
        val enterRaw = (lineProgress * 5.2f).coerceIn(0f, 1f)
        val enterEased = 1f - (1f - enterRaw) * (1f - enterRaw) * (1f - enterRaw)
        val entranceLift = (1f - enterEased) * 14f
        val lineAlphaScale = 0.35f + 0.65f * enterEased
        val baseTop = top + ((height - totalH) / 2f).coerceAtLeast(0f) + entranceLift + 28f

        for (pw in placed) {
            val wLen = words[pw.idx].length.coerceAtLeast(1)
            val startFrac = charCursor.toFloat() / totalChars.toFloat()
            val endFrac = (charCursor + wLen).toFloat() / totalChars.toFloat()
            charCursor += wLen

            val wordProg = ((lineProgress - startFrac) / (endFrac - startFrac).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            val isSinging = lineProgress >= startFrac && lineProgress <= endFrac
            val isSung = lineProgress > endFrac

            val y = baseTop + pw.row * rowHeight - (if (isSinging) 4f * sin(wordProg * Math.PI).toFloat() else 0f)
            val x = left + pw.x

            if (isSinging) {
                wordGlowPaint.alpha = (84 * sin(wordProg * Math.PI).toFloat() * lineAlphaScale).toInt().coerceIn(0, 118)
                canvas.drawText(pw.text, x, y + 1.5f, wordGlowPaint)
            }

            val baseAlpha =
                when {
                    isSung -> 255f
                    isSinging -> 168f + 87f * wordProg
                    else -> 122f
                }
            wordPaint.color = Color.argb((baseAlpha * lineAlphaScale).toInt().coerceIn(0, 255), 255, 255, 255)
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

        // Subtle accent-colored light bounce reflected directly under the waveform playhead
        val bounceX = left + width * progress
        val bouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                bounceX,
                capsule.bottom + 8f,
                width * 0.24f,
                intArrayOf(ColorUtils.setAlphaComponent(config.accentColor, 58), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(
            RectF(capsule.left, capsule.top + 6f, capsule.right, capsule.bottom + 20f),
            capRadius,
            capRadius,
            bouncePaint,
        )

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

        // Subtle lyrics dots inside tray with pulsing focus ring inside the moving lens
        val dotCount = config.lines.size.coerceIn(3, 12)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = ColorUtils.setAlphaComponent(config.accentColor, 175)
        }
        val ringPulse = 1f + 0.18f * sin(elapsedMs * 0.006f)
        for (i in 0 until dotCount) {
            val frac = (i + 0.5f) / dotCount.toFloat()
            val dx = trayRect.left + 20f + frac * (trayRect.width() - 40f)
            val dy = trayRect.centerY()
            val inLens = dx in lensRect.left..lensRect.right
            if (inLens) {
                canvas.drawCircle(dx, dy, 10.5f * ringPulse, ringPaint)
            }
            dotPaint.color = if (inLens) Color.WHITE else Color.argb(66, 255, 255, 255)
            canvas.drawCircle(dx, dy, if (inLens) 5.5f else 3.5f, dotPaint)
        }
    }

    companion object {
        private fun generateBokeh(seed: Int, count: Int): FloatArray {
            val rng = Random(seed xor 0x5F3759DF)
            return FloatArray(count * 3) { idx ->
                when (idx % 3) {
                    0 -> rng.nextFloat() // x fraction
                    1 -> rng.nextFloat() // y fraction
                    else -> 2.4f + rng.nextFloat() * 5.2f // radius px
                }
            }
        }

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
