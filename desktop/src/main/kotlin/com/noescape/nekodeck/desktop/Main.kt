package com.noescape.nekodeck.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.zIndex
import kotlin.math.abs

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

private val ExploreMoods =
    listOf(
        DesktopStation("Trending Now", "Global top tracks", "global top hits 2026", Color(0xFF6366F1), Color(0xFF1E1B4B)),
        DesktopStation("Desi Hits", "Bollywood & Punjabi", "bollywood punjabi top hits", Color(0xFFF43F5E), Color(0xFF4C0519)),
        DesktopStation("Pop", "Chart-topping pop", "top pop songs 2026", Color(0xFFEC4899), Color(0xFF500724)),
        DesktopStation("Hip-Hop", "Bars & heavy bass", "hip hop rap hits 2026", Color(0xFFF59E0B), Color(0xFF451A03)),
        DesktopStation("Electronic", "Club & synth waves", "electronic dance edm hits", Color(0xFF06B6D4), Color(0xFF083344)),
        DesktopStation("Rock", "Modern & classic rock", "alternative rock anthems", Color(0xFFEF4444), Color(0xFF450A0A)),
    )

fun main() =
    application {
        val windowState = rememberWindowState(size = DpSize(1120.dp, 780.dp))
        Window(
            onCloseRequest = ::exitApplication,
            title = "NekoDeck",
            state = windowState,
        ) {
            val vm = remember { DesktopViewModel() }
            val palette by vm.accentPalette.collectAsState()
            val colorScheme =
                remember(palette) {
                    darkColorScheme(
                        primary = palette.primary,
                        onPrimary = palette.onPrimary,
                        secondary = palette.secondary,
                        background = Color(0xFF09090B),
                        surface = Color(0xFF0E0E12),
                        surfaceVariant = Color(0xFF1A1A20),
                        surfaceContainer = Color(0xFF16161B),
                        surfaceContainerHigh = Color(0xFF202026),
                        onBackground = Color(0xFFF4F4F6),
                        onSurface = Color(0xFFF4F4F6),
                        onSurfaceVariant = Color(0xFF9C9CA8),
                    )
                }
            DisposableEffect(Unit) { onDispose { vm.release() } }
            MaterialTheme(colorScheme = colorScheme) {
                NekoDeckDesktopApp(vm)
            }
        }
    }

