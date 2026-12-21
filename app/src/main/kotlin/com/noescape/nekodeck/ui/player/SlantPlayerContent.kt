package com.noescape.nekodeck.ui.player

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalDatabase
import com.noescape.nekodeck.R
import com.noescape.nekodeck.di.LyricsHelperEntryPoint
import com.noescape.nekodeck.extensions.togglePlayPause
import com.noescape.nekodeck.lyrics.LyricsUtils
import com.noescape.nekodeck.models.MediaMetadata
import com.noescape.nekodeck.playback.PlayerConnection
import com.noescape.nekodeck.ui.component.fadingMarquee
import com.noescape.nekodeck.ui.component.pressScale
import com.noescape.nekodeck.ui.theme.NekoMotion
import com.noescape.nekodeck.ui.theme.withTabularNumbers
import com.noescape.nekodeck.utils.makeTimeString
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private const val SlantLeftFraction = 0.59f
private const val SlantRightFraction = 0.43f

@Composable
internal fun SlantPlayerContent(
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
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsDisabled = LocalAnimationsDisabled.current
    val context = LocalContext.current
    val database = LocalDatabase.current
    val view = LocalView.current
    val density = LocalDensity.current
    val displayPosition = sliderPosition ?: position
    val progress = if (duration > 0L) (displayPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

    val lyricsHelper =
        remember(context) {
            EntryPointAccessors
                .fromApplication(
                    context.applicationContext,
                    LyricsHelperEntryPoint::class.java,
                ).lyricsHelper()
        }
    var fetchedLyrics by remember(mediaMetadata.id) { mutableStateOf<String?>(null) }
    var isFetchingLyrics by remember(mediaMetadata.id) { mutableStateOf(false) }

    LaunchedEffect(mediaMetadata.id, lyricsRaw) {
        if (mediaMetadata.isPodcast) {
            isFetchingLyrics = false
            return@LaunchedEffect
        }
        if (!lyricsRaw.isNullOrBlank()) {
            fetchedLyrics = lyricsRaw
            isFetchingLyrics = false
            return@LaunchedEffect
        }
        isFetchingLyrics = true
        try {
            val existing =
                withContext(Dispatchers.IO) {
                    database.lyrics(mediaMetadata.id).first()
                }
            if (!existing?.lyrics.isNullOrBlank()) {
                fetchedLyrics = existing.lyrics
                return@LaunchedEffect
            }
            val loaded =
                withContext(Dispatchers.IO) {
                    lyricsHelper.getLyrics(mediaMetadata)
                }
            if (loaded.isNotBlank()) {
                fetchedLyrics = loaded
                withContext(Dispatchers.IO) {
                    database.query {
                        insertLyricsIfAbsent(
                            id = mediaMetadata.id,
                            lyrics = loaded,
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            isFetchingLyrics = false
        }
    }

    val effectiveLyrics = lyricsRaw?.takeIf { it.isNotBlank() } ?: fetchedLyrics
    val parsedLyrics =
        remember(effectiveLyrics) {
            val raw = effectiveLyrics ?: return@remember emptyList()
            runCatching {
                if (LyricsUtils.isTtml(raw)) LyricsUtils.parseTtml(raw) else LyricsUtils.parseLyrics(raw)
            }.getOrNull().orEmpty()
        }
    val hasSyncedLyrics =
        remember(parsedLyrics) {
            parsedLyrics.any { it.time > 0L && it.text.isNotBlank() }
        }
    val plainLyricsLines =
        remember(effectiveLyrics, hasSyncedLyrics) {
            if (hasSyncedLyrics || effectiveLyrics.isNullOrBlank() || LyricsUtils.isTtml(effectiveLyrics)) {
                emptyList()
            } else {
                effectiveLyrics
                    .lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("[") && !it.startsWith("<") }
                    .take(3)
                    .toList()
            }
        }
    val activeLineIndex =
        remember(parsedLyrics, displayPosition, hasSyncedLyrics) {
            if (!hasSyncedLyrics) -1 else LyricsUtils.findCurrentLineIndex(parsedLyrics, displayPosition)
        }

    val resolvedAccent = if (accentColor == Color.Unspecified) Color(0xFF9AD9FF) else accentColor
    val slashShape =
        remember {
            GenericShape { size, _ ->
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * SlantRightFraction)
                lineTo(0f, size.height * SlantLeftFraction)
                close()
            }
        }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(Color(0xFF0B0B0F)),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val leftY = heightPx * SlantLeftFraction
        val rightY = heightPx * SlantRightFraction

        AnimatedContent(
            targetState = mediaMetadata.thumbnailUrl,
            transitionSpec = {
                if (animationsDisabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(420)) togetherWith fadeOut(tween(320))
                }
            },
            label = "slantBackdrop",
            modifier = Modifier.fillMaxSize(),
        ) { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(48.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to Color(0xFF141114).copy(alpha = 0.72f),
                            0.78f to Color(0xFF100C0F).copy(alpha = 0.86f),
                            1f to Color.Black.copy(alpha = 0.92f),
                        ),
                    ),
        )

        AnimatedContent(
            targetState = mediaMetadata.thumbnailUrl,
            transitionSpec = {
                if (animationsDisabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(360)) + scaleIn(NekoMotion.coverSpring(), initialScale = 1.05f)) togetherWith
                        (fadeOut(tween(240)) + scaleOut(tween(240), targetScale = 0.98f))
                }
            },
            label = "slantArtwork",
            modifier = Modifier
                .fillMaxSize()
                .playerLyricsCardSource(heightFraction = maxOf(SlantLeftFraction, SlantRightFraction))
                .clip(slashShape),
        ) { url ->
            AsyncImage(
                model = url,
                contentDescription = mediaMetadata.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(slashShape)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.46f),
                            0.18f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.34f),
                        ),
                    ),
        )

        var dragProgress by remember { mutableFloatStateOf(-1f) }
        val activeProgress = if (dragProgress >= 0f) dragProgress else progress
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(duration, widthPx) {
                        if (duration <= 0L || widthPx <= 0f) return@pointerInput
                        detectTapGestures { offset ->
                            val lineY = leftY + (rightY - leftY) * (offset.x / widthPx).coerceIn(0f, 1f)
                            if (kotlin.math.abs(offset.y - lineY) <= 56.dp.toPx()) {
                                val fraction = (offset.x / widthPx).coerceIn(0f, 1f)
                                onSliderValueChange((fraction * duration).toLong())
                                onSliderValueChangeFinished()
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    }.pointerInput(duration, widthPx) {
                        if (duration <= 0L || widthPx <= 0f) return@pointerInput
                        detectDragGestures(
                            onDragStart = { offset ->
                                val lineY = leftY + (rightY - leftY) * (offset.x / widthPx).coerceIn(0f, 1f)
                                if (kotlin.math.abs(offset.y - lineY) <= 64.dp.toPx()) {
                                    dragProgress = (offset.x / widthPx).coerceIn(0f, 1f)
                                    onSliderValueChange((dragProgress * duration).toLong())
                                }
                            },
                            onDrag = { change, _ ->
                                if (dragProgress >= 0f) {
                                    change.consume()
                                    dragProgress = (change.position.x / widthPx).coerceIn(0f, 1f)
                                    onSliderValueChange((dragProgress * duration).toLong())
                                }
                            },
                            onDragEnd = {
                                if (dragProgress >= 0f) {
                                    dragProgress = -1f
                                    onSliderValueChangeFinished()
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            },
                            onDragCancel = {
                                if (dragProgress >= 0f) {
                                    dragProgress = -1f
                                    onSliderValueChangeFinished()
                                }
                            },
                        )
                    },
        ) {
            val start = Offset(0f, leftY)
            val end = Offset(size.width, rightY)
            drawLine(
                color = Color.Black.copy(alpha = 0.45f),
                start = Offset(start.x, start.y + 2.dp.toPx()),
                end = Offset(end.x, end.y + 2.dp.toPx()),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = start,
                end = end,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val progEnd =
                Offset(
                    x = start.x + (end.x - start.x) * activeProgress,
                    y = start.y + (end.y - start.y) * activeProgress,
                )
            drawLine(
                color = resolvedAccent.copy(alpha = 0.35f),
                start = start,
                end = progEnd,
                strokeWidth = 9.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = resolvedAccent,
                start = start,
                end = progEnd,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (dragProgress >= 0f) {
                drawCircle(
                    color = resolvedAccent,
                    radius = 7.dp.toPx(),
                    center = progEnd,
                )
            }
        }

        Box(
            modifier =
                Modifier
                    .padding(start = 14.dp)
                    .align(Alignment.TopStart)
                    .graphicsLayer { translationY = (leftY - 32.dp.toPx()).coerceAtLeast(0f) }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = makeTimeString(displayPosition),
                style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f),
            )
        }

        Box(
            modifier =
                Modifier
                    .padding(end = 14.dp)
                    .align(Alignment.TopEnd)
                    .graphicsLayer { translationY = (rightY - 30.dp.toPx()).coerceAtLeast(0f) }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = if (duration > 0L) makeTimeString(duration) else "--:--",
                style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f),
            )
        }

        val lyricsTopDp = maxHeight * SlantLeftFraction + 16.dp
        SlantLyricsStage(
            lines = parsedLyrics,
            plainLines = plainLyricsLines,
            hasSyncedLyrics = hasSyncedLyrics,
            isFetchingLyrics = isFetchingLyrics,
            activeLineIndex = activeLineIndex,
            isPlaying = isPlaying,
            accentColor = resolvedAccent,
            onClick = onLyricsClick,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height((maxHeight - lyricsTopDp - 106.dp).coerceAtLeast(96.dp))
                    .graphicsLayer { translationY = with(density) { lyricsTopDp.toPx() } }
                    .padding(start = 24.dp, end = 92.dp),
        )

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                    .padding(end = 18.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SlantCircleButton(
                iconRes = R.drawable.queue_music,
                contentDescription = stringResource(R.string.queue),
                onClick = onQueueClick,
            )
            SlantLikeButton(
                liked = liked,
                accentColor = resolvedAccent,
                onClick = onToggleLike,
            )
            SlantCircleButton(
                iconRes = R.drawable.skip_previous,
                contentDescription = "Previous",
                enabled = canSkipPrevious,
                onClick = { playerConnection.seekToPrevious() },
            )
            SlantPlayButton(
                isPlaying = isPlaying,
                isLoading = isLoading,
                playbackState = playbackState,
                accentColor = resolvedAccent,
                onClick = {
                    if (playbackState == Player.STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.player.togglePlayPause()
                    }
                },
            )
            SlantCircleButton(
                iconRes = R.drawable.skip_next,
                contentDescription = stringResource(R.string.next),
                enabled = canSkipNext,
                onClick = { playerConnection.seekToNext() },
            )
            SlantCircleButton(
                iconRes = R.drawable.lyrics,
                contentDescription = stringResource(R.string.lyrics),
                onClick = onLyricsClick,
            )
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                    .padding(start = 24.dp, end = 96.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            AnimatedContent(
                targetState = mediaMetadata.artists.joinToString { it.name },
                transitionSpec = {
                    if (animationsDisabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(220)) + slideInVertically(NekoMotion.smoothSpring()) { it / 2 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(NekoMotion.smoothSpring()) { -it / 2 })
                    }
                },
                label = "slantArtist",
            ) { artists ->
                Text(
                    text = artists.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.70f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fadingMarquee(),
                )
            }
            AnimatedContent(
                targetState = mediaMetadata.title,
                transitionSpec = {
                    if (animationsDisabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(240)) + slideInVertically(NekoMotion.smoothSpring()) { it / 2 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(NekoMotion.smoothSpring()) { -it / 2 })
                    }
                },
                label = "slantTitle",
            ) { title ->
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.4.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = resolvedAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fadingMarquee(),
                )
            }
        }
    }
}

