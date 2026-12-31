package com.noescape.nekodeck.ui.component.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.noescape.nekodeck.models.MediaMetadata
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun LyricsShareVideoDialog(
    mediaMetadata: MediaMetadata?,
    songTitle: String,
    artists: String,
    lines: List<ShareVideoLine>,
    canvasVideoUrl: String? = null,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Freeze the song snapshot when the dialog opens so skipping tracks in the background never mutates the export.
    val lockedSongId = remember { mediaMetadata?.id.orEmpty() }
    val lockedTitle = remember { songTitle }
    val lockedArtists = remember { artists }
    val lockedAlbum = remember { mediaMetadata?.album?.title }
    val lockedArtworkUrl = remember { mediaMetadata?.thumbnailUrl }
    val lockedLines = remember { lines }
    val lockedCanvasUrl = remember { canvasVideoUrl }

    var format by remember { mutableStateOf(ShareVideoFormat.SQUARE) }
    var cardStyle by remember { mutableStateOf(VideoCardStyle.LENS_GLASS) }
    var includeAudio by remember { mutableStateOf(true) }
    var resolvedCanvasUrl by remember { mutableStateOf(lockedCanvasUrl) }
    var resolvedCanvasSource by remember { mutableStateOf<com.noescape.nekodeck.canvas.CanvasSource?>(null) }
    var useMotionBackdrop by remember { mutableStateOf(!lockedCanvasUrl.isNullOrBlank()) }
    var artworkBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractedPeaks by remember { mutableStateOf<FloatArray?>(null) }
    var previewAudioPlaying by remember { mutableStateOf(false) }
    var accentColor by remember { mutableIntStateOf(android.graphics.Color.rgb(255, 132, 92)) }
    var glowColor by remember { mutableIntStateOf(android.graphics.Color.rgb(185, 48, 24)) }

    // Auto-resolve Motion Art / Canvas video for the locked song if not already passed in
    LaunchedEffect(lockedSongId, lockedTitle, lockedArtists) {
        if (!resolvedCanvasUrl.isNullOrBlank() || lockedTitle.isBlank()) return@LaunchedEffect
        val primaryArtist = lockedArtists.substringBefore(',').trim()
        val found =
            withContext(Dispatchers.IO) {
                runCatching {
                    val cached =
                        com.noescape.nekodeck.ui.player.CanvasArtworkPlaybackCache
                            .get(lockedSongId, preferCachedOnly = true)
                    val cachedUrl = cached?.preferredVerticalAnimationUrl ?: cached?.preferredAnimationUrl
                    if (cached != null && !cachedUrl.isNullOrBlank()) return@runCatching cachedUrl to cached.source

                    val apple =
                        com.noescape.nekodeck.canvas.NekoDeckCanvas.getBySongArtist(
                            song = lockedTitle,
                            artist = primaryArtist,
                            storefront = "us",
                            source = com.noescape.nekodeck.canvas.CanvasSource.APPLE_MUSIC,
                        )
                    val appleUrl = apple?.preferredVerticalAnimationUrl ?: apple?.preferredAnimationUrl
                    if (apple != null && !appleUrl.isNullOrBlank()) return@runCatching appleUrl to apple.source

                    val better =
                        com.noescape.nekodeck.canvas.NekoDeckCanvas.getBySongArtist(
                            song = lockedTitle,
                            artist = primaryArtist,
                            storefront = "us",
                            source = com.noescape.nekodeck.canvas.CanvasSource.BETTER_LYRICS,
                        )
                    val betterUrl = better?.preferredVerticalAnimationUrl ?: better?.preferredAnimationUrl
                    if (better != null && !betterUrl.isNullOrBlank()) return@runCatching betterUrl to better.source

                    val tidal =
                        com.noescape.nekodeck.canvas.TidalCanvasProvider.getBySongArtist(
                            song = lockedTitle,
                            artist = primaryArtist,
                            storefront = "us",
                        )
                    val tidalUrl = tidal?.preferredVerticalAnimationUrl ?: tidal?.preferredAnimationUrl
                    if (tidal != null && !tidalUrl.isNullOrBlank()) tidalUrl to tidal.source else null
                }.getOrNull()
            }
        if (found != null && found.first.isNotBlank()) {
            resolvedCanvasUrl = found.first
            resolvedCanvasSource = found.second
            useMotionBackdrop = true
        }
    }

    var isExporting by remember { mutableStateOf(false) }
    var exportJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var lastExportFile by remember { mutableStateOf<File?>(null) }

    val clipWindow = remember(lockedLines) { buildVideoClipWindow(lockedLines) }

    LaunchedEffect(lockedArtworkUrl) {
        val url = lockedArtworkUrl ?: return@LaunchedEffect
        val loaded =
            withContext(Dispatchers.IO) {
                runCatching {
                    val loader = ImageLoader(context)
                    val request =
                        ImageRequest.Builder(context)
                            .data(url)
                            .allowHardware(false)
                            .build()
                    loader.execute(request).image?.toBitmap()?.copy(Bitmap.Config.ARGB_8888, false)
                }.getOrNull()
            }
        artworkBitmap = loaded
        if (loaded != null) {
            withContext(Dispatchers.Default) {
                val p = Palette.from(loaded).generate()
                val vibrant = p.getVibrantColor(p.getLightVibrantColor(android.graphics.Color.rgb(255, 132, 92)))
                val dark = p.getDarkVibrantColor(p.getMutedColor(android.graphics.Color.rgb(185, 48, 24)))
                accentColor = vibrant
                glowColor = dark
            }
        }
    }

    val showLiveMotion = useMotionBackdrop && !resolvedCanvasUrl.isNullOrBlank()
    val config =
        remember(lockedSongId, lockedTitle, lockedArtists, lockedAlbum, clipWindow, artworkBitmap, format, cardStyle, extractedPeaks, accentColor, glowColor, showLiveMotion) {
            LensVideoConfig(
                songId = lockedSongId,
                title = lockedTitle,
                artist = lockedArtists,
                album = lockedAlbum,
                lines = clipWindow.relativeLines,
                artwork = artworkBitmap,
                format = format,
                durationMs = clipWindow.durationMs,
                accentColor = accentColor,
                glowColor = glowColor,
                style = cardStyle,
                waveformPeaks = extractedPeaks,
                transparentBackdrop = showLiveMotion,
            )
        }

    // Optional live audio preview player synced to the dialog clock
    val previewPlayer = remember {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { previewPlayer.release() }
    }
    LaunchedEffect(previewAudioPlaying, isExporting) {
        if (!previewAudioPlaying || isExporting) {
            previewPlayer.pause()
            return@LaunchedEffect
        }
        val url = withContext(Dispatchers.IO) {
            val cm = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return@withContext null
            com.noescape.nekodeck.utils.YTPlayerUtils.playerResponseForPlayback(
                videoId = lockedSongId,
                audioQuality = com.noescape.nekodeck.constants.AudioQuality.AUTO,
                connectivityManager = cm,
            ).getOrNull()?.streamUrl
        }
        if (url != null) {
            val item =
                androidx.media3.common.MediaItem.Builder()
                    .setUri(url)
                    .setClippingConfiguration(
                        androidx.media3.common.MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clipWindow.startMs)
                            .setEndPositionMs(clipWindow.endMs.coerceAtLeast(clipWindow.startMs + 2000L))
                            .build(),
                    )
                    .build()
            previewPlayer.setMediaItem(item)
            previewPlayer.prepare()
            previewPlayer.playWhenReady = true
            if (extractedPeaks == null) {
                extractedPeaks = AudioWaveformExtractor.extractPeaks(url, clipWindow.startMs, clipWindow.endMs)
            }
        } else {
            previewAudioPlaying = false
            Toast.makeText(context, "Preview audio unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    // Live 60fps looping preview clock so users see the Lens Glass card & karaoke sweep animate smoothly.
    var previewClockMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(clipWindow.durationMs, isExporting) {
        if (isExporting) return@LaunchedEffect
        val startNs = withFrameNanos { it }
        val dur = clipWindow.durationMs.coerceAtLeast(1L)
        while (isActive) {
            val nowNs = withFrameNanos { it }
            previewClockMs = ((nowNs - startNs) / 1_000_000L) % dur
        }
    }

    val previewRenderer = remember(config) { LensLyricsVideoRenderer(config) }
    val previewBitmap =
        remember(format) {
            Bitmap.createBitmap(format.width, format.height, Bitmap.Config.ARGB_8888)
        }
    val previewCanvas = remember(previewBitmap) { Canvas(previewBitmap) }
    LaunchedEffect(previewRenderer, previewClockMs) {
        previewRenderer.render(previewCanvas, previewClockMs)
    }

    fun startExport(saveOnly: Boolean) {
        if (isExporting) return
        val cached = lastExportFile
        if (cached != null && cached.exists() && cached.length() > 0L && !saveOnly) {
            LyricsShareVideoExporter.shareVideoFile(context, cached, lockedTitle)
            return
        }
        isExporting = true
        exportProgress = 0
        statusText = "Preparing…"
        exportJob =
            scope.launch {
                val outcome =
                    LyricsShareVideoExporter.exportVideo(
                        context = context,
                        config = config,
                        clipStartMs = clipWindow.startMs,
                        clipEndMs = clipWindow.endMs,
                        includeAudio = includeAudio,
                        canvasVideoUrl = resolvedCanvasUrl?.takeIf { useMotionBackdrop },
                        onStatus = { statusText = it },
                        onProgress = { exportProgress = it },
                    )
                isExporting = false
                exportJob = null
                if (outcome == null) {
                    statusText = null
                    Toast.makeText(context, "Couldn't export video.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val file = outcome.file
                lastExportFile = file
                statusText =
                    when {
                        outcome.hasAudio -> "Ready with music"
                        includeAudio -> "Ready (audio unavailable — silent)"
                        else -> "Ready (silent)"
                    }
                if (saveOnly) {
                    val saved =
                        withContext(Dispatchers.IO) {
                            LyricsShareVideoExporter.saveVideoToGallery(context, file, lockedTitle)
                        }
                    Toast.makeText(
                        context,
                        if (saved) "Saved to Movies/NekoDeck" else "Couldn't save video",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    LyricsShareVideoExporter.shareVideoFile(context, file, lockedTitle)
                }
            }
    }

    Dialog(
        onDismissRequest = { if (!isExporting) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E0C0E),
            tonalElevation = 8.dp,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .widthIn(max = 520.dp)
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Share Lyrics Video",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            "${clipWindow.durationMs / 1000L}s · ${clipWindow.relativeLines.size} lines · ${format.label}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.56f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.clickable(enabled = !isExporting) { onDismissRequest() },
                    ) {
                        Text(
                            "Close",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }

                // Live Lens Glass video preview (with real looping Canvas Motion Art underneath when active!)
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                when (format) {
                                    ShareVideoFormat.STORY -> 9f / 16f
                                    ShareVideoFormat.WIDE -> 16f / 9f
                                    ShareVideoFormat.SQUARE -> 1f
                                },
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF060405))
                            .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showLiveMotion) {
                        com.noescape.nekodeck.ui.player.CanvasArtworkPlayer(
                            source = resolvedCanvasSource ?: com.noescape.nekodeck.canvas.CanvasSource.APPLE_MUSIC,
                            primaryUrl = resolvedCanvasUrl,
                            fallbackUrl = null,
                            isPlaying = true,
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
                    }
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Lyrics video preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Visual Style Switcher (Lens Glass / Polaroid / Kinetic)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoCardStyle.entries.forEach { candidate ->
                        val selected = candidate == cardStyle
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) Color.White.copy(alpha = 0.55f) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    ).clickable(enabled = !isExporting) {
                                        if (cardStyle != candidate) {
                                            cardStyle = candidate
                                            lastExportFile = null
                                        }
                                    }.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                candidate.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                            )
                        }
                    }
                }

                // Format toggle (Square 1:1 / Story 9:16 / Wide 16:9)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareVideoFormat.entries.forEach { candidate ->
                        val selected = candidate == format
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                                    .clickable(enabled = !isExporting) {
                                        if (format != candidate) {
                                            format = candidate
                                            lastExportFile = null
                                        }
                                    }
                                    .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                candidate.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color(0xFF0A080A) else Color.White.copy(alpha = 0.80f),
                            )
                        }
                    }
                }

                // Preview audio button + Motion Canvas toggle (if available)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (previewAudioPlaying) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f),
                        modifier =
                            Modifier
                                .weight(1f)
                                .clickable(enabled = !isExporting) { previewAudioPlaying = !previewAudioPlaying },
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (previewAudioPlaying) "Stop Audio Preview" else "Preview Audio",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                    if (!resolvedCanvasUrl.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (useMotionBackdrop) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isExporting) {
                                        useMotionBackdrop = !useMotionBackdrop
                                        lastExportFile = null
                                    },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (useMotionBackdrop) "Motion Art: ON" else "Motion Art: OFF",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Include Music toggle
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include music", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text("Clips the matching audio for the selected lyrics", fontSize = 11.sp, color = Color.White.copy(alpha = 0.52f))
                    }
                    Switch(
                        checked = includeAudio,
                        enabled = !isExporting,
                        onCheckedChange = {
                            includeAudio = it
                            lastExportFile = null
                        },
                    )
                }

                if (isExporting || statusText != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(statusText.orEmpty(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f))
                            if (isExporting) {
                                Text("$exportProgress%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        if (isExporting) {
                            LinearProgressIndicator(
                                progress = { exportProgress / 100f },
                                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.14f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isExporting) {
                                exportJob?.cancel()
                                exportJob = null
                                isExporting = false
                                statusText = "Cancelled"
                            } else {
                                startExport(saveOnly = true)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (isExporting) "Cancel" else "Save", fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    Button(
                        onClick = { startExport(saveOnly = false) },
                        enabled = !isExporting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A080A)),
                        modifier = Modifier.weight(1.4f).height(48.dp),
                    ) {
                        Text(if (isExporting) "Exporting…" else "Share Video", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
