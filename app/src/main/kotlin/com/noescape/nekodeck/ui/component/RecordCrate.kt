package com.noescape.nekodeck.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalDatabase
import com.noescape.nekodeck.LocalPlayerConnection
import com.noescape.nekodeck.R
import com.noescape.nekodeck.db.entities.Album
import com.noescape.nekodeck.playback.queues.LocalAlbumRadio
import com.noescape.nekodeck.ui.theme.NekoMotion
import com.noescape.nekodeck.ui.theme.withTabularNumbers
import com.noescape.nekodeck.utils.makeTimeString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SleeveShape = RoundedCornerShape(4.dp)
private const val BackLean = 18f
private const val ForwardLean = -76f
private const val RenderAhead = 42
private const val RenderBehind = 26

private val SpinePalette =
    listOf(
        Color(0xFFE9E6DF),
        Color(0xFFD5D2CA),
        Color(0xFFC5B9AE),
        Color(0xFF9EA6B2),
        Color(0xFFD74848),
        Color(0xFFEAEAEA),
        Color(0xFF3E3E42),
    )

private enum class CrateSort {
    LATEST,
    TITLE,
}

private fun leanFor(depth: Float): Float =
    when {
        depth >= 0f -> BackLean
        depth <= -1f -> ForwardLean
        else -> {
            val t = -depth
            val eased = t * t * (3f - 2f * t)
            BackLean + (ForwardLean - BackLean) * eased
        }
    }

