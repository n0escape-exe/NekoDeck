package com.noescape.nekodeck.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.noescape.nekodeck.LocalDatabase
import com.noescape.nekodeck.LocalPlayerConnection
import com.noescape.nekodeck.R
import com.noescape.nekodeck.db.entities.Album
import com.noescape.nekodeck.playback.queues.LocalAlbumRadio
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.utils.makeTimeString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SleeveShape = RoundedCornerShape(3.dp)
private const val BackLean = 16f
private const val ForwardLean = -74f
private const val RenderAhead = 40
private const val RenderBehind = 25

private fun leanFor(depth: Float): Float = when {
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
    val stepPx = with(density) { 40.dp.toPx() }
    val last = albums.lastIndex.toFloat()
    val position = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    var opened by remember { mutableStateOf<Album?>(null) }
    val settle = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val setPull: (Float) -> Unit = { target ->
        scope.launch { if (reduceMotion) pull.snapTo(target) else pull.animateTo(target, settle) }
    }

    LaunchedEffect(albums.size) {
        if (position.value > last) position.snapTo(last)
    }
    LaunchedEffect(position) {
        snapshotFlow { position.value.roundToInt() }.distinctUntilChanged().drop(1).collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val dragState = rememberDraggableState { delta ->
        scope.launch { position.snapTo((position.value - delta / stepPx).coerceIn(0f, last)) }
    }
    val current = position.value.roundToInt().coerceIn(0, albums.lastIndex)
    val selected = albums[current]
    val wallTop = Color(0xFF26262A)
    val wallBottom = Color(0xFF0B0B0C)

    Column(modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .draggable(
                    state = dragState,
                    orientation = orientation,
                    onDragStarted = { if (pull.targetValue != 0f) setPull(0f) },
                    onDragStopped = { velocity ->
                        val target = (position.value - velocity / stepPx * 0.2f).roundToInt().coerceIn(0, albums.lastIndex)
                        if (reduceMotion) {
                            position.snapTo(target.toFloat())
                        } else {
                            position.animateTo(target.toFloat(), settle, initialVelocity = -velocity / stepPx)
                        }
                    },
                ),
        ) {
            val crate = minOf(maxWidth * 0.84f, 380.dp, maxHeight * 0.8f)
            val sleeve = crate * 0.86f
            val strip = 5.dp
            val wallHeight = sleeve * 0.36f
            val wallBottomY = maxHeight - 8.dp
            val rimY = wallBottomY - wallHeight
            val floorY = rimY + wallHeight * 0.55f
            val stackDepth = (strip * albums.size).coerceAtMost(sleeve * 0.45f) + 18.dp
            val backRimY = rimY - stackDepth
            val pullLimit = minOf(sleeve * 0.42f, floorY - sleeve - strip * current - 12.dp).coerceAtLeast(0.dp)
            val from = (current - RenderBehind).coerceAtLeast(0)
            val to = (current + RenderAhead).coerceAtMost(albums.lastIndex)

            Canvas(Modifier.matchParentSize().zIndex(-10_000f)) {
                val cx = size.width / 2f
                val front = crate.toPx() / 2f
                val back = front * 0.9f
                val interior = Path().apply {
                    moveTo(cx - back, backRimY.toPx())
                    lineTo(cx + back, backRimY.toPx())
                    lineTo(cx + front, rimY.toPx())
                    lineTo(cx - front, rimY.toPx())
                    close()
                }
                drawPath(interior, Brush.verticalGradient(listOf(Color(0xFF050506), Color(0xFF17171A)), backRimY.toPx(), rimY.toPx()))
                drawLine(Color.White.copy(alpha = 0.08f), Offset(cx - back, backRimY.toPx()), Offset(cx + back, backRimY.toPx()), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.06f), Offset(cx - back, backRimY.toPx()), Offset(cx - front, rimY.toPx()), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.06f), Offset(cx + back, backRimY.toPx()), Offset(cx + front, rimY.toPx()), 1.dp.toPx())
            }

            for (index in to downTo from) {
                val album = albums[index]
                val isCurrent = index == current
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = floorY - sleeve)
                        .size(sleeve)
                        .zIndex(-index.toFloat())
                        .graphicsLayer {
                            val depth = index - position.value
                            val lifted = if (isCurrent) pull.value else 0f
                            val perspective = 1f - index.coerceAtMost(60) * 0.004f
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            cameraDistance = 18f * density.density * 72f
                            scaleX = perspective + 0.04f * lifted
                            scaleY = scaleX
                            translationY = -index.coerceAtMost(60) * strip.toPx() - lifted * pullLimit.toPx()
                            rotationX = leanFor(depth) * (1f - lifted)
                        }
                        .clip(SleeveShape)
                        .background(Color(0xFF1C1C1F))
                        .drawWithContent {
                            drawContent()
                            val depth = index - position.value
                            val dim = when {
                                depth < -0.5f -> 0.42f
                                depth > 0.5f -> (0.18f + depth.coerceAtMost(12f) * 0.025f)
                                else -> 0f
                            }
                            if (dim > 0f) drawRect(Color.Black, alpha = dim)
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx())
                        }
                        .then(
                            if (isCurrent) {
                                Modifier.clickable { if (pull.targetValue < 1f) setPull(1f) else opened = album }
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

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = rimY)
                    .zIndex(10_000f)
                    .width(crate)
                    .height(wallHeight)
                    .shadow(18.dp, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(Brush.verticalGradient(listOf(wallTop, wallBottom))),
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { opened = selected }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = selected.album.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).shadow(6.dp, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    selected.album.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    selected.artists.joinToString { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                selected.album.year?.let { year ->
                    Text(
                        stringResource(R.string.crate_released, year),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
            if (pull.targetValue > 0f) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable { setPull(0f) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.close), stringResource(R.string.close), Modifier.size(18.dp))
                }
            } else {
                Text(
                    "${current + 1} / ${albums.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    opened?.let { album ->
        RecordSleeveSheet(album = album, navController = navController, onDismiss = { opened = null })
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
    val dismiss: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = album.album.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(96.dp).aspectRatio(1f).clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.width(16.dp))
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        albumWithSongs?.let { playerConnection.playQueue(LocalAlbumRadio(it)) }
                        dismiss()
                    },
                    enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.view_album))
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    val playing = song.id == playingId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (playing) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable {
                                albumWithSongs?.let { playerConnection.playQueue(LocalAlbumRadio(it, startIndex = index)) }
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(28.dp),
                        )
                        Text(
                            song.song.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (song.song.duration > 0) {
                            Text(
                                makeTimeString(song.song.duration * 1000L),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
