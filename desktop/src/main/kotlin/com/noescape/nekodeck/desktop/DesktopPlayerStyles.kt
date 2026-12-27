package com.noescape.nekodeck.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun DesktopNowPlayingOverlay(
    track: DesktopTrack,
    style: DesktopPlayerStyle,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    vm: DesktopViewModel,
    onCollapse: () -> Unit,
) {
    val lines by vm.lyrics.collectAsState()
    val loadingLyrics by vm.isLoadingLyrics.collectAsState()
    val providerName by vm.lyricsProviderName.collectAsState()
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()
    val eqPreset by vm.eqPreset.collectAsState()
    val volume by vm.player.volume.collectAsState()
    val palette by vm.accentPalette.collectAsState()
    val activeIdx = remember(lines, positionMs) { lines.indexOfLast { it.timeMs <= positionMs + 300L } }
    val accent = palette.secondary

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF09090D))) {
        when (style) {
            DesktopPlayerStyle.IMMERSIVE_EXTENDED ->
                ImmersiveExtendedPlayerBody(
                    track = track,
                    lines = lines,
                    loadingLyrics = loadingLyrics,
                    providerName = providerName,
                    activeIdx = activeIdx,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = isLiked,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    eqPreset = eqPreset,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    volume = volume,
                    accent = accent,
                    vm = vm,
                    onOpenQueue = { onCollapse(); vm.selectLibrarySection(LibrarySection.QUEUE); vm.selectTab(DesktopTab.LIBRARY) },
                )
            DesktopPlayerStyle.IMMERSIVE ->
                ImmersivePlayerBody(track, lines, loadingLyrics, activeIdx, isPlaying, isLoading, isLiked, positionMs, durationMs, accent, vm)
            DesktopPlayerStyle.SLANT ->
                SlantPlayerBody(track, lines, loadingLyrics, activeIdx, isPlaying, isLoading, isLiked, positionMs, durationMs, accent, vm, onCollapse)
            DesktopPlayerStyle.EDITORIAL ->
                EditorialPlayerBody(track, lines, loadingLyrics, activeIdx, isPlaying, isLoading, isLiked, positionMs, durationMs, accent, vm)
            DesktopPlayerStyle.CLASSIC ->
                ClassicPlayerBody(track, lines, loadingLyrics, activeIdx, isPlaying, isLoading, isLiked, positionMs, durationMs, accent, vm)
        }

        Row(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable(onClick = onCollapse),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp))
            }

            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.44f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DesktopPlayerStyle.entries.forEach { candidate ->
                    val selected = candidate == style
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { vm.setPlayerStyle(candidate) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            candidate.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                        )
                    }
                }
            }

            Spacer(Modifier.size(40.dp))
        }
    }
}

@Composable
private fun ImmersiveExtendedPlayerBody(
    track: DesktopTrack,
    lines: List<LyricLine>,
    loadingLyrics: Boolean,
    providerName: String?,
    activeIdx: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    eqPreset: EqPreset,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    accent: Color,
    vm: DesktopViewModel,
    onOpenQueue: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize())
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.42f),
                            0.28f to Color.Black.copy(alpha = 0.14f),
                            0.55f to Color(0xFF0A0A0F).copy(alpha = 0.72f),
                            0.82f to Color(0xFF08080C).copy(alpha = 0.92f),
                            1f to Color(0xFF050508).copy(alpha = 0.98f),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!providerName.isNullOrBlank()) {
                Box(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        "LYRICS · ${providerName.uppercase()}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = accent,
                    )
                }
            }
            AnimatedLyricStrip(lines, loadingLyrics, activeIdx, accent)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(track.artist, track.album?.takeIf { it.isNotBlank() }).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { vm.toggleLike(track) }) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isLiked) accent else Color.White, modifier = Modifier.size(26.dp))
                }
            }

            PlayerSeekBar(positionMs, durationMs, accent, vm::playerSeek)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { vm.cycleEqPreset() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Equalizer, null, tint = accent, modifier = Modifier.size(16.dp))
                        Text("EQ: ${eqPreset.label}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    IconButton(onClick = onOpenQueue) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White.copy(alpha = 0.85f))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = vm::toggleShuffle) {
                        Icon(Icons.Rounded.Shuffle, null, tint = if (shuffleEnabled) accent else Color.White.copy(alpha = 0.55f), modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = vm::playPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Box(modifier = Modifier.size(66.dp).clip(CircleShape).background(accent).clickable { vm.player.togglePlayPause() }, contentAlignment = Alignment.Center) {
                        if (isLoading) CircularProgressIndicator(strokeWidth = 2.5.dp, color = Color(0xFF0A0A0E), modifier = Modifier.size(28.dp))
                        else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0A0E), modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = { vm.playNext(allowAutoRadio = false) }) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = vm::cycleRepeat) {
                        Icon(
                            if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            null,
                            tint = if (repeatMode != RepeatMode.OFF) accent else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Row(modifier = Modifier.width(140.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                    Slider(
                        value = volume,
                        onValueChange = vm.player::setVolume,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ImmersivePlayerBody(
    track: DesktopTrack,
    lines: List<LyricLine>,
    loadingLyrics: Boolean,
    activeIdx: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    vm: DesktopViewModel,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize())
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.35f to Color.Black.copy(alpha = 0.18f),
                            0.62f to Color(0xFF0A0A0E).copy(alpha = 0.78f),
                            1f to Color(0xFF07070A).copy(alpha = 0.96f),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnimatedLyricStrip(lines, loadingLyrics, activeIdx, accent)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { vm.toggleLike(track) }) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isLiked) accent else Color.White, modifier = Modifier.size(26.dp))
                }
            }
            PlayerSeekBar(positionMs, durationMs, accent, vm::playerSeek)
            PlayerTransportRow(isPlaying, isLoading, accent, vm)
        }
    }
}