@Composable
fun RecordCrate(
    albums: List<Album>,
    navController: NavController,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Vertical,
) {
    if (albums.isEmpty()) return
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalAnimationsDisabled.current
    val density = LocalDensity.current
    val stepPx = with(density) { 38.dp.toPx() }
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f

    var sortMode by remember { mutableStateOf(CrateSort.LATEST) }
    val displayedAlbums =
        remember(albums, sortMode) {
            when (sortMode) {
                CrateSort.LATEST -> albums.sortedByDescending { it.album.year ?: 0 }
                CrateSort.TITLE -> albums.sortedBy { it.album.title.lowercase() }
            }
        }

    val last = displayedAlbums.lastIndex.toFloat()
    val position = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    var opened by remember { mutableStateOf<Album?>(null) }

    val fluidSpring = NekoMotion.colorOsFluidSpring<Float>()
    val bounceSpring = NekoMotion.colorOsBounceSpring<Float>()
    val setPull: (Float) -> Unit = { target ->
        scope.launch {
            if (reduceMotion) {
                pull.snapTo(target)
            } else {
                pull.animateTo(target, if (target > 0f) bounceSpring else fluidSpring)
            }
        }
    }

    LaunchedEffect(displayedAlbums.size, sortMode) {
        if (sortMode == CrateSort.TITLE || sortMode == CrateSort.LATEST) {
            if (reduceMotion) position.snapTo(0f) else position.animateTo(0f, fluidSpring)
        }
        if (position.value > last) position.snapTo(last)
    }
    LaunchedEffect(position) {
        snapshotFlow { position.value.roundToInt() }.distinctUntilChanged().drop(1).collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val dragState =
        rememberDraggableState { delta ->
            scope.launch { position.snapTo((position.value - delta / stepPx).coerceIn(0f, last)) }
        }
    val current = position.value.roundToInt().coerceIn(0, displayedAlbums.lastIndex)
    val selected = displayedAlbums[current]
    val wallTop = if (isDark) Color(0xFF1E1E22) else Color(0xFF17171A)
    val wallBottom = Color(0xFF070709)

    Column(modifier) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .draggable(
                        state = dragState,
                        orientation = orientation,
                        onDragStarted = { if (pull.targetValue != 0f) setPull(0f) },
                        onDragStopped = { velocity ->
                            val target =
                                (position.value - velocity / stepPx * 0.22f)
                                    .roundToInt()
                                    .coerceIn(0, displayedAlbums.lastIndex)
                            if (reduceMotion) {
                                position.snapTo(target.toFloat())
                            } else {
                                position.animateTo(target.toFloat(), fluidSpring, initialVelocity = -velocity / stepPx)
                            }
                        },
                    ),
        ) {
            val crate = minOf(maxWidth * 0.88f, 396.dp, maxHeight * 0.82f)
            val sleeve = crate * 0.86f
            val strip = 5.5.dp
            val wallHeight = sleeve * 0.34f
            val wallBottomY = maxHeight - 8.dp
            val rimY = wallBottomY - wallHeight
            val floorY = rimY + wallHeight * 0.56f
            val stackDepth = (strip * displayedAlbums.size).coerceAtMost(sleeve * 0.46f) + 22.dp
            val backRimY = rimY - stackDepth
            val pullLimit = minOf(sleeve * 0.50f, floorY - sleeve - strip * current - 8.dp).coerceAtLeast(0.dp)
            val from = (current - RenderBehind).coerceAtLeast(0)
            val to = (current + RenderAhead).coerceAtMost(displayedAlbums.lastIndex)

            Canvas(Modifier.matchParentSize().zIndex(-10_000f)) {
                val cx = size.width / 2f
                val front = crate.toPx() / 2f
                val back = front * 0.88f
                val interior =
                    Path().apply {
                        moveTo(cx - back, backRimY.toPx())
                        lineTo(cx + back, backRimY.toPx())
                        lineTo(cx + front, rimY.toPx())
                        lineTo(cx - front, rimY.toPx())
                        close()
                    }
                drawPath(
                    interior,
                    Brush.verticalGradient(
                        listOf(Color(0xFF030304), Color(0xFF141417)),
                        backRimY.toPx(),
                        rimY.toPx(),
                    ),
                )
                val leftWall =
                    Path().apply {
                        moveTo(cx - back, backRimY.toPx())
                        lineTo(cx - front, rimY.toPx())
                        lineTo(cx - front, wallBottomY.toPx())
                        lineTo(cx - back, (wallBottomY - 12.dp).toPx())
                        close()
                    }
                val rightWall =
                    Path().apply {
                        moveTo(cx + back, backRimY.toPx())
                        lineTo(cx + front, rimY.toPx())
                        lineTo(cx + front, wallBottomY.toPx())
                        lineTo(cx + back, (wallBottomY - 12.dp).toPx())
                        close()
                    }
                drawPath(leftWall, Color(0xFF0E0E11))
                drawPath(rightWall, Color(0xFF0E0E11))
                drawLine(Color.White.copy(alpha = 0.10f), Offset(cx - back, backRimY.toPx()), Offset(cx + back, backRimY.toPx()), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.08f), Offset(cx - back, backRimY.toPx()), Offset(cx - front, rimY.toPx()), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.08f), Offset(cx + back, backRimY.toPx()), Offset(cx + front, rimY.toPx()), 1.dp.toPx())
            }

            for (index in to downTo from) {
                val album = displayedAlbums[index]
                val isCurrent = index == current
                val spineTint = SpinePalette[index % SpinePalette.size]

                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = floorY - sleeve)
                            .size(sleeve)
                            .zIndex(-index.toFloat())
                            .graphicsLayer {
                                val depth = index - position.value
                                val lifted = if (isCurrent) pull.value else 0f
                                val perspective = 1f - index.coerceAtMost(60) * 0.0042f
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                cameraDistance = 18f * density.density * 72f
                                scaleX = perspective + 0.06f * lifted
                                scaleY = scaleX
                                translationY = -index.coerceAtMost(60) * strip.toPx() - lifted * pullLimit.toPx()
                                rotationX = leanFor(depth) * (1f - lifted)
                            },
                ) {
                    if (isCurrent) {
                        Canvas(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        val lifted = pull.value.coerceIn(0f, 1f)
                                        translationY = -sleeve.toPx() * 0.16f * lifted
                                        alpha = lifted
                                        rotationZ = lifted * 28f
                                    },
                        ) {
                            val r = size.minDimension * 0.45f
                            val center = Offset(size.width * 0.5f, size.height * 0.42f)
                            drawCircle(Color(0xFF0A0A0D), r, center)
                            drawCircle(Color.White.copy(alpha = 0.07f), r * 0.88f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(Color.White.copy(alpha = 0.06f), r * 0.72f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(Color.White.copy(alpha = 0.05f), r * 0.54f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(Color(0xFF28282D), r * 0.30f, center)
                            drawCircle(Color(0xFF09090B), r * 0.07f, center)
                        }
                    }

                    Box(
                        modifier =
                            Modifier
                                .matchParentSize()
                                .clip(SleeveShape)
                                .background(Color(0xFF1C1C1F))
                                .drawWithContent {
                                    drawContent()
                                    val depth = index - position.value
                                    val dim =
                                        when {
                                            depth < -0.5f -> 0.46f
                                            depth > 0.5f -> (0.16f + depth.coerceAtMost(14f) * 0.024f)
                                            else -> 0f
                                        }
                                    if (dim > 0f) drawRect(Color.Black, alpha = dim)
                                    drawLine(
                                        color = if (isCurrent) Color.White.copy(alpha = 0.45f) else spineTint.copy(alpha = 0.82f),
                                        start = Offset(0f, 1.dp.toPx()),
                                        end = Offset(size.width, 1.dp.toPx()),
                                        strokeWidth = if (isCurrent) 1.dp.toPx() else 2.2.dp.toPx(),
                                    )
                                }.then(
                                    if (isCurrent) {
                                        Modifier.clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (pull.targetValue < 1f) setPull(1f) else opened = album
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        AsyncImage(
                            model = album.album.thumbnailUrl,
                            contentDescription = if (isCurrent) album.album.title else null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = rimY)
                        .zIndex(10_000f)
                        .width(crate)
                        .height(wallHeight)
                        .shadow(20.dp, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                        .background(Brush.verticalGradient(listOf(wallTop, wallBottom))),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )

                Row(
                    modifier = Modifier.padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CrateSortPill(
                            label = "LATEST",
                            selected = sortMode == CrateSort.LATEST,
                            onClick = { sortMode = CrateSort.LATEST },
                        )
                        CrateSortPill(
                            label = "A–Z",
                            selected = sortMode == CrateSort.TITLE,
                            onClick = { sortMode = CrateSort.TITLE },
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(36.dp)
                                .pressScale(0.90f)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f))
                                .clickable { navController.navigate("search") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = stringResource(R.string.search),
                            tint = Color(0xFF111114),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .pressScale(0.98f)
                    .clickable { opened = selected },
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = selected.album.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(58.dp)
                            .shadow(6.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.width(14.dp))
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(180)) + slideInVertically(NekoMotion.colorOsFluidSpring()) { it / 3 }) togetherWith
                                (fadeOut(tween(120)) + slideOutVertically(NekoMotion.colorOsFluidSpring()) { -it / 3 })
                        }
                    },
                    label = "crateSelectedMeta",
                    modifier = Modifier.weight(1f),
                ) { album ->
                    Column {
                        Text(
                            album.album.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            album.artists.joinToString { it.name },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        album.album.year?.let { year ->
                            Text(
                                stringResource(R.string.crate_released, year),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (pull.targetValue > 0f) {
                    Box(
                        modifier =
                            Modifier
                                .size(36.dp)
                                .pressScale(0.88f)
                                .clip(CircleShape)
                                .background(colors.surfaceContainerHighest)
                                .clickable { setPull(0f) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.close), stringResource(R.string.close), Modifier.size(18.dp))
                    }
                } else {
                    Text(
                        "${current + 1} / ${displayedAlbums.size}",
                        style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }

    opened?.let { album ->
        RecordSleeveSheet(album = album, navController = navController, onDismiss = { opened = null })
    }
}

@Composable
private fun CrateSortPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color(0xFF141418) else Color.Transparent,
        animationSpec = NekoMotion.colorOsFluidSpring(),
        label = "crateSortBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF55555C),
        animationSpec = NekoMotion.colorOsFluidSpring(),
        label = "crateSortFg",
    )
    Box(
        modifier =
            Modifier
                .fillMaxHeight()
                .clip(CircleShape)
                .background(bg)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = fg,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordSleeveSheet(
    album: Album,
    navController: NavController,
    onDismiss: () -> Unit,
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val albumWithSongs by remember(album.id) { database.albumWithSongs(album.id) }.collectAsState(initial = null)
    val playingId by remember(playerConnection) { playerConnection.mediaMetadata.map { it?.id } }.collectAsState(initial = null)
    val songs = albumWithSongs?.songs.orEmpty()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val dismiss: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "TRACKLIST",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.0.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant,
                )
                Box(
                    modifier =
                        Modifier
                            .size(34.dp)
                            .pressScale(0.88f)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHighest)
                            .clickable(onClick = dismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.close), stringResource(R.string.close), Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = album.album.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).aspectRatio(1f).clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        album.album.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(album.artists.joinToString { it.name }.ifBlank { null }, album.album.year?.toString())
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    val playing = song.id == playingId
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .pressScale(0.985f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (playing) colors.surfaceContainerHighest else colors.surfaceContainerLow)
                                .then(
                                    if (playing) {
                                        Modifier.border(1.dp, colors.onSurface.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    },
                                ).clickable {
                                    albumWithSongs?.let { playerConnection.playQueue(LocalAlbumRadio(it, startIndex = index)) }
                                }.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelLarge.withTabularNumbers(),
                            color = if (playing) colors.onSurface else colors.onSurfaceVariant,
                            fontWeight = if (playing) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.width(26.dp),
                        )
                        Text(
                            song.song.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (playing) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (playing) {
                            Icon(
                                painter = painterResource(R.drawable.pause),
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (song.song.duration > 0) {
                            Text(
                                makeTimeString(song.song.duration * 1000L),
                                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        albumWithSongs?.let { playerConnection.playQueue(LocalAlbumRadio(it)) }
                        dismiss()
                    },
                    enabled = songs.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).pressScale(0.95f),
                ) {
                    Icon(painterResource(R.drawable.play), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.play))
                }
                FilledTonalButton(
                    onClick = {
                        dismiss()
                        navController.navigate("album/${album.id}")
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).pressScale(0.95f),
                ) {
                    Text(stringResource(R.string.view_album))
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
