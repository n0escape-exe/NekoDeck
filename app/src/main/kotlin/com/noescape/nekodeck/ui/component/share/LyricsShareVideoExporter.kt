package com.noescape.nekodeck.ui.component.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.core.content.getSystemService
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Clock
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultAssetLoaderFactory
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.noescape.nekodeck.constants.AudioQuality
import com.noescape.nekodeck.utils.YTPlayerUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class VideoClipWindow(
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val relativeLines: List<ShareVideoLine>,
)

fun buildVideoClipWindow(
    lines: List<ShareVideoLine>,
    fallbackDurationMs: Long = 12_000L,
): VideoClipWindow {
    val maxDurationMs = 600_000L // up to 10 minutes (full song)
    val minDurationMs = 4_000L

    val timed = lines.filter { it.startMs != null }.sortedBy { it.startMs }
    if (timed.isEmpty()) {
        val dur = fallbackDurationMs.coerceIn(minDurationMs, 18_000L)
        return VideoClipWindow(
            startMs = 0L,
            endMs = dur,
            durationMs = dur,
            relativeLines = lines,
        )
    }

    val startMs = (timed.first().startMs ?: 0L).coerceAtLeast(0L)
    val lastLine = timed.last()
    val lastEnd =
        lastLine.endMs?.takeIf { it > (lastLine.startMs ?: 0L) + 1200L }
            ?: ((lastLine.startMs ?: startMs) + 3800L)
    val durationMs = (lastEnd - startMs).coerceIn(minDurationMs, maxDurationMs)
    val endMs = startMs + durationMs

    val relLines =
        timed.map { line ->
            val relStart = ((line.startMs ?: startMs) - startMs).coerceAtLeast(0L)
            val relEnd = line.endMs?.let { (it - startMs).coerceAtLeast(relStart + 800L) }
            line.copy(startMs = relStart, endMs = relEnd)
        }

    return VideoClipWindow(
        startMs = startMs,
        endMs = endMs,
        durationMs = durationMs,
        relativeLines = relLines,
    )
}

data class ExportOutcome(
    val file: File,
    val hasAudio: Boolean,
)