@Composable
private fun SlantLyricsStage(
    lines: List<com.noescape.nekodeck.lyrics.LyricsEntry>,
    plainLines: List<String>,
    hasSyncedLyrics: Boolean,
    isFetchingLyrics: Boolean,
    activeLineIndex: Int,
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsDisabled = LocalAnimationsDisabled.current
    val pulseTransition = rememberInfiniteTransition(label = "instrumentalPulse")
    val pulseAlpha by
        if (isPlaying && !animationsDisabled) {
            pulseTransition.animateFloat(
                initialValue = 0.56f,
                targetValue = 0.94f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(1400, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "instrumentalAlpha",
            )
        } else {
            remember { mutableStateOf(0.72f) }
        }

    Box(
        modifier = modifier.clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (hasSyncedLyrics && activeLineIndex >= 0) {
            val activeText = lines.getOrNull(activeLineIndex)?.text.orEmpty()
            val prevText = lines.getOrNull(activeLineIndex - 1)?.text.orEmpty()
            val nextText = lines.getOrNull(activeLineIndex + 1)?.text.orEmpty()

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (prevText.isNotBlank()) {
                    AnimatedContent(
                        targetState = prevText,
                        transitionSpec = {
                            if (animationsDisabled) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(260)) + slideInVertically(NekoMotion.smoothSpring()) { it / 2 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically(NekoMotion.smoothSpring()) { -it / 2 })
                            }
                        },
                        label = "slantLyricPrev",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.34f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeText,
                    transitionSpec = {
                        if (animationsDisabled) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (
                                fadeIn(tween(280)) +
                                    scaleIn(NekoMotion.dockLiftSpring(), initialScale = 0.90f) +
                                    slideInVertically(NekoMotion.smoothSpring()) { it / 2 }
                            ) togetherWith (
                                fadeOut(tween(180)) +
                                    scaleOut(tween(180), targetScale = 0.95f) +
                                    slideOutVertically(NekoMotion.smoothSpring()) { -it / 2 }
                            )
                        }
                    },
                    label = "slantLyricActive",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor.copy(alpha = 0.96f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (nextText.isNotBlank()) {
                    AnimatedContent(
                        targetState = nextText,
                        transitionSpec = {
                            if (animationsDisabled) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(280)) + slideInVertically(NekoMotion.smoothSpring()) { it / 2 }) togetherWith
                                    (fadeOut(tween(160)) + slideOutVertically(NekoMotion.smoothSpring()) { -it / 2 })
                            }
                        },
                        label = "slantLyricNext",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.42f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else if (plainLines.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                plainLines.forEachIndexed { idx, line ->
                    Text(
                        text = line,
                        style = if (idx == 0) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (idx == 0) accentColor.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.46f - idx * 0.1f),
                        maxLines = if (idx == 0) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer { alpha = pulseAlpha },
            ) {
                Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (isFetchingLyrics) "Loading lyrics…" else "Instrumental",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.84f),
                )
            }
        }
    }
}

