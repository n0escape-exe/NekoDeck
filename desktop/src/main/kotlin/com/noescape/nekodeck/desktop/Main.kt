package com.noescape.nekodeck.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

private val NekoDarkColors =
    darkColorScheme(
        primary = Color(0xFFD6E4FF),
        onPrimary = Color(0xFF0A1628),
        secondary = Color(0xFFB4C5E4),
        background = Color(0xFF0A0A0C),
        surface = Color(0xFF0E0E11),
        surfaceVariant = Color(0xFF1A1A1F),
        surfaceContainer = Color(0xFF17171B),
        surfaceContainerHigh = Color(0xFF212126),
        onBackground = Color(0xFFF3F3F5),
        onSurface = Color(0xFFF3F3F5),
        onSurfaceVariant = Color(0xFF9E9EA8),
    )

private data class DesktopStation(
    val title: String,
    val subtitle: String,
    val query: String,
    val start: Color,
    val end: Color,
)

private val RadioStations =
    listOf(
        DesktopStation("Energy", "Upbeat & punchy mixes", "high energy pop hip hop radio", Color(0xFF1DB954), Color(0xFF0A3D22)),
        DesktopStation("Relax", "Soft acoustic & ambient", "chill relax acoustic mix", Color(0xFF2196F3), Color(0xFF0A2E4D)),
        DesktopStation("Late Night", "Deep beats after midnight", "late night vibes rnb lo-fi", Color(0xFF7B4DFF), Color(0xFF1D1040)),
        DesktopStation("Focus", "Instrumental & deep work", "deep focus instrumental study beats", Color(0xFF00ACC1), Color(0xFF073238)),
        DesktopStation("Workout", "High BPM gym anthems", "workout gym hype music mix", Color(0xFFFF5722), Color(0xFF4A1809)),
        DesktopStation("Indie", "Fresh alternative picks", "indie alternative fresh radio", Color(0xFFE91E63), Color(0xFF470B22)),
        DesktopStation("Lo-Fi", "Warm beats to unwind", "lofi hip hop beats radio", Color(0xFF8D6E63), Color(0xFF2E221F)),
        DesktopStation("Throwbacks", "Classic hits on repeat", "2000s 2010s throwback hits radio", Color(0xFFFFA000), Color(0xFF4A2E00)),
    )

fun main() =
    application {
        val windowState = rememberWindowState(size = DpSize(1160.dp, 760.dp))
        Window(
            onCloseRequest = ::exitApplication,
            title = "NekoDeck",
            state = windowState,
        ) {
            val vm = remember { DesktopViewModel() }
            DisposableEffect(Unit) {
                onDispose { vm.release() }
            }
            MaterialTheme(colorScheme = NekoDarkColors) {
                NekoDeckDesktopApp(vm)
            }
        }
    }

@Composable
private fun NekoDeckDesktopApp(vm: DesktopViewModel) {
    val activeTab by vm.activeTab.collectAsState()
    val currentTrack by vm.currentTrack.collectAsState()
    val isPlaying by vm.player.isPlaying.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val positionMs by vm.player.positionMs.collectAsState()
    val durationMs by vm.player.durationMs.collectAsState()
    val volume by vm.player.volume.collectAsState()
    val likedTracks by vm.likedTracks.collectAsState()
    val statusMessage by vm.statusMessage.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier =
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                }
                Text(
                    "NekoDeck",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DesktopTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val icon =
                        when (tab) {
                            DesktopTab.HOME -> Icons.Rounded.Home
                            DesktopTab.SEARCH -> Icons.Rounded.Search
                            DesktopTab.RADIO -> Icons.Rounded.Radio
                            DesktopTab.LIBRARY -> Icons.Rounded.LibraryMusic
                            DesktopTab.LYRICS -> Icons.Rounded.Lyrics
                        }
                    NavCapsuleItem(
                        label = tab.label,
                        icon = icon,
                        selected = selected,
                        onClick = { vm.selectTab(tab) },
                    )
                }
            }

            Text(
                "v15.2.0",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut() },
                label = "desktopTab",
            ) { tab ->
                when (tab) {
                    DesktopTab.HOME -> HomeView(vm, statusMessage)
                    DesktopTab.SEARCH -> SearchView(vm, statusMessage)
                    DesktopTab.RADIO -> RadioView(vm)
                    DesktopTab.LIBRARY -> LibraryView(vm, likedTracks)
                    DesktopTab.LYRICS -> LyricsView(vm, currentTrack, positionMs)
                }
            }
        }

        BottomPlayerBar(
            track = currentTrack,
            isPlaying = isPlaying,
            isLoading = isLoading,
            isLiked = currentTrack?.let { liked -> likedTracks.any { it.id == liked.id } } == true,
            positionMs = positionMs,
            durationMs = durationMs,
            volume = volume,
            vm = vm,
        )
    }
}