@OptIn(UnstableApi::class)
object LyricsShareVideoExporter {
    private const val SHARE_DIR = "shared_lyrics_video"
    private const val OUTPUT_NAME = "nekodeck_lyrics_video.mp4"
    private const val BASE_PNG_NAME = "lens_base_frame.png"
    private const val FRAME_RATE = 24
    private const val BITRATE_BPS = 4_500_000

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    suspend fun exportVideo(
        context: Context,
        config: LensVideoConfig,
        clipStartMs: Long,
        clipEndMs: Long,
        includeAudio: Boolean,
        canvasVideoUrl: String? = null,
        onStatus: (String) -> Unit = {},
        onProgress: (Int) -> Unit = {},
    ): ExportOutcome? {
        val folder = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
        val outFile = File(folder, OUTPUT_NAME)
        val basePng = File(folder, BASE_PNG_NAME)
        if (outFile.exists()) outFile.delete()

        val width = config.format.width and 1.inv()
        val height = config.format.height and 1.inv()
        val durationMs = config.durationMs.coerceAtLeast(4_000L)

        // Generate a black base PNG frame held for the duration; SyncedLensOverlay paints every frame.
        val baseOk =
            withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.rgb(6, 4, 5))
                    basePng.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
                    bmp.recycle()
                    true
                }.getOrDefault(false)
            }
        if (!baseOk) return null

        val playbackData =
            if (includeAudio && config.songId.isNotBlank()) {
                onStatus("Fetching audio stream…")
                withContext(Dispatchers.IO) {
                    val cm = context.getSystemService<ConnectivityManager>() ?: return@withContext null
                    YTPlayerUtils.playerResponseForPlayback(
                        videoId = config.songId,
                        audioQuality = AudioQuality.AUTO,
                        connectivityManager = cm,
                    ).onFailure { err ->
                        Log.e("LyricsVideoExport", "Stream resolve failed: ${err.message}", err)
                    }.getOrNull()
                }
            } else {
                null
            }

        // Extract real audio-reactive waveform peaks if not already provided
        val peaks =
            if (playbackData != null && config.waveformPeaks == null) {
                onStatus("Analyzing waveform…")
                val trackLenMs = (playbackData.videoDetails?.lengthSeconds?.toLongOrNull() ?: 0L) * 1000L
                val safeEndMs = if (trackLenMs > 0L) minOf(clipEndMs, trackLenMs) else clipEndMs
                AudioWaveformExtractor.extractPeaks(
                    url = playbackData.streamUrl,
                    startMs = clipStartMs,
                    endMs = safeEndMs,
                )
            } else {
                config.waveformPeaks
            }

        val hasCanvas = !canvasVideoUrl.isNullOrBlank()
        val effectiveConfig =
            config.copy(
                waveformPeaks = peaks,
                transparentBackdrop = hasCanvas,
            )
        val renderer = LensLyricsVideoRenderer(effectiveConfig)

        // Stream directly via Media3 ranged reads (no slow un-ranged full-file download stall!).
        if (playbackData != null) {
            val trackLenMs = (playbackData.videoDetails?.lengthSeconds?.toLongOrNull() ?: 0L) * 1000L
            val safeEndMs = if (trackLenMs > 0L) minOf(clipEndMs, trackLenMs) else clipEndMs

            onStatus(if (hasCanvas) "Rendering motion video…" else "Rendering video with music…")
            if (runTransform(
                    context = context,
                    basePng = basePng,
                    canvasVideoUrl = canvasVideoUrl,
                    width = width,
                    height = height,
                    durationMs = durationMs,
                    audioUrl = playbackData.streamUrl,
                    audioMimeType = null,
                    clipStartMs = clipStartMs,
                    clipEndMs = safeEndMs,
                    overlay = SyncedLensOverlay(renderer, width, height),
                    outFile = outFile,
                    onProgress = onProgress,
                )
            ) {
                return ExportOutcome(outFile, hasAudio = true)
            }
        }

        // Fall back cleanly to static aurora backdrop without canvas if needed
        val fallbackRenderer = LensLyricsVideoRenderer(effectiveConfig.copy(transparentBackdrop = false))
        onStatus("Rendering video (silent)…")
        if (runTransform(context, basePng, null, width, height, durationMs, null, null, 0L, 0L, SyncedLensOverlay(fallbackRenderer, width, height), outFile, onProgress)) {
            return ExportOutcome(outFile, hasAudio = false)
        }
        return null
    }

    private suspend fun runTransform(
        context: Context,
        basePng: File,
        canvasVideoUrl: String?,
        width: Int,
        height: Int,
        durationMs: Long,
        audioUrl: String?,
        audioMimeType: String?,
        clipStartMs: Long,
        clipEndMs: Long,
        overlay: BitmapOverlay,
        outFile: File,
        onProgress: (Int) -> Unit,
    ): Boolean {
        val videoSequence =
            if (!canvasVideoUrl.isNullOrBlank()) {
                val canvasItem =
                    EditedMediaItem.Builder(MediaItem.fromUri(canvasVideoUrl))
                        .setFrameRate(FRAME_RATE)
                        .setRemoveAudio(true)
                        .setEffects(
                            Effects(
                                emptyList(),
                                listOf(
                                    Presentation.createForWidthAndHeight(
                                        (width / 4) and 1.inv(),
                                        (height / 4) and 1.inv(),
                                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                                    ),
                                    GaussianBlur(10f),
                                    Presentation.createForWidthAndHeight(
                                        width,
                                        height,
                                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                                    ),
                                    RgbAdjustment.Builder()
                                        .setRedScale(0.45f)
                                        .setGreenScale(0.45f)
                                        .setBlueScale(0.45f)
                                        .build(),
                                ),
                            ),
                        )
                        .build()
                EditedMediaItemSequence.Builder(canvasItem).setIsLooping(true).build()
            } else {
                val videoItem =
                    EditedMediaItem.Builder(
                        MediaItem.Builder()
                            .setUri(Uri.fromFile(basePng))
                            .setMimeType(MimeTypes.IMAGE_PNG)
                            .setImageDurationMs(durationMs)
                            .build(),
                    )
                        .setFrameRate(FRAME_RATE)
                        .setEffects(
                            Effects(
                                emptyList(),
                                listOf(
                                    Presentation.createForWidthAndHeight(
                                        width,
                                        height,
                                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                                    ),
                                ),
                            ),
                        )
                        .build()
                EditedMediaItemSequence.Builder(videoItem).build()
            }

        val sequences = mutableListOf(videoSequence)
        val httpFactory =
            OkHttpDataSource.Factory(okHttpClient)
                .setUserAgent("Mozilla/5.0")
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        if (!audioUrl.isNullOrBlank()) {
            val safeStart = clipStartMs.coerceAtLeast(0L)
            val safeEnd = clipEndMs.coerceAtLeast(safeStart + 1000L)
            val mediaItemBuilder =
                MediaItem.Builder()
                    .setUri(Uri.parse(audioUrl))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(safeStart)
                            .setEndPositionMs(safeEnd)
                            .build(),
                    )
            if (!audioMimeType.isNullOrBlank()) {
                mediaItemBuilder.setMimeType(audioMimeType)
            }
            val audioItem =
                EditedMediaItem.Builder(mediaItemBuilder.build())
                    .setRemoveVideo(true)
                    .build()
            sequences += EditedMediaItemSequence.Builder(audioItem).build()
        }

        val composition =
            Composition.Builder(sequences)
                .setEffects(Effects(emptyList(), listOf(OverlayEffect(listOf(overlay)))))
                .build()

        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val handler = Handler(Looper.getMainLooper())
                val holder = ProgressHolder()
                var lastPct = -1
                var transformerRef: Transformer? = null

                val pollProgress =
                    object : Runnable {
                        override fun run() {
                            if (!cont.isActive) return
                            val tf = transformerRef
                            if (tf != null && tf.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                                val pct = holder.progress.coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                            handler.postDelayed(this, 100L)
                        }
                    }

                val transformer =
                    Transformer.Builder(context)
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .setAudioMimeType(MimeTypes.AUDIO_AAC)
                        .setAssetLoaderFactory(
                            DefaultAssetLoaderFactory(
                                context,
                                DefaultDecoderFactory.Builder(context).build(),
                                Clock.DEFAULT,
                                DefaultMediaSourceFactory(dataSourceFactory),
                                DataSourceBitmapLoader(context),
                            ),
                        )
                        .setEncoderFactory(
                            DefaultEncoderFactory.Builder(context)
                                .setRequestedVideoEncoderSettings(
                                    VideoEncoderSettings.Builder()
                                        .setBitrate(BITRATE_BPS)
                                        .build(),
                                )
                                .build(),
                        )
                        .addListener(
                            object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    handler.removeCallbacks(pollProgress)
                                    onProgress(100)
                                    if (cont.isActive) cont.resume(outFile.exists() && outFile.length() > 0L)
                                }

                                override fun onError(
                                    composition: Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException,
                                ) {
                                    Log.e(
                                        "LyricsVideoExport",
                                        "Transform error (${exportException.errorCodeName}): ${exportException.message}",
                                        exportException,
                                    )
                                    handler.removeCallbacks(pollProgress)
                                    if (cont.isActive) cont.resume(false)
                                }
                            },
                        )
                        .build()

                transformerRef = transformer
                cont.invokeOnCancellation {
                    handler.removeCallbacks(pollProgress)
                    transformer.cancel()
                }
                transformer.start(composition, outFile.absolutePath)
                handler.postDelayed(pollProgress, 100L)
            }
        }
    }

    fun shareVideoFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, "Share lyrics video"))
    }

    fun saveVideoToGallery(context: Context, file: File, title: String): Boolean {
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').ifEmpty { "nekodeck_lyrics" }
        val values =
            ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "${safeName}_${System.currentTimeMillis()}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NekoDeck")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { inp -> inp.copyTo(out) }
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrElse {
            resolver.delete(uri, null, null)
            false
        }
    }
}

@OptIn(UnstableApi::class)
private class SyncedLensOverlay(
    private val renderer: LensLyricsVideoRenderer,
    width: Int,
    height: Int,
) : BitmapOverlay() {
    private val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private var lastFrameMs: Long = Long.MIN_VALUE

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        // Quantize to ~24fps bucket so Media3 never redundantly redraws identical frames.
        val frameBucketMs = ((presentationTimeUs / 1000L).coerceAtLeast(0L) / 40L) * 40L
        if (frameBucketMs != lastFrameMs) {
            renderer.render(canvas, frameBucketMs)
            lastFrameMs = frameBucketMs
        }
        return bitmap
    }
}
