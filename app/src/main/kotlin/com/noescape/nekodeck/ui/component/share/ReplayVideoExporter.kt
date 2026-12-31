package com.noescape.nekodeck.ui.component.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.TextPaint
import android.text.TextUtils
import androidx.annotation.OptIn
import androidx.core.graphics.ColorUtils
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.sin

data class ReplayTrackItem(
    val title: String,
    val artist: String,
    val playCount: Int,
)

data class ReplayStatsData(
    val periodLabel: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val topArtist: String,
    val topTracks: List<ReplayTrackItem>,
    val accentColor: Int = Color.rgb(184, 214, 255),
    val glowColor: Int = Color.rgb(88, 62, 180),
)

class ReplayVideoRenderer(
    private val data: ReplayStatsData,
) {
    val width = 1080
    val height = 1920
    val durationMs = 15_000L

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(175, 255, 255, 255)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun render(canvas: Canvas, elapsedMs: Long) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.rgb(6, 5, 9))

        // Animated orbital aurora
        val t = elapsedMs * 0.0005f
        val g1x = w * (0.30f + 0.16f * sin(t))
        val g1y = h * (0.28f + 0.10f * kotlin.math.cos(t * 0.8f))
        bgPaint.shader = RadialGradient(
            g1x,
            g1y,
            h * 0.56f,
            intArrayOf(ColorUtils.setAlphaComponent(data.glowColor, 175), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        bgPaint.shader = RadialGradient(
            w * (0.72f - 0.14f * sin(t * 0.9f)),
            h * 0.72f,
            h * 0.44f,
            intArrayOf(ColorUtils.setAlphaComponent(data.accentColor, 82), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Centered Liquid Glass card
        val cw = w * 0.86f
        val ch = h * 0.62f
        val cl = (w - cw) / 2f
        val ct = (h - ch) / 2f
        val cr = cl + cw
        val cb = ct + ch
        rect.set(cl, ct, cr, cb)
        cardPaint.shader = LinearGradient(
            cl,
            ct,
            cr,
            cb,
            intArrayOf(Color.argb(176, 24, 22, 32), Color.argb(214, 11, 10, 16)),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, 44f, 44f, cardPaint)
        rimPaint.shader = LinearGradient(
            cl,
            ct,
            cr,
            cb,
            intArrayOf(Color.argb(150, 255, 255, 255), Color.argb(38, 255, 255, 255), Color.argb(95, 255, 255, 255)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, 44f, 44f, rimPaint)

        val slide = when {
            elapsedMs < 4800L -> 0
            elapsedMs < 9600L -> 1
            else -> 2
        }
        val slideLocal = when (slide) {
            0 -> elapsedMs / 4800f
            1 -> (elapsedMs - 4800L) / 4800f
            else -> (elapsedMs - 9600L) / 5400f
        }.coerceIn(0f, 1f)
        val enterRaw = (slideLocal * 5f).coerceIn(0f, 1f)
        val ease = 1f - (1f - enterRaw) * (1f - enterRaw) * (1f - enterRaw)
        val lift = (1f - ease) * 28f

        // Header label
        subPaint.textSize = 26f
        subPaint.textAlign = Paint.Align.CENTER
        subPaint.letterSpacing = 0.14f
        subPaint.color = Color.argb(155, 255, 255, 255)
        canvas.drawText("NEKODECK REPLAY · ${data.periodLabel.uppercase()}", w / 2f, ct + 96f, subPaint)
        subPaint.letterSpacing = 0f

        when (slide) {
            0 -> {
                heroPaint.textAlign = Paint.Align.CENTER
                heroPaint.textSize = 148f
                heroPaint.color = Color.argb((255 * ease).toInt(), 255, 255, 255)
                canvas.drawText("${data.totalMinutes}", w / 2f, h / 2f - 20f + lift, heroPaint)

                subPaint.textSize = 38f
                subPaint.color = Color.argb((210 * ease).toInt(), 255, 255, 255)
                canvas.drawText("minutes listened", w / 2f, h / 2f + 56f + lift, subPaint)

                subPaint.textSize = 28f
                subPaint.color = ColorUtils.setAlphaComponent(data.accentColor, (220 * ease).toInt())
                canvas.drawText("${data.totalPlays} total plays", w / 2f, h / 2f + 128f + lift, subPaint)
            }
            1 -> {
                val topTrack = data.topTracks.firstOrNull()
                heroPaint.textAlign = Paint.Align.CENTER
                subPaint.textSize = 28f
                subPaint.color = ColorUtils.setAlphaComponent(data.accentColor, (220 * ease).toInt())
                canvas.drawText("TOP ARTIST", w / 2f, h / 2f - 170f + lift, subPaint)

                heroPaint.textSize = 68f
                heroPaint.color = Color.argb((255 * ease).toInt(), 255, 255, 255)
                canvas.drawText(TextUtils.ellipsize(data.topArtist.ifBlank { "—" }, heroPaint, cw - 110f, TextUtils.TruncateAt.END).toString(), w / 2f, h / 2f - 88f + lift, heroPaint)

                if (topTrack != null) {
                    subPaint.textSize = 28f
                    subPaint.color = ColorUtils.setAlphaComponent(data.accentColor, (220 * ease).toInt())
                    canvas.drawText("MOST PLAYED TRACK", w / 2f, h / 2f + 46f + lift, subPaint)

                    heroPaint.textSize = 52f
                    canvas.drawText(TextUtils.ellipsize(topTrack.title, heroPaint, cw - 110f, TextUtils.TruncateAt.END).toString(), w / 2f, h / 2f + 116f + lift, heroPaint)

                    subPaint.textSize = 30f
                    subPaint.color = Color.argb((180 * ease).toInt(), 255, 255, 255)
                    canvas.drawText("${topTrack.playCount} plays", w / 2f, h / 2f + 174f + lift, subPaint)
                }
            }
            else -> {
                heroPaint.textAlign = Paint.Align.LEFT
                subPaint.textAlign = Paint.Align.LEFT
                val startX = cl + 68f
                val maxW = cw - 136f
                var y = ct + 230f + lift
                val maxPlays = (data.topTracks.maxOfOrNull { it.playCount } ?: 1).coerceAtLeast(1)
                data.topTracks.take(5).forEachIndexed { idx, track ->
                    heroPaint.textSize = 38f
                    heroPaint.color = Color.argb((255 * ease).toInt(), 255, 255, 255)
                    val label = "${idx + 1}.  ${track.title}"
                    canvas.drawText(TextUtils.ellipsize(label, heroPaint, maxW, TextUtils.TruncateAt.END).toString(), startX, y, heroPaint)
                    subPaint.textSize = 24f
                    subPaint.color = Color.argb((165 * ease).toInt(), 255, 255, 255)
                    canvas.drawText("${track.artist} · ${track.playCount} plays", startX + 54f, y + 36f, subPaint)
                    val frac = (track.playCount.toFloat() / maxPlays.toFloat()) * ease
                    barPaint.color = Color.argb(38, 255, 255, 255)
                    rect.set(startX + 54f, y + 54f, startX + maxW, y + 64f)
                    canvas.drawRoundRect(rect, 5f, 5f, barPaint)
                    barPaint.color = data.accentColor
                    rect.set(startX + 54f, y + 54f, startX + 54f + (maxW - 54f) * frac, y + 64f)
                    canvas.drawRoundRect(rect, 5f, 5f, barPaint)
                    y += 150f
                }
            }
        }

        // Bottom slide progress bar
        val pLeft = cl + 68f
        val pRight = cr - 68f
        val pY = cb - 68f
        val overall = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        barPaint.color = Color.argb(42, 255, 255, 255)
        rect.set(pLeft, pY, pRight, pY + 7f)
        canvas.drawRoundRect(rect, 4f, 4f, barPaint)
        barPaint.color = Color.WHITE
        rect.set(pLeft, pY, pLeft + (pRight - pLeft) * overall, pY + 7f)
        canvas.drawRoundRect(rect, 4f, 4f, barPaint)
    }
}

@OptIn(UnstableApi::class)
object ReplayVideoExporter {
    suspend fun exportReplayVideo(
        context: Context,
        data: ReplayStatsData,
        onProgress: (Int) -> Unit = {},
    ): File? {
        val folder = File(context.cacheDir, "shared_replay_video").apply { mkdirs() }
        val outFile = File(folder, "nekodeck_replay.mp4")
        val basePng = File(folder, "replay_base.png")
        if (outFile.exists()) outFile.delete()

        val renderer = ReplayVideoRenderer(data)
        withContext(Dispatchers.IO) {
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.rgb(6, 5, 9))
            basePng.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
            bmp.recycle()
        }

        val overlay = object : BitmapOverlay() {
            private val bmp = Bitmap.createBitmap(renderer.width, renderer.height, Bitmap.Config.ARGB_8888)
            private val c = Canvas(bmp)
            private var lastBucket = Long.MIN_VALUE
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val bucket = ((presentationTimeUs / 1000L).coerceAtLeast(0L) / 40L) * 40L
                if (bucket != lastBucket) {
                    renderer.render(c, bucket)
                    lastBucket = bucket
                }
                return bmp
            }
        }

        val videoItem = EditedMediaItem.Builder(
            MediaItem.Builder()
                .setUri(Uri.fromFile(basePng))
                .setMimeType(MimeTypes.IMAGE_PNG)
                .setImageDurationMs(renderer.durationMs)
                .build(),
        )
            .setFrameRate(24)
            .setEffects(
                Effects(
                    emptyList(),
                    listOf(Presentation.createForWidthAndHeight(renderer.width, renderer.height, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)),
                ),
            )
            .build()

        val composition = Composition.Builder(listOf(EditedMediaItemSequence.Builder(videoItem).build()))
            .setEffects(Effects(emptyList(), listOf(OverlayEffect(listOf(overlay)))))
            .build()

        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val handler = Handler(Looper.getMainLooper())
                val holder = ProgressHolder()
                var tfRef: Transformer? = null
                val poll = object : Runnable {
                    override fun run() {
                        if (!cont.isActive) return
                        val tf = tfRef
                        if (tf != null && tf.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress.coerceIn(0, 100))
                        }
                        handler.postDelayed(this, 100L)
                    }
                }
                val tf = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setEncoderFactory(
                        DefaultEncoderFactory.Builder(context)
                            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(4_500_000).build())
                            .build(),
                    )
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            handler.removeCallbacks(poll)
                            onProgress(100)
                            if (cont.isActive) cont.resume(outFile.takeIf { it.exists() && it.length() > 0L })
                        }

                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            handler.removeCallbacks(poll)
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                    .build()
                tfRef = tf
                cont.invokeOnCancellation {
                    handler.removeCallbacks(poll)
                    tf.cancel()
                }
                tf.start(composition, outFile.absolutePath)
                handler.postDelayed(poll, 100L)
            }
        }
    }
}