@Composable
private fun NekoDeckDesktopApp(vm: DesktopViewModel) {
    val activeTab by vm.activeTab.collectAsState()
    val isPlayerExpanded by vm.isPlayerExpanded.collectAsState()
    val playerStyle by vm.playerStyle.collectAsState()
    val currentTrack by vm.currentTrack.collectAsState()
    val isPlaying by vm.player.isPlaying.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val positionMs by vm.player.positionMs.collectAsState()
    val durationMs by vm.player.durationMs.collectAsState()
    val volume by vm.player.volume.collectAsState()
    val likedTracks by vm.likedTracks.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val history by vm.history.collectAsState()
    val statusMessage by vm.statusMessage.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "tabContent",
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            ) { tab ->
                when (tab) {
                    DesktopTab.HOME -> HomeView(vm, statusMessage)
                    DesktopTab.EXPLORE -> ExploreView(vm)
                    DesktopTab.RADIO -> RadioView(vm)
                    DesktopTab.LIBRARY -> LibraryView(vm, likedTracks, playlists, history)
                    DesktopTab.SEARCH -> SearchView(vm, statusMessage)
                    DesktopTab.SETTINGS -> DesktopSettingsView(vm, playerStyle, likedTracks.size, playlists.size, history.size)
                }
            }
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (currentTrack != null) {
                FloatingMiniPlayerPill(
                    track = currentTrack!!,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = likedTracks.any { it.id == currentTrack!!.id },
                    positionMs = positionMs,
                    durationMs = durationMs,
                    volume = volume,
                    vm = vm,
                    onExpand = { vm.setPlayerExpanded(true) },
                )
            }
            FloatingGlassNavDock(
                activeTab = activeTab,
                onSelect = vm::selectTab,
            )
        }

        AnimatedVisibility(
            visible = isPlayerExpanded && currentTrack != null,
            enter = slideInVertically(spring(dampingRatio = 0.94f, stiffness = 240f)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(spring(dampingRatio = 0.96f, stiffness = 320f)) { it } + fadeOut(tween(180)),
        ) {
            currentTrack?.let { track ->
                DesktopNowPlayingOverlay(
                    track = track,
                    style = playerStyle,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    isLiked = likedTracks.any { it.id == track.id },
                    positionMs = positionMs,
                    durationMs = durationMs,
                    vm = vm,
                    onCollapse = { vm.setPlayerExpanded(false) },
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassNavDock(
    activeTab: DesktopTab,
    onSelect: (DesktopTab) -> Unit,
) {
    val tabs = DesktopTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val indicatorPos = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        indicatorPos.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
        )
    }

    Box(
        modifier =
            Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .height(62.dp)
                .clip(CircleShape)
                .background(Color(0xFF141418).copy(alpha = 0.86f))
                .border(
                    width = 0.9.dp,
                    brush =
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
                        ),
                    shape = CircleShape,
                ).padding(4.dp)
                .drawWithCache {
                    val slotW = size.width / tabs.size
                    val pillH = size.height
                    onDrawBehind {
                        val pos = indicatorPos.value.coerceIn(0f, tabs.lastIndex.toFloat())
                        val stretch = 1f + (abs(indicatorPos.velocity) * 0.03f).coerceAtMost(0.22f)
                        val w = slotW * stretch
                        val cx = pos * slotW + slotW / 2f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.14f),
                            topLeft = Offset(cx - w / 2f, 0f),
                            size = Size(w, pillH),
                            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                        )
                    }
                },
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                val selected = tab == activeTab
                val icon: ImageVector =
                    when (tab) {
                        DesktopTab.HOME -> Icons.Rounded.Home
                        DesktopTab.EXPLORE -> Icons.Rounded.Explore
                        DesktopTab.RADIO -> Icons.Rounded.Radio
                        DesktopTab.LIBRARY -> Icons.Rounded.LibraryMusic
                        DesktopTab.SEARCH -> Icons.Rounded.Search
                        DesktopTab.SETTINGS -> Icons.Rounded.Settings
                    }
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) Color.White else Color.White.copy(alpha = 0.58f),
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.58f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingMiniPlayerPill(
    track: DesktopTrack,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    vm: DesktopViewModel,
    onExpand: () -> Unit,
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier =
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF19191F).copy(alpha = 0.92f))
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))),
                    shape = RoundedCornerShape(24.dp),
                ).clickable(onClick = onExpand)
                .drawWithCache {
                    val h = 3.dp.toPx()
                    val inset = 20.dp.toPx()
                    val y = size.height - h - 1.dp.toPx()
                    val r = CornerRadius(h / 2f, h / 2f)
                    onDrawWithContent {
                        drawContent()
                        val w = (size.width - inset * 2f).coerceAtLeast(0f)
                        drawRoundRect(Color.White.copy(alpha = 0.14f), Offset(inset, y), Size(w, h), r)
                        if (progress > 0f) {
                            drawRoundRect(accent, Offset(inset, y), Size(w * progress, h), r)
                        }
                    }
                },
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteArtwork(track.thumbnailUrl, vm, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { vm.toggleLike(track) }) {
                Icon(
                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    null,
                    tint = if (isLiked) accent else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = { vm.playPrevious() }) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable { vm.player.togglePlayPause() },
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                } else {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            IconButton(onClick = { vm.playNext(allowAutoRadio = false) }) {
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = {
                    vm.selectLibrarySection(LibrarySection.QUEUE)
                    vm.selectTab(DesktopTab.LIBRARY)
                },
            ) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(20.dp))
            }
            Row(modifier = Modifier.width(105.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                Slider(value = volume, onValueChange = vm.player::setVolume, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HomeView(vm: DesktopViewModel, status: String?) {
    val tracks by vm.homeTracks.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("NekoDeck", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Text(status ?: "Trending & quick picks", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier =
                        Modifier.clickable {
                            vm.selectLibrarySection(LibrarySection.CRATE)
                            vm.selectTab(DesktopTab.LIBRARY)
                        },
                ) {
                    Text(
                        "3D Crate",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                IconButton(onClick = vm::loadHome) {
                    Icon(Icons.Rounded.Refresh, "Refresh", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(180.dp),
            contentPadding = PaddingValues(bottom = 165.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(tracks, key = { it.id }) { track ->
                TrackGridCard(track, track.id == current?.id, vm) { vm.playFromList(track, tracks) }
            }
        }
    }
}

@Composable
private fun ExploreView(vm: DesktopViewModel) {
    StationGrid("Explore", "Moods, genres & fresh charts", ExploreMoods) { vm.search(it) }
}

@Composable
private fun RadioView(vm: DesktopViewModel) {
    StationGrid("Radio", "Endless stations powered by YouTube Music", RadioStations) { vm.playRadio(it) }
}

@Composable
private fun StationGrid(
    title: String,
    subtitle: String,
    stations: List<DesktopStation>,
    onPick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 16.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(220.dp),
            contentPadding = PaddingValues(bottom = 165.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(stations, key = { it.title }) { st ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(st.start, st.end)))
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                            .clickable { onPick(st.query) }
                            .padding(18.dp),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Rounded.Radio, null, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(22.dp))
                        Column {
                            Text(st.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(st.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.80f))
                        }
                    }
                }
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
        Text("Search", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 12.dp))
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
                        focusedBorderColor = Color.White.copy(alpha = 0.28f),
                    ),
                modifier = Modifier.weight(1f),
            )
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.height(52.dp).clickable { vm.search() }) {
                Box(modifier = Modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Text("Go", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        if (searching) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(status ?: "Search YouTube Music to start listening.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 165.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(results, key = { it.id }) { track ->
                    TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, results) }
                }
            }
        }
    }
}