@Composable
private fun EditorialPlayerBody(
    track: DesktopTrack,
    lines: List<LyricLine>,
    loadingLyrics: Boolean,
    activeIdx: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    vm: DesktopViewModel,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize().blur(56.dp))
        Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0E).copy(alpha = 0.78f)))

        Row(
            modifier = Modifier.fillMaxSize().padding(start = 48.dp, end = 48.dp, top = 76.dp, bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                PlayerArtwork(track.thumbnailUrl, vm, Modifier.size(340.dp).clip(RoundedCornerShape(28.dp)).border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(track.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.70f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                PlayerSeekBar(positionMs, durationMs, accent, vm::playerSeek)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.toggleLike(track) }) {
                        Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isLiked) accent else Color.White)
                    }
                    PlayerTransportRow(isPlaying, isLoading, accent, vm)
                    Spacer(Modifier.size(48.dp))
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (loadingLyrics) {
                    CircularProgressIndicator(color = accent)
                } else if (lines.isEmpty()) {
                    Text("♪ Instrumental", style = MaterialTheme.typography.headlineMedium, color = Color.White.copy(alpha = 0.6f))
                } else {
                    LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 80.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        itemsIndexed(lines) { idx, line ->
                            val active = idx == activeIdx
                            Text(
                                text = line.text,
                                style = if (active) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (active) accent else Color.White.copy(alpha = 0.30f),
                                modifier = Modifier.clickable { vm.player.seekTo(line.timeMs) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicPlayerBody(
    track: DesktopTrack,
    lines: List<LyricLine>,
    loadingLyrics: Boolean,
    activeIdx: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    vm: DesktopViewModel,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize().blur(64.dp))
        Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0E).copy(alpha = 0.72f)))

        Column(
            modifier = Modifier.align(Alignment.Center).widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            PlayerArtwork(track.thumbnailUrl, vm, Modifier.size(320.dp).clip(RoundedCornerShape(28.dp)).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp)))
            AnimatedLyricStrip(lines, loadingLyrics, activeIdx, accent)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { vm.toggleLike(track) }) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (isLiked) accent else Color.White)
                }
            }
            PlayerSeekBar(positionMs, durationMs, accent, vm::playerSeek)
            PlayerTransportRow(isPlaying, isLoading, accent, vm)
        }
    }
}

