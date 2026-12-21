package com.noescape.nekodeck.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private val SleeveRadius = 6.dp
private const val VisibleBehind = 12
private const val VisibleFlipped = 3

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
    val stepPx = with(density) { 56.dp.toPx() }
    val last = albums.lastIndex.toFloat()
    val position = remember { Animatable(0f) }
    var opened by remember { mutableStateOf<Album?>(null) }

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

    Column(modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .draggable(
                    state = dragState,
                    orientation = orientation,
                    onDragStopped = { velocity ->
                        val target = (position.value - velocity / stepPx * 0.18f).roundToInt().coerceIn(0, albums.lastIndex)
                        if (reduceMotion) {
                            position.snapTo(target.toFloat())
                        } else {
                            position.animateTo(
                                target.toFloat(),
                                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                initialVelocity = -velocity / stepPx,
                            )
                        }
                    },
                ),
        ) {
            val headroom = 12.dp * minOf(albums.lastIndex, VisibleBehind - 2) + 16.dp
            val sleeve: Dp = minOf(maxWidth * 0.74f, (maxHeight - headroom) * 0.95f)
            val stackStep = 10.dp + sleeve * 0.03f
            val crateHeight = sleeve * 0.42f
            val lift = sleeve * 0.24f
            val baseline = maxHeight - 12.dp
            val sleeveTop = baseline - sleeve
            val surface = MaterialTheme.colorScheme.surfaceContainerHighest
            val outline = MaterialTheme.colorScheme.outlineVariant

            val from = (current - VisibleFlipped).coerceAtLeast(0)
            val to = (current + VisibleBehind).coerceAtMost(albums.lastIndex)
            for (index in from..to) {
                val album = albums[index]
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = sleeveTop)
                        .size(sleeve)
                        .zIndex(-(index - position.value))
                        .graphicsLayer {
                            val depth = index - position.value
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            cameraDistance = 14f * density.density * 72f
                            if (depth >= 0f) {
                                val scale = 1f - depth.coerceAtMost(VisibleBehind.toFloat()) * 0.03f
                                scaleX = scale
                                scaleY = scale
                                translationY = -depth * stackStep.toPx()
                                rotationX = 5f
                                alpha = if (depth > VisibleBehind - 1) (VisibleBehind - depth).coerceIn(0f, 1f) else 1f
                            } else {
                                val flip = (-depth).coerceIn(0f, 1f)
                                translationY = -kotlin.math.sin(Math.PI * flip).toFloat() * lift.toPx()
                                rotationX = 5f - 75f * flip * flip
                                alpha = (VisibleFlipped + depth).coerceIn(0f, 1f)
                            }
                        }
                        .shadow(6.dp, RoundedCornerShape(SleeveRadius), clip = false)
                        .clip(RoundedCornerShape(SleeveRadius))
                        .background(surface)
                        .then(
                            if (index == current) {
                                Modifier.clickable { opened = album }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    AsyncImage(
                        model = album.album.thumbnailUrl,
                        contentDescription = if (index == current) album.album.title else null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(100f)
                    .padding(bottom = 4.dp)
                    .width(sleeve + 28.dp)
                    .height(crateHeight)
                    .shadow(16.dp, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFF2A2A2E),
                            1f to Color(0xFF0E0E10),
                        ),
                    ),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(outline.copy(alpha = 0.5f)),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { opened = selected }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = selected.album.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    selected.album.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    selected.artists.joinToString { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "${current + 1} / ${albums.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