@Composable
private fun NavCapsuleItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color.White.copy(alpha = 0.60f),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.64f),
        )
    }
}

@Composable
private fun HomeView(vm: DesktopViewModel, status: String?) {
    val tracks by vm.homeTracks.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Discover",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(
            status ?: "Trending on YouTube Music",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(185.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(tracks, key = { it.id }) { track ->
                TrackGridCard(
                    track = track,
                    isActive = track.id == current?.id,
                    vm = vm,
                    onClick = { vm.playFromList(track, tracks) },
                )
            }
        }
    }
}

@Composable
private fun SearchView(vm: DesktopViewModel, status: String?) {
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()
    val searching by vm.isSearching.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::updateSearchQuery,
                placeholder = { Text("Search songs, artists, albums…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                shape = CircleShape,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(52.dp).clickable { vm.search() },
            ) {
                Box(modifier = Modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Text("Search", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        if (searching) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(status ?: "Search YouTube Music to start listening.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(results, key = { it.id }) { track ->
                    TrackRow(
                        track = track,
                        isActive = track.id == current?.id,
                        vm = vm,
                        onClick = { vm.playFromList(track, results) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioView(vm: DesktopViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Radio", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Endless stations powered by YouTube Music",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(230.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(RadioStations, key = { it.title }) { st ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(st.start, st.end)))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .clickable { vm.playRadio(st.query) }
                            .padding(18.dp),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Rounded.Radio, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
                        Column {
                            Text(st.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(st.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryView(vm: DesktopViewModel, liked: List<DesktopTrack>) {
    val queue by vm.queue.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Text("Liked Songs (${liked.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            if (liked.isEmpty()) {
                Text("Tap the heart on any song to save it here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(liked, key = { it.id }) { track ->
                        TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, liked) }
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Text("Queue (${queue.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            if (queue.isEmpty()) {
                Text("Play any song to build your queue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { _, track ->
                        TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, queue) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsView(vm: DesktopViewModel, track: DesktopTrack?, positionMs: Long) {
    val lines by vm.lyrics.collectAsState()
    val loading by vm.isLoadingLyrics.collectAsState()
    val listState = rememberLazyListState()
    val activeIdx = remember(lines, positionMs) { lines.indexOfLast { it.timeMs <= positionMs + 300L } }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
        }
    }

    if (track == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Play a song to view live synced lyrics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Row(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.width(300.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            RemoteArtwork(track.thumbnailUrl, vm, Modifier.size(280.dp).clip(RoundedCornerShape(24.dp)))
            Spacer(Modifier.height(18.dp))
            Text(track.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            if (loading) {
                CircularProgressIndicator()
            } else if (lines.isEmpty()) {
                Text("♪ Instrumental / No synced lyrics found", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    itemsIndexed(lines) { idx, line ->
                        val active = idx == activeIdx
                        Text(
                            text = line.text,
                            style = if (active) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.34f),
                            modifier = Modifier.clickable { vm.player.seekTo(line.timeMs) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackGridCard(
    track: DesktopTrack,
    isActive: Boolean,
    vm: DesktopViewModel,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (isActive) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp)) else Modifier)
                .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RemoteArtwork(track.thumbnailUrl, vm, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)))
            Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TrackRow(
    track: DesktopTrack,
    isActive: Boolean,
    vm: DesktopViewModel,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RemoteArtwork(track.thumbnailUrl, vm, Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (track.durationSec > 0) {
            Text(formatTime(track.durationSec * 1000L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BottomPlayerBar(
    track: DesktopTrack?,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    vm: DesktopViewModel,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.width(270.dp).clickable { vm.selectTab(DesktopTab.LYRICS) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RemoteArtwork(track?.thumbnailUrl, vm, Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track?.title ?: "Nothing playing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track?.artist ?: "Pick a song to stream", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (track != null) {
                    IconButton(onClick = { vm.toggleLike(track) }) {
                        Icon(
                            if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = if (isLiked) Color(0xFFFF6B8A) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = vm::playPrevious) { Icon(Icons.Rounded.SkipPrevious, null) }
                    Box(
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { vm.player.togglePlayPause() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    IconButton(onClick = vm::playNext) { Icon(Icons.Rounded.SkipNext, null) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac -> vm.player.seekTo((frac * safeDuration).toLong()) },
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).height(20.dp),
                    )
                    Text(formatTime(durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.width(150.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Slider(
                    value = volume,
                    onValueChange = vm.player::setVolume,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RemoteArtwork(url: String?, vm: DesktopViewModel, modifier: Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) { bitmap = vm.loadArtwork(url) }
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val img = bitmap
        if (img != null) {
            Image(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