@Composable
private fun SlantPlayerBody(
    track: DesktopTrack,
    lines: List<LyricLine>,
    loadingLyrics: Boolean,
    activeIdx: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    vm: DesktopViewModel,
    onCollapse: () -> Unit,
) {
    val density = LocalDensity.current
    val leftFrac = 0.56f
    val rightFrac = 0.40f
    val slashShape =
        remember {
            GenericShape { size, _ ->
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * rightFrac)
                lineTo(0f, size.height * leftFrac)
                close()
            }
        }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val leftY = heightPx * leftFrac
        val rightY = heightPx * rightFrac

        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize().blur(56.dp))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color(0xFF0D0D12).copy(alpha = 0.86f), Color.Black.copy(alpha = 0.94f))),
            ),
        )
        PlayerArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize().clip(slashShape))

        Canvas(
            modifier =
                Modifier.fillMaxSize().pointerInput(durationMs, widthPx) {
                    if (durationMs <= 0L || widthPx <= 0f) return@pointerInput
                    detectTapGestures { offset ->
                        val lineY = leftY + (rightY - leftY) * (offset.x / widthPx).coerceIn(0f, 1f)
                        if (abs(offset.y - lineY) <= 50.dp.toPx()) {
                            vm.player.seekTo(((offset.x / widthPx).coerceIn(0f, 1f) * durationMs).toLong())
                        }
                    }
                },
        ) {
            val start = Offset(0f, leftY)
            val end = Offset(size.width, rightY)
            val pEnd = Offset(start.x + (end.x - start.x) * progress, start.y + (end.y - start.y) * progress)
            drawLine(Color.Black.copy(alpha = 0.45f), Offset(start.x, start.y + 2.dp.toPx()), Offset(end.x, end.y + 2.dp.toPx()), 6.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.32f), start, end, 3.dp.toPx(), StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.35f), start, pEnd, 9.dp.toPx(), StrokeCap.Round)
            drawLine(accent, start, pEnd, 3.5.dp.toPx(), StrokeCap.Round)
        }

        Box(
            modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp).graphicsLayer { translationY = (leftY - 32.dp.toPx()).coerceAtLeast(0f) }.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(formatDesktopTime(positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
        Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp).graphicsLayer { translationY = (rightY - 30.dp.toPx()).coerceAtLeast(0f) }.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(if (durationMs > 0L) formatDesktopTime(durationMs) else "--:--", style = MaterialTheme.typography.labelSmall, color = Color.White)
        }

        val lyricsTopDp = maxHeight * leftFrac + 22.dp
        Box(
            modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().height((maxHeight - lyricsTopDp - 108.dp).coerceAtLeast(90.dp)).graphicsLayer { translationY = with(density) { lyricsTopDp.toPx() } }.padding(start = 32.dp, end = 120.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            AnimatedLyricStrip(lines, loadingLyrics, activeIdx, accent)
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SlantCircleAction(Icons.AutoMirrored.Rounded.QueueMusic) { onCollapse(); vm.selectTab(DesktopTab.LIBRARY) }
            SlantCircleAction(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (isLiked) accent else Color.White) { vm.toggleLike(track) }
            SlantCircleAction(Icons.Rounded.SkipPrevious, onClick = vm::playPrevious)
            Box(modifier = Modifier.size(62.dp).clip(CircleShape).background(accent).clickable { vm.player.togglePlayPause() }, contentAlignment = Alignment.Center) {
                if (isLoading) CircularProgressIndicator(strokeWidth = 2.5.dp, color = Color(0xFF0A0A0E), modifier = Modifier.size(26.dp))
                else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0A0E), modifier = Modifier.size(28.dp))
            }
            SlantCircleAction(Icons.Rounded.SkipNext, onClick = { vm.playNext() })
            SlantCircleAction(Icons.Rounded.Close, onClick = onCollapse)
        }

        Column(modifier = Modifier.align(Alignment.BottomStart).padding(start = 32.dp, end = 120.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.artist.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.9.sp), color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.title.uppercase(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AnimatedLyricStrip(lines: List<LyricLine>, loading: Boolean, activeIdx: Int, accent: Color) {
    if (loading) {
        Text("♪ Loading lyrics…", style = MaterialTheme.typography.headlineSmall, color = Color.White.copy(alpha = 0.72f))
    } else if (lines.isEmpty() || activeIdx < 0) {
        Text("♪ Instrumental", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.78f))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lines.getOrNull(activeIdx - 1)?.text?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.34f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            AnimatedContent(
                targetState = lines.getOrNull(activeIdx)?.text.orEmpty(),
                transitionSpec = { (fadeIn(tween(240)) + slideInVertically { it / 2 }) togetherWith (fadeOut(tween(140)) + slideOutVertically { -it / 2 }) },
                label = "lyricStrip",
            ) { line ->
                Text(line, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            lines.getOrNull(activeIdx + 1)?.text?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.44f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PlayerSeekBar(positionMs: Long, durationMs: Long, accent: Color, onSeek: (Long) -> Unit) {
    val safeDur = durationMs.coerceAtLeast(1L)
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f),
            onValueChange = { frac -> onSeek((frac * safeDur).toLong()) },
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth().height(24.dp),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDesktopTime(positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
            Text(if (durationMs > 0L) formatDesktopTime(durationMs) else "--:--", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun PlayerTransportRow(isPlaying: Boolean, isLoading: Boolean, accent: Color, vm: DesktopViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = vm::playPrevious) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        Box(modifier = Modifier.size(62.dp).clip(CircleShape).background(accent).clickable { vm.player.togglePlayPause() }, contentAlignment = Alignment.Center) {
            if (isLoading) CircularProgressIndicator(strokeWidth = 2.5.dp, color = Color(0xFF0A0A0E), modifier = Modifier.size(26.dp))
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0A0E), modifier = Modifier.size(30.dp))
        }
        IconButton(onClick = { vm.playNext() }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
    }
}

@Composable
private fun SlantCircleAction(icon: ImageVector, tint: Color = Color.White.copy(alpha = 0.92f), onClick: () -> Unit) {
    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PlayerArtwork(url: String?, vm: DesktopViewModel, modifier: Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) { bitmap = vm.loadArtwork(url) }
    Box(modifier = modifier.background(Color(0xFF18181D)), contentAlignment = Alignment.Center) {
        val img = bitmap
        if (img != null) Image(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.45f))
    }
}

private fun DesktopViewModel.playerSeek(ms: Long) = player.seekTo(ms)

internal fun formatDesktopTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
