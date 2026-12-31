package com.noescape.nekodeck.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.noescape.nekodeck.R
import com.noescape.nekodeck.extensions.togglePlayPause
import com.noescape.nekodeck.lyrics.LyricsEntry
import com.noescape.nekodeck.lyrics.LyricsUtils
import com.noescape.nekodeck.models.MediaMetadata
import com.noescape.nekodeck.playback.PlayerConnection
import com.noescape.nekodeck.utils.makeTimeString
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LensPlayerContent(
    mediaMetadata: MediaMetadata,
    playbackState: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    liked: Boolean,
    lyricsRaw: String?,
    accentColor: Color,
    playerConnection: PlayerConnection,
    onToggleLike: () -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onMenuClick: () -> Unit = {},
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePos = sliderPosition ?: position
    val safeDur = duration.coerceAtLeast(1L)
    val progress = (activePos.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

    val parsedLyrics =
        remember(lyricsRaw) {
            val raw = lyricsRaw.orEmpty()
            when {
                raw.isBlank() -> emptyList()
                LyricsUtils.isTtml(raw) -> LyricsUtils.parseTtml(raw)
                raw.contains('[') -> LyricsUtils.parseLyrics(raw)
                else ->
                    raw.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("<") }
                        .map { LyricsEntry(time = -1L, text = it) }
            }.filter { it.text.isNotBlank() }
        }
    val activeLyric =
        remember(parsedLyrics, activePos) {
            val idx = parsedLyrics.indexOfLast { it.time >= 0L && it.time <= activePos + 250L }
            if (idx >= 0) parsedLyrics[idx].text else parsedLyrics.firstOrNull()?.text
        }

    val barCount = 44
    val waveform =
        remember(mediaMetadata.id) {
            val rng = Random(mediaMetadata.id.hashCode())
            FloatArray(barCount) { idx ->
                val edge = 1f - (abs(idx - (barCount - 1) / 2f) / (barCount / 2f)) * 0.25f
                (0.24f + rng.nextFloat() * 0.70f) * edge
            }
        }

    val inf = rememberInfiniteTransition(label = "lensVinyl")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylAngle",
    )
    val pulsePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
        label = "lensPulsePhase",
    )
    val beatPulse = if (isPlaying) 0.5f + 0.5f * sin(pulsePhase) else 0f

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color(0xFF060406)),
    ) {
        // Animated breathing orbital aurora glow echoing the cover accent
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.24f + 0.14f * beatPulse), Color.Transparent),
                            center = Offset(240f + 46f * sin(pulsePhase * 0.5f), 360f + 28f * kotlin.math.cos(pulsePhase * 0.4f)),
                            radius = 920f + 120f * beatPulse,
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Clean frosted album pill header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(accentColor))
                    Text(
                        mediaMetadata.album?.title?.takeIf { it.isNotBlank() } ?: "NekoDeck Lens",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier =
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable(onClick = onToggleLike),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                            contentDescription = "Like",
                            tint = if (liked) accentColor else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable(onClick = onMenuClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = "More",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Hero floating cover + live spinning peeking vinyl disc
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Breathing accent backlight halo behind the spinning peeking vinyl disc
                Box(
                    modifier =
                        Modifier
                            .offset(x = 62.dp)
                            .size((246 + (20 * beatPulse)).dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(accentColor.copy(alpha = 0.34f * beatPulse), Color.Transparent),
                                ),
                            ),
                )
                Box(
                    modifier =
                        Modifier
                            .offset(x = 62.dp)
                            .size(236.dp)
                            .graphicsLayer { rotationZ = if (isPlaying) spin else 0f }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF28282E), Color(0xFF0A0A0D), Color(0xFF1E1E24), Color(0xFF08080B)),
                                ),
                            ).border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.88f)))
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF060406)))
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF141218),
                    shadowElevation = 24.dp,
                    modifier =
                        Modifier
                            .offset(x = (-30).dp)
                            .widthIn(max = 264.dp)
                            .fillMaxWidth(0.74f)
                            .aspectRatio(1f)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp)),
                ) {
                    AsyncImage(
                        model = mediaMetadata.thumbnailUrl,
                        contentDescription = mediaMetadata.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Metadata + single-line live lyric stage inside smoked Liquid Glass card
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF121015).copy(alpha = 0.78f))
                        .border(
                            0.9.dp,
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.22f)),
                            ),
                            RoundedCornerShape(28.dp),
                        ).padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        mediaMetadata.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        mediaMetadata.artists.joinToString { it.name },
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Tappable animated active lyric line
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clickable(onClick = onLyricsClick),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    AnimatedContent(
                        targetState = activeLyric ?: "♪ Tap for full lyrics",
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically { it / 2 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                        },
                        label = "lensLyricLine",
                    ) { line ->
                        Text(
                            line,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeLyric != null) Color.White else Color.White.copy(alpha = 0.50f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Interactive refractive waveform scrubber (tap or drag to seek!)
                Canvas(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .pointerInput(duration) {
                                detectTapGestures { offset ->
                                    if (duration > 0L) {
                                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        onSliderValueChange((frac * duration).toLong())
                                        onSliderValueChangeFinished()
                                    }
                                }
                            }.pointerInput(duration) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { onSliderValueChangeFinished() },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        if (duration > 0L) {
                                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            onSliderValueChange((frac * duration).toLong())
                                        }
                                    },
                                )
                            },
                ) {
                    val padX = 14.dp.toPx()
                    val innerW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val playheadX = padX + innerW * progress
                    val lensHalf = 22.dp.toPx()
                    val gap = 3.dp.toPx()
                    val barW = ((innerW - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)

                    for (i in 0 until barCount) {
                        val cx = padX + i * (barW + gap) + barW / 2f
                        val dist = abs(cx - playheadX)
                        val lensFactor = (1f - (dist / lensHalf)).coerceIn(0f, 1f)
                        val liveBounce =
                            if (isPlaying) 1f + 0.16f * abs(sin(pulsePhase * 1.4f + i * 0.55f)) * (0.45f + 0.55f * lensFactor)
                            else 1f
                        val bh = (size.height * 0.62f * waveform[i] * liveBounce * (1f + 0.25f * lensFactor)).coerceAtMost(size.height - 6.dp.toPx())
                        val played = cx <= playheadX
                        val wDraw = barW * (1f + 0.30f * lensFactor)
                        drawRoundRect(
                            color =
                                when {
                                    lensFactor > 0.35f -> Color.White
                                    played -> Color.White.copy(alpha = 0.88f)
                                    else -> Color.White.copy(alpha = 0.28f)
                                },
                            topLeft = Offset(cx - wDraw / 2f, (size.height - bh) / 2f),
                            size = Size(wDraw, bh),
                            cornerRadius = CornerRadius(wDraw / 2f, wDraw / 2f),
                        )
                    }

                    // Refractive playhead lens with chromatic cyan/rose dispersion rim
                    val lx = (playheadX - lensHalf).coerceAtLeast(2f)
                    val lw = (lensHalf * 2f).coerceAtMost(size.width - lx - 2f)
                    drawRoundRect(
                        color = Color(0xFF5CD2FF).copy(alpha = 0.34f),
                        topLeft = Offset(lx - 1.5f, 3f),
                        size = Size(lw, size.height - 6f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFFFF708A).copy(alpha = 0.34f),
                        topLeft = Offset(lx + 1.5f, 3f),
                        size = Size(lw, size.height - 6f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.62f),
                        topLeft = Offset(lx, 3f),
                        size = Size(lw, size.height - 6f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(makeTimeString(activePos), fontSize = 11.sp, color = Color.White.copy(alpha = 0.52f))
                    Text("-${makeTimeString((safeDur - activePos).coerceAtLeast(0L))}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.52f))
                }

                // Clean transport row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onLyricsClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.lyrics), "Lyrics", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(enabled = canSkipPrevious) { playerConnection.seekToPrevious() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.skip_previous), "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White).clickable { playerConnection.player.togglePlayPause() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, color = Color(0xFF0A080A), modifier = Modifier.size(24.dp))
                        } else {
                            Icon(
                                painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                                "Play/Pause",
                                tint = Color(0xFF0A080A),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(enabled = canSkipNext) { playerConnection.seekToNext() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.skip_next), "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onQueueClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.queue_music), "Queue", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