@Composable
private fun SlantCircleButton(
    iconRes: Int,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .pressScale(0.88f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.06f))
                .clickable(enabled = enabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SlantLikeButton(
    liked: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val pop = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(liked) {
        if (!first && !animationsDisabled) {
            pop.snapTo(0.70f)
            pop.animateTo(1f, NekoMotion.iconPopSpring())
        }
        first = false
    }
    val tint by animateColorAsState(
        targetValue = if (liked) accentColor else Color.White.copy(alpha = 0.92f),
        animationSpec = if (animationsDisabled) snap() else NekoMotion.settleSpring(),
        label = "slantLikeTint",
    )
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .pressScale(0.86f)
                .clip(CircleShape)
                .background(if (liked) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
            contentDescription = "Like",
            tint = tint,
            modifier =
                Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    },
        )
    }
}

@Composable
private fun SlantPlayButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    playbackState: Int,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val iconRes =
        when {
            playbackState == Player.STATE_ENDED -> R.drawable.replay
            isPlaying -> R.drawable.pause
            else -> R.drawable.play
        }
    Box(
        modifier =
            Modifier
                .size(58.dp)
                .pressScale(0.86f)
                .clip(CircleShape)
                .background(accentColor)
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color(0xFF0A0A0E),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
        } else {
            AnimatedContent(
                targetState = iconRes,
                transitionSpec = {
                    if (animationsDisabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(140)) + scaleIn(NekoMotion.iconPopSpring(), initialScale = 0.72f)) togetherWith
                            (fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.76f))
                    }
                },
                label = "slantPlayIcon",
            ) { targetIcon ->
                Icon(
                    painter = painterResource(targetIcon),
                    contentDescription = stringResource(if (isPlaying) R.string.widget_pause else R.string.play),
                    tint = Color(0xFF0A0A0E),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