@Composable
private fun LibraryView(
    vm: DesktopViewModel,
    liked: List<DesktopTrack>,
    playlists: List<DesktopPlaylist>,
    history: List<HistoryEntry>,
) {
    val section by vm.librarySection.collectAsState()
    val queue by vm.queue.collectAsState()
    val homeTracks by vm.homeTracks.collectAsState()
    val current by vm.currentTrack.collectAsState()
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Library", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(0.75.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                        .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                LibrarySection.entries.forEach { sec ->
                    val selected = sec == section
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { vm.selectLibrarySection(sec) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            sec.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = section,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
            label = "librarySection",
            modifier = Modifier.fillMaxSize(),
        ) { activeSection ->
            when (activeSection) {
                LibrarySection.LIKED -> {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) {
                        if (liked.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Tap the heart on any song to save it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 165.dp)) {
                                items(liked, key = { it.id }) { track ->
                                    TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, liked) }
                                }
                            }
                        }
                    }
                }

                LibrarySection.PLAYLISTS -> PlaylistsSectionView(vm, playlists, current)

                LibrarySection.QUEUE -> {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${queue.size} tracks in queue", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TogglePill(
                                    icon = Icons.Rounded.Shuffle,
                                    label = "Shuffle",
                                    active = shuffleEnabled,
                                    onClick = vm::toggleShuffle,
                                )
                                TogglePill(
                                    icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    label = "Repeat: ${repeatMode.label}",
                                    active = repeatMode != RepeatMode.OFF,
                                    onClick = vm::cycleRepeat,
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) {
                            if (queue.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Play any song to build your queue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 165.dp)) {
                                    itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { _, track ->
                                        TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, queue) }
                                    }
                                }
                            }
                        }
                    }
                }

                LibrarySection.HISTORY -> HistorySectionView(vm, history, current)

                LibrarySection.CRATE -> {
                    val cratePool =
                        remember(liked, history, homeTracks) {
                            (liked + history.map { it.track } + homeTracks).distinctBy { it.id }
                        }
                    RecordCrateDesktopView(tracks = cratePool, currentTrack = current, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
            Modifier
                .border(
                    width = 0.75.dp,
                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                    shape = CircleShape,
                ).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlaylistsSectionView(
    vm: DesktopViewModel,
    playlists: List<DesktopPlaylist>,
    current: DesktopTrack?,
) {
    var newName by remember { mutableStateOf("") }
    var selectedId by remember(playlists) { mutableStateOf(playlists.firstOrNull()?.id) }
    val selected = playlists.firstOrNull { it.id == selectedId }

    Row(modifier = Modifier.fillMaxSize().padding(bottom = 160.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(modifier = Modifier.weight(0.9f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("New playlist name") },
                    singleLine = true,
                    shape = CircleShape,
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.White.copy(alpha = 0.28f),
                        ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clickable {
                                if (newName.isNotBlank()) {
                                    vm.createPlaylist(newName)
                                    newName = ""
                                }
                            },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, "Create", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) {
                if (playlists.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Create a local playlist to get started.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            val isSelected = pl.id == selected?.id
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                                        .clickable { selectedId = pl.id }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pl.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { vm.deletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.weight(1.3f).fillMaxHeight()) {
            if (selected == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Select a playlist to view its tracks.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(selected.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${selected.tracks.size} tracks · stored locally", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (current != null) {
                                TogglePill(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    label = "Add Current",
                                    active = true,
                                    onClick = { vm.addTrackToPlaylist(selected.id, current) },
                                )
                            }
                            if (selected.tracks.isNotEmpty()) {
                                TogglePill(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = "Play All",
                                    active = false,
                                    onClick = { vm.playFromList(selected.tracks.first(), selected.tracks) },
                                )
                            }
                        }
                    }
                    if (selected.tracks.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Play a song and tap \"Add Current\" to save it here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(selected.tracks, key = { it.id }) { track ->
                                TrackRow(track, track.id == current?.id, vm) { vm.playFromList(track, selected.tracks) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySectionView(
    vm: DesktopViewModel,
    history: List<HistoryEntry>,
    current: DesktopTrack?,
) {
    val topArtists =
        remember(history) {
            history
                .groupingBy { it.track.artist }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(5)
        }
    val historyTracks = remember(history) { history.map { it.track } }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (topArtists.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(topArtists, key = { it.key }) { (artist, count) ->
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            "$artist · $count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) {
            if (history.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Songs you play will show up here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 165.dp)) {
                    itemsIndexed(history, key = { idx, entry -> "${entry.track.id}_${entry.playedAtMs}_$idx" }) { _, entry ->
                        TrackRow(entry.track, entry.track.id == current?.id, vm) { vm.playFromList(entry.track, historyTracks) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordCrateDesktopView(
    tracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    vm: DesktopViewModel,
) {
    if (tracks.isEmpty()) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize().padding(bottom = 160.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Load home tracks or play music to fill your 3D Record Crate.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    var focusedIndex by remember(tracks.size) { mutableIntStateOf(0) }
    val safeIndex = focusedIndex.coerceIn(0, tracks.lastIndex)
    val focused = tracks[safeIndex]
    val accent = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier.fillMaxSize().padding(bottom = 165.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1.25f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            val windowRange = (safeIndex - 4).coerceAtLeast(0)..(safeIndex + 4).coerceAtMost(tracks.lastIndex)
            windowRange.reversed().forEach { idx ->
                val rel = idx - safeIndex
                val isFront = rel == 0
                val yOff by animateDpAsState(targetValue = (rel * -22).dp, animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f))
                val xOff by animateDpAsState(targetValue = (rel * 16).dp, animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f))
                val scale by animateFloatAsState(targetValue = (1f - abs(rel) * 0.055f).coerceAtLeast(0.72f), animationSpec = spring(dampingRatio = 0.8f, stiffness = 280f))
                val vinylPeek by animateDpAsState(targetValue = if (isFront) 68.dp else 0.dp, animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f))

                Box(
                    modifier =
                        Modifier
                            .zIndex(if (isFront) 20f else (10f - abs(rel)))
                            .offset(x = xOff, y = yOff)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = if (abs(rel) > 3) 0.45f else 1f
                                rotationX = if (isFront) 0f else 10f
                                cameraDistance = 14f * density
                            }.clickable {
                                if (isFront) vm.playFromList(tracks[idx], tracks) else focusedIndex = idx
                            },
                ) {
                    if (isFront) {
                        Box(
                            modifier =
                                Modifier
                                    .offset(x = vinylPeek)
                                    .size(226.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color(0xFF28282E), Color(0xFF0A0A0D), Color(0xFF1D1D22), Color(0xFF08080A)),
                                        ),
                                    ).border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(accent.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF09090B)))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF18181D),
                        shadowElevation = if (isFront) 18.dp else 6.dp,
                        modifier =
                            Modifier
                                .size(230.dp)
                                .border(
                                    width = if (isFront) 1.2.dp else 0.75.dp,
                                    color = if (isFront) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(16.dp),
                                ),
                    ) {
                        RemoteArtwork(tracks[idx].thumbnailUrl, vm, Modifier.fillMaxSize())
                    }
                }
            }

            Canvas(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .width(330.dp)
                        .height(52.dp)
                        .zIndex(30f),
            ) {
                val path =
                    Path().apply {
                        moveTo(size.width * 0.05f, 0f)
                        lineTo(size.width * 0.95f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                drawPath(path, Brush.verticalGradient(listOf(Color(0xFF23232A).copy(alpha = 0.92f), Color(0xFF111115))))
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.weight(0.85f).border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp)),
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("3D Record Crate", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                Text(focused.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(focused.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${safeIndex + 1} of ${tracks.size} records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (safeIndex > 0) focusedIndex = safeIndex - 1 }) {
                        Icon(Icons.Rounded.ChevronLeft, "Previous record", tint = Color.White)
                    }
                    Surface(
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier.clickable { vm.playFromList(focused, tracks) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary)
                            Text(if (currentTrack?.id == focused.id) "Playing" else "Spin Record", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    IconButton(onClick = { if (safeIndex < tracks.lastIndex) focusedIndex = safeIndex + 1 }) {
                        Icon(Icons.Rounded.ChevronRight, "Next record", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackGridCard(track: DesktopTrack, isActive: Boolean, vm: DesktopViewModel, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (isActive) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp)) else Modifier)
                .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RemoteArtwork(track.thumbnailUrl, vm, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)))
            Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TrackRow(track: DesktopTrack, isActive: Boolean, vm: DesktopViewModel, onClick: () -> Unit) {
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
        IconButton(onClick = { vm.enqueue(track) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Add, "Add to queue", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        if (track.durationSec > 0) {
            Text(formatTime(track.durationSec * 1000L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun DesktopSettingsView(
    vm: DesktopViewModel,
    playerStyle: DesktopPlayerStyle,
    likedCount: Int,
    playlistCount: Int,
    historyCount: Int,
) {
    val palette by vm.accentPalette.collectAsState()
    val eqPreset by vm.eqPreset.collectAsState()
    val autoRadio by vm.autoRadioEnabled.collectAsState()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 170.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text("NekoDeck 15.2.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Player Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesktopPlayerStyle.entries.forEach { style ->
                        val selected = style == playerStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).clickable { vm.setPlayerStyle(style) },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    style.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Accent Palette", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccentPalette.entries.forEach { option ->
                        val selected = option == palette
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) option.primary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 1.2.dp else 0.dp,
                                        color = if (selected) option.primary else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                    ).clickable { vm.setAccentPalette(option) },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(option.primary))
                                Text(option.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Equalizer (mpv)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EqPreset.entries.forEach { preset ->
                        val selected = preset == eqPreset
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).clickable { vm.setEqPreset(preset) },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    preset.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Playback & Audio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Auto-Radio", style = MaterialTheme.typography.titleMedium)
                            Text("Continue with similar tracks when the queue finishes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoRadio, onCheckedChange = { vm.toggleAutoRadio() })
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.08f)))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("mpv Playback Backend", style = MaterialTheme.typography.titleMedium)
                            Text("Unix socket IPC · live EQ filters · multi-provider TTML/LRC lyrics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape = CircleShape, color = if (vm.player.isAvailable) Color(0xFF1DB954).copy(alpha = 0.18f) else Color(0xFFEF4444).copy(alpha = 0.18f)) {
                            Text(
                                if (vm.player.isAvailable) "Ready" else "Missing mpv",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (vm.player.isAvailable) Color(0xFF4ADE80) else Color(0xFFF87171),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Library & Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Local Library Stats", style = MaterialTheme.typography.titleMedium)
                        Text("$likedCount liked · $playlistCount playlists · $historyCount plays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.08f)))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.clearLiked() }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Liked Songs", style = MaterialTheme.typography.titleMedium)
                            Text("Stored in ~/.config/nekodeck/liked.json", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Clear", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.08f)))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.clearHistory() }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Listening History", style = MaterialTheme.typography.titleMedium)
                            Text("Stored in ~/.config/nekodeck/history.json", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Clear", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
