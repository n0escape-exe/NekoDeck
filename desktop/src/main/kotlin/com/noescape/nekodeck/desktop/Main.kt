package com.noescape.nekodeck.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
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
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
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
        val windowState = rememberWindowState(size = DpSize(1240.dp, 820.dp))
        val vm = remember { DesktopViewModel() }
        DisposableEffect(Unit) { onDispose { vm.release() } }

        Window(
            onCloseRequest = ::exitApplication,
            title = "NekoDeck",
            state = windowState,
            onPreviewKeyEvent = { ev ->
                if (ev.type != KeyEventType.KeyDown) return@Window false
                val typingInSearch = vm.activeTab.value == DesktopTab.SEARCH && !vm.isPlayerExpanded.value
                when {
                    (ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.K -> {
                        vm.selectTab(DesktopTab.SEARCH)
                        true
                    }
                    ev.key == Key.Escape && vm.isPlayerExpanded.value -> {
                        vm.setPlayerExpanded(false)
                        true
                    }
                    ev.key == Key.Spacebar && !typingInSearch -> {
                        if (vm.currentTrack.value != null) vm.player.togglePlayPause()
                        true
                    }
                    ev.key == Key.DirectionRight && ev.isShiftPressed && !typingInSearch -> {
                        vm.playNext(allowAutoRadio = false)
                        true
                    }
                    ev.key == Key.DirectionLeft && ev.isShiftPressed && !typingInSearch -> {
                        vm.playPrevious()
                        true
                    }
                    ev.key == Key.DirectionRight && !typingInSearch -> {
                        val dur = vm.player.durationMs.value
                        val next = (vm.player.positionMs.value + 5000L).coerceAtMost(dur.coerceAtLeast(0L))
                        vm.player.seekTo(next)
                        true
                    }
                    ev.key == Key.DirectionLeft && !typingInSearch -> {
                        val next = (vm.player.positionMs.value - 5000L).coerceAtLeast(0L)
                        vm.player.seekTo(next)
                        true
                    }
                    ev.key == Key.DirectionUp && !typingInSearch -> {
                        vm.player.setVolume((vm.player.volume.value + 0.05f).coerceIn(0f, 1f))
                        true
                    }
                    ev.key == Key.DirectionDown && !typingInSearch -> {
                        vm.player.setVolume((vm.player.volume.value - 0.05f).coerceIn(0f, 1f))
                        true
                    }
                    ev.key == Key.L && !typingInSearch -> {
                        vm.currentTrack.value?.let { vm.toggleLike(it) }
                        true
                    }
                    else -> false
                }
            },
        ) {
            val palette by vm.accentPalette.collectAsState()
            val colorScheme =
                remember(palette) {
                    darkColorScheme(
                        primary = palette.primary,
                        onPrimary = palette.onPrimary,
                        secondary = palette.secondary,
                        background = Color(0xFF0A0A0D),
                        surface = Color(0xFF101015),
                        surfaceVariant = Color(0xFF1A1A22),
                        surfaceContainer = Color(0xFF14141A),
                        surfaceContainerHigh = Color(0xFF1E1E26),
                        onBackground = Color(0xFFF5F5F7),
                        onSurface = Color(0xFFF5F5F7),
                        onSurfaceVariant = Color(0xFF8E8E9B),
                    )
                }
            MaterialTheme(colorScheme = colorScheme) {
                NekoDeckDesktopApp(vm)
            }
        }
    }

@Composable
private fun NekoDeckDesktopApp(vm: DesktopViewModel) {
    val activeTab by vm.activeTab.collectAsState()
    val librarySection by vm.librarySection.collectAsState()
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
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()

    var currentArt by remember(currentTrack?.thumbnailUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(currentTrack?.thumbnailUrl) {
        currentArt = vm.loadArtwork(currentTrack?.thumbnailUrl)
    }
    val artColors = remember(currentArt) { ArtworkPalette.extract(currentArt) }
    val ambientGlow by animateColorAsState(
        targetValue = if (currentArt != null) artColors.glow else Color(0xFF1D2436),
        animationSpec = tween(900),
    )
    val liveAccent by animateColorAsState(
        targetValue = if (currentArt != null) artColors.accent else MaterialTheme.colorScheme.primary,
        animationSpec = tween(700),
    )

    var selectedPlaylistId by remember(playlists) { mutableStateOf<String?>(playlists.firstOrNull()?.id) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0D))) {
        // Subtle ambient cover-art glow wash behind the whole window
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(ambientGlow.copy(alpha = 0.24f), Color.Transparent),
                            radius = 1100f,
                        ),
                    ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            DesktopSidebar(
                activeTab = activeTab,
                librarySection = librarySection,
                likedCount = likedTracks.size,
                playlists = playlists,
                mpvReady = vm.player.isAvailable,
                accent = liveAccent,
                onSelectTab = vm::selectTab,
                onSelectLibrarySection = { sec ->
                    vm.selectLibrarySection(sec)
                    vm.selectTab(DesktopTab.LIBRARY)
                },
                onSelectPlaylist = { plId ->
                    selectedPlaylistId = plId
                    vm.selectLibrarySection(LibrarySection.PLAYLISTS)
                    vm.selectTab(DesktopTab.LIBRARY)
                },
                onCreatePlaylist = { vm.createPlaylist(it) },
            )

            // Vertical hairline separator
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.06f)))

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(110)) },
                    label = "desktopContent",
                    modifier = Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 24.dp),
                ) { tab ->
                    when (tab) {
                        DesktopTab.HOME -> HomeView(vm, statusMessage, liveAccent)
                        DesktopTab.EXPLORE -> ExploreView(vm)
                        DesktopTab.RADIO -> RadioView(vm)
                        DesktopTab.LIBRARY ->
                            LibraryView(
                                vm = vm,
                                liked = likedTracks,
                                playlists = playlists,
                                history = history,
                                selectedPlaylistId = selectedPlaylistId,
                                onSelectPlaylist = { selectedPlaylistId = it },
                                accent = liveAccent,
                            )
                        DesktopTab.SEARCH -> SearchView(vm, statusMessage, liveAccent)
                        DesktopTab.SETTINGS -> DesktopSettingsView(vm, playerStyle, likedTracks.size, playlists.size, history.size)
                    }
                }

                // Bottom frosted Now-Playing bar
                if (currentTrack != null) {
                    DesktopNowPlayingBar(
                        track = currentTrack!!,
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        isLiked = likedTracks.any { it.id == currentTrack!!.id },
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        volume = volume,
                        accent = liveAccent,
                        vm = vm,
                        onExpand = { vm.setPlayerExpanded(true) },
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }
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
private fun DesktopSidebar(
    activeTab: DesktopTab,
    librarySection: LibrarySection,
    likedCount: Int,
    playlists: List<DesktopPlaylist>,
    mpvReady: Boolean,
    accent: Color,
    onSelectTab: (DesktopTab) -> Unit,
    onSelectLibrarySection: (LibrarySection) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
) {
    var addingPlaylist by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }

    Column(
        modifier =
            Modifier
                .width(232.dp)
                .fillMaxHeight()
                .background(Color(0xFF0E0E13).copy(alpha = 0.88f))
                .padding(horizontal = 14.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "NekoDeck",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                color = Color.White,
            )
            Box(
                modifier =
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (mpvReady) Color(0xFF4ADE80) else Color(0xFFF87171)),
            )
        }

        Spacer(Modifier.height(18.dp))

        SidebarSectionLabel("DISCOVER")
        SidebarItem(Icons.Rounded.Home, "Home", activeTab == DesktopTab.HOME, accent) { onSelectTab(DesktopTab.HOME) }
        SidebarItem(Icons.Rounded.Explore, "Explore", activeTab == DesktopTab.EXPLORE, accent) { onSelectTab(DesktopTab.EXPLORE) }
        SidebarItem(Icons.Rounded.Radio, "Radio", activeTab == DesktopTab.RADIO, accent) { onSelectTab(DesktopTab.RADIO) }
        SidebarItem(Icons.Rounded.Search, "Search", activeTab == DesktopTab.SEARCH, accent, trailing = "Ctrl+K") { onSelectTab(DesktopTab.SEARCH) }

        Spacer(Modifier.height(18.dp))

        SidebarSectionLabel("LIBRARY")
        SidebarItem(
            Icons.Rounded.Favorite,
            "Liked Songs",
            activeTab == DesktopTab.LIBRARY && librarySection == LibrarySection.LIKED,
            accent,
            trailing = if (likedCount > 0) likedCount.toString() else null,
        ) { onSelectLibrarySection(LibrarySection.LIKED) }
        SidebarItem(
            Icons.Rounded.Album,
            "3D Crate",
            activeTab == DesktopTab.LIBRARY && librarySection == LibrarySection.CRATE,
            accent,
        ) { onSelectLibrarySection(LibrarySection.CRATE) }
        SidebarItem(
            Icons.AutoMirrored.Rounded.QueueMusic,
            "Queue",
            activeTab == DesktopTab.LIBRARY && librarySection == LibrarySection.QUEUE,
            accent,
        ) { onSelectLibrarySection(LibrarySection.QUEUE) }
        SidebarItem(
            Icons.Rounded.History,
            "History",
            activeTab == DesktopTab.LIBRARY && librarySection == LibrarySection.HISTORY,
            accent,
        ) { onSelectLibrarySection(LibrarySection.HISTORY) }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("PLAYLISTS", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.36f))
            Icon(
                Icons.Rounded.Add,
                "New playlist",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp).clip(CircleShape).clickable { addingPlaylist = !addingPlaylist },
            )
        }

        AnimatedVisibility(visible = addingPlaylist) {
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                placeholder = { Text("Playlist name", fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions =
                    KeyboardActions(
                        onDone = {
                            if (draftName.isNotBlank()) {
                                onCreatePlaylist(draftName)
                                draftName = ""
                                addingPlaylist = false
                            }
                        },
                    ),
                shape = RoundedCornerShape(10.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = accent.copy(alpha = 0.6f),
                    ),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(playlists, key = { it.id }) { pl ->
                SidebarItem(
                    icon = Icons.Rounded.LibraryMusic,
                    label = pl.name,
                    selected = false,
                    accent = accent,
                    trailing = pl.tracks.size.takeIf { it > 0 }?.toString(),
                ) { onSelectPlaylist(pl.id) }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
        Spacer(Modifier.height(8.dp))
        SidebarItem(Icons.Rounded.Settings, "Settings", activeTab == DesktopTab.SETTINGS, accent) { onSelectTab(DesktopTab.SETTINGS) }
    }
}

@Composable
private fun SidebarSectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = Color.White.copy(alpha = 0.36f),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun SidebarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) Color.White.copy(alpha = 0.11f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            icon,
            null,
            tint = if (selected) accent else Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(18.dp),
        )
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(trailing, fontSize = 10.sp, color = Color.White.copy(alpha = 0.38f))
        }
    }
}

@Composable
private fun DesktopNowPlayingBar(
    track: DesktopTrack,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    accent: Color,
    vm: DesktopViewModel,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF14141B).copy(alpha = 0.90f))
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
    ) {
        // Clickable hairline seek bar along the top edge
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            vm.player.seekTo((frac * durationMs).toLong())
                        }
                    },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(2.5.dp).background(Color.White.copy(alpha = 0.08f)))
            Box(Modifier.fillMaxWidth(progress).height(2.5.dp).background(accent))
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Track info (clickable to expand full player)
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onExpand).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RemoteArtwork(track.thumbnailUrl, vm, Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, fontSize = 12.sp, color = Color.White.copy(alpha = 0.58f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            IconButton(onClick = { vm.toggleLike(track) }, modifier = Modifier.size(34.dp)) {
                Icon(
                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    null,
                    tint = if (isLiked) accent else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
            }

            // Center transport
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::toggleShuffle, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Shuffle, null, tint = if (shuffleEnabled) accent else Color.White.copy(alpha = 0.48f), modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = vm::playPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Box(
                    modifier =
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { vm.player.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color(0xFF0A0A0D), modifier = Modifier.size(16.dp))
                    } else {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0A0D), modifier = Modifier.size(22.dp))
                    }
                }
                IconButton(onClick = { vm.playNext(allowAutoRadio = false) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = vm::cycleRepeat, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        null,
                        tint = if (repeatMode != RepeatMode.OFF) accent else Color.White.copy(alpha = 0.48f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Text(
                "${formatTime(positionMs)} / ${if (durationMs > 0L) formatTime(durationMs) else "--:--"}",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.45f),
            )

            Row(modifier = Modifier.width(104.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(16.dp))
                Slider(
                    value = volume,
                    onValueChange = vm.player::setVolume,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White.copy(alpha = 0.85f), inactiveTrackColor = Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.weight(1f),
                )
            }

            IconButton(onClick = onExpand, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.OpenInFull, "Expand player", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun HomeView(vm: DesktopViewModel, status: String?, accent: Color) {
    val tracks by vm.homeTracks.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Listen Now", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Color.White)
                Text(status ?: "Trending picks & quick plays from YouTube Music", fontSize = 13.sp, color = Color.White.copy(alpha = 0.52f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.clickable { vm.selectLibrarySection(LibrarySection.CRATE); vm.selectTab(DesktopTab.LIBRARY) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Album, null, tint = accent, modifier = Modifier.size(15.dp))
                        Text("3D Crate", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
                IconButton(onClick = vm::loadHome) {
                    Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White.copy(alpha = 0.62f))
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(172.dp),
            contentPadding = PaddingValues(bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            items(tracks, key = { it.id }) { track ->
                TrackGridCard(track, track.id == current?.id, accent, vm) { vm.playFromList(track, tracks) }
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
    StationGrid("Radio", "Endless stations tuned live from YouTube Music", RadioStations) { vm.playRadio(it) }
}

@Composable
private fun StationGrid(
    title: String,
    subtitle: String,
    stations: List<DesktopStation>,
    onPick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Color.White)
        Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.52f), modifier = Modifier.padding(top = 2.dp, bottom = 20.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(220.dp),
            contentPadding = PaddingValues(bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(stations, key = { it.title }) { st ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(st.start, st.end)))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                            .clickable { onPick(st.query) }
                            .padding(18.dp),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Rounded.Radio, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                        Column {
                            Text(st.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(st.subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchView(vm: DesktopViewModel, status: String?, accent: Color) {
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()
    val searching by vm.isSearching.collectAsState()
    val current by vm.currentTrack.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text("Search", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Color.White, modifier = Modifier.padding(bottom = 14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::updateSearchQuery,
                placeholder = { Text("Search songs, artists, albums…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.55f)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                shape = RoundedCornerShape(14.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = accent.copy(alpha = 0.5f),
                    ),
                modifier = Modifier.weight(1f),
            )
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.height(52.dp).clickable { vm.search() }) {
                Box(modifier = Modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Text("Search", fontWeight = FontWeight.Bold, color = Color(0xFF0A0A0D))
                }
            }
        }

        when {
            searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = accent) }
            results.isEmpty() ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(status ?: "Type a song, artist, or vibe and hit Enter.", color = Color.White.copy(alpha = 0.48f))
                }
            else -> {
                LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(results, key = { it.id }) { track ->
                        TrackRow(track, track.id == current?.id, accent, vm) { vm.playFromList(track, results) }
                    }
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
    selectedPlaylistId: String?,
    onSelectPlaylist: (String) -> Unit,
    accent: Color,
) {
    val section by vm.librarySection.collectAsState()
    val queue by vm.queue.collectAsState()
    val homeTracks by vm.homeTracks.collectAsState()
    val current by vm.currentTrack.collectAsState()
    val shuffleEnabled by vm.shuffleEnabled.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(section.label, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Color.White)
            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                LibrarySection.entries.forEach { sec ->
                    val selected = sec == section
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { vm.selectLibrarySection(sec) }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Text(
                            sec.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.56f),
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = section,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
            label = "librarySection",
            modifier = Modifier.fillMaxSize(),
        ) { activeSection ->
            when (activeSection) {
                LibrarySection.LIKED -> {
                    if (liked.isEmpty()) {
                        EmptyStateText("Tap the heart icon (or press L) on any track to save it here.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(liked, key = { it.id }) { track ->
                                TrackRow(track, track.id == current?.id, accent, vm) { vm.playFromList(track, liked) }
                            }
                        }
                    }
                }

                LibrarySection.PLAYLISTS -> PlaylistsSectionView(vm, playlists, selectedPlaylistId, onSelectPlaylist, current, accent)

                LibrarySection.QUEUE -> {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TogglePill(Icons.Rounded.Shuffle, "Shuffle", shuffleEnabled, accent, vm::toggleShuffle)
                            TogglePill(
                                if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                "Repeat: ${repeatMode.label}",
                                repeatMode != RepeatMode.OFF,
                                accent,
                                vm::cycleRepeat,
                            )
                            Spacer(Modifier.weight(1f))
                            Text("${queue.size} tracks", fontSize = 12.sp, color = Color.White.copy(alpha = 0.48f))
                        }
                        if (queue.isEmpty()) {
                            EmptyStateText("Start playing a song to build your queue.")
                        } else {
                            LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { _, track ->
                                    TrackRow(track, track.id == current?.id, accent, vm) { vm.playFromList(track, queue) }
                                }
                            }
                        }
                    }
                }

                LibrarySection.HISTORY -> HistorySectionView(vm, history, current, accent)

                LibrarySection.CRATE -> {
                    val cratePool = remember(liked, history, homeTracks) { (liked + history.map { it.track } + homeTracks).distinctBy { it.id } }
                    RecordCrateDesktopView(cratePool, current, accent, vm)
                }
            }
        }
    }
}

@Composable
private fun EmptyStateText(message: String) {
    Box(Modifier.fillMaxSize().padding(bottom = 110.dp), contentAlignment = Alignment.Center) {
        Text(message, fontSize = 14.sp, color = Color.White.copy(alpha = 0.46f))
    }
}

@Composable
private fun TogglePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(if (active) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                .border(0.75.dp, if (active) accent.copy(alpha = 0.50f) else Color.Transparent, CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, tint = if (active) accent else Color.White.copy(alpha = 0.62f), modifier = Modifier.size(15.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (active) accent else Color.White.copy(alpha = 0.72f))
    }
}

@Composable
private fun PlaylistsSectionView(
    vm: DesktopViewModel,
    playlists: List<DesktopPlaylist>,
    selectedPlaylistId: String?,
    onSelectPlaylist: (String) -> Unit,
    current: DesktopTrack?,
    accent: Color,
) {
    var newName by remember { mutableStateOf("") }
    val selected = playlists.firstOrNull { it.id == selectedPlaylistId } ?: playlists.firstOrNull()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("Create a playlist…") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = accent.copy(alpha = 0.5f),
                    ),
                modifier = Modifier.widthIn(max = 320.dp).weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier =
                    Modifier
                        .height(48.dp)
                        .clickable {
                            if (newName.isNotBlank()) {
                                vm.createPlaylist(newName)
                                newName = ""
                            }
                        },
            ) {
                Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("Create", fontWeight = FontWeight.Bold, color = Color(0xFF0A0A0D))
                }
            }
        }

        if (playlists.isEmpty()) {
            EmptyStateText("No local playlists yet. Create one above or from the sidebar.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(playlists, key = { it.id }) { pl ->
                    val isSelected = pl.id == selected?.id
                    Row(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                                .clickable { onSelectPlaylist(pl.id) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(pl.name, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = Color.White)
                        Text("${pl.tracks.size}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.48f))
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            "Delete",
                            tint = Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.size(15.dp).clickable { vm.deletePlaylist(pl.id) },
                        )
                    }
                }
            }

            selected?.let { pl ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${pl.name} · ${pl.tracks.size} tracks", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.78f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (current != null) {
                            TogglePill(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add Current", true, accent) { vm.addTrackToPlaylist(pl.id, current) }
                        }
                        if (pl.tracks.isNotEmpty()) {
                            TogglePill(Icons.Rounded.PlayArrow, "Play All", false, accent) { vm.playFromList(pl.tracks.first(), pl.tracks) }
                        }
                    }
                }

                if (pl.tracks.isEmpty()) {
                    EmptyStateText("Play a song and tap \"Add Current\" to save it in ${pl.name}.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(pl.tracks, key = { it.id }) { track ->
                            TrackRow(track, track.id == current?.id, accent, vm) { vm.playFromList(track, pl.tracks) }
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
    accent: Color,
) {
    val topArtists =
        remember(history) {
            history.groupingBy { it.track.artist }.eachCount().entries.sortedByDescending { it.value }.take(6)
        }
    val historyTracks = remember(history) { history.map { it.track } }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (topArtists.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(topArtists, key = { it.key }) { (artist, count) ->
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("$artist · $count", fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }
        }
        if (history.isEmpty()) {
            EmptyStateText("Songs you play will appear here.")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                itemsIndexed(history, key = { idx, e -> "${e.track.id}_${e.playedAtMs}_$idx" }) { _, entry ->
                    TrackRow(entry.track, entry.track.id == current?.id, accent, vm) { vm.playFromList(entry.track, historyTracks) }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RecordCrateDesktopView(
    tracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    accent: Color,
    vm: DesktopViewModel,
) {
    if (tracks.isEmpty()) {
        EmptyStateText("Load Home or play a few songs to fill your 3D Record Crate.")
        return
    }

    var focusedIndex by remember(tracks.size) { mutableIntStateOf(0) }
    val safeIndex = focusedIndex.coerceIn(0, tracks.lastIndex)
    val focused = tracks[safeIndex]

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(bottom = 104.dp)
                .onPointerEvent(PointerEventType.Scroll) { ev ->
                    val dy = ev.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (dy > 0f && safeIndex < tracks.lastIndex) focusedIndex = safeIndex + 1
                    if (dy < 0f && safeIndex > 0) focusedIndex = safeIndex - 1
                },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(340.dp),
            contentAlignment = Alignment.Center,
        ) {
            val windowRange = (safeIndex - 4).coerceAtLeast(0)..(safeIndex + 4).coerceAtMost(tracks.lastIndex)
            windowRange.reversed().forEach { idx ->
                val rel = idx - safeIndex
                val isFront = rel == 0
                val xOff by animateDpAsState(targetValue = (rel * 74).dp, animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f))
                val yOff by animateDpAsState(targetValue = (abs(rel) * 14).dp, animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f))
                val scale by animateFloatAsState(targetValue = (1f - abs(rel) * 0.11f).coerceAtLeast(0.58f), animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f))
                val rotY by animateFloatAsState(targetValue = (rel * -28f).coerceIn(-52f, 52f), animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f))
                val vinylPeek by animateDpAsState(targetValue = if (isFront) 78.dp else 0.dp, animationSpec = spring(dampingRatio = 0.72f, stiffness = 210f))

                Box(
                    modifier =
                        Modifier
                            .zIndex(if (isFront) 30f else (15f - abs(rel)))
                            .offset(x = xOff, y = yOff)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationY = rotY
                                alpha = (1f - abs(rel) * 0.18f).coerceAtLeast(0.28f)
                                cameraDistance = 16f * density
                            }.clickable {
                                if (isFront) vm.playFromList(tracks[idx], tracks) else focusedIndex = idx
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isFront) {
                        Box(
                            modifier =
                                Modifier
                                    .offset(x = vinylPeek)
                                    .size(262.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color(0xFF2B2B32), Color(0xFF0A0A0D), Color(0xFF1D1D23), Color(0xFF09090C), Color(0xFF18181D)),
                                        ),
                                    ).border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(72.dp).clip(CircleShape).background(accent.copy(alpha = 0.90f)))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF0A0A0D)))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF16161C),
                        shadowElevation = if (isFront) 26.dp else 8.dp,
                        modifier =
                            Modifier
                                .size(268.dp)
                                .border(
                                    width = if (isFront) 1.dp else 0.5.dp,
                                    color = Color.White.copy(alpha = if (isFront) 0.24f else 0.10f),
                                    shape = RoundedCornerShape(16.dp),
                                ),
                    ) {
                        RemoteArtwork(tracks[idx].thumbnailUrl, vm, Modifier.fillMaxSize())
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(focused.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${focused.artist} · ${safeIndex + 1} / ${tracks.size}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.58f), maxLines = 1)
        }

        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (safeIndex > 0) focusedIndex = safeIndex - 1 }) {
                Icon(Icons.Rounded.ChevronLeft, "Previous", tint = Color.White.copy(alpha = 0.8f))
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.clickable { vm.playFromList(focused, tracks) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0A0D), modifier = Modifier.size(19.dp))
                    Text(
                        if (currentTrack?.id == focused.id) "Now Spinning" else "Spin Record",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0A0D),
                    )
                }
            }
            IconButton(onClick = { if (safeIndex < tracks.lastIndex) focusedIndex = safeIndex + 1 }) {
                Icon(Icons.Rounded.ChevronRight, "Next", tint = Color.White.copy(alpha = 0.8f))
            }
        }
        Text("Scroll or click a sleeve to riffle", fontSize = 11.sp, color = Color.White.copy(alpha = 0.34f), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TrackGridCard(track: DesktopTrack, isActive: Boolean, accent: Color, vm: DesktopViewModel, onClick: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .then(if (isActive) Modifier.border(1.5.dp, accent, RoundedCornerShape(14.dp)) else Modifier),
        ) {
            RemoteArtwork(track.thumbnailUrl, vm, Modifier.fillMaxSize())
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                track.title,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) accent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.artist,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.52f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackRow(track: DesktopTrack, isActive: Boolean, accent: Color, vm: DesktopViewModel, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isActive) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RemoteArtwork(track.thumbnailUrl, vm, Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) accent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(track.artist, fontSize = 12.sp, color = Color.White.copy(alpha = 0.50f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = { vm.enqueue(track) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Add, "Queue", tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(17.dp))
        }
        if (track.durationSec > 0) {
            Text(formatTime(track.durationSec * 1000L), fontSize = 11.sp, color = Color.White.copy(alpha = 0.40f))
        }
    }
}

@Composable
private fun RemoteArtwork(url: String?, vm: DesktopViewModel, modifier: Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) { bitmap = vm.loadArtwork(url) }
    Box(modifier = modifier.background(Color(0xFF1A1A22)), contentAlignment = Alignment.Center) {
        val img = bitmap
        if (img != null) {
            Image(img, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.28f))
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
                .padding(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Settings", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, color = Color.White)
            Box(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text("NekoDeck 15.2.0", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
            }
        }

        SettingsGroup("Player Style") {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DesktopPlayerStyle.entries.forEach { style ->
                    val selected = style == playerStyle
                    ChoiceChip(style.label, selected, Modifier.weight(1f)) { vm.setPlayerStyle(style) }
                }
            }
        }

        SettingsGroup("Fallback Accent") {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentPalette.entries.forEach { option ->
                    val selected = option == palette
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) option.primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                                .border(if (selected) 1.dp else 0.dp, if (selected) option.primary else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { vm.setAccentPalette(option) }
                                .padding(vertical = 11.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(11.dp).clip(CircleShape).background(option.primary))
                        Text(option.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = Color.White, maxLines = 1)
                    }
                }
            }
        }

        SettingsGroup("Equalizer (mpv)") {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EqPreset.entries.forEach { preset ->
                    ChoiceChip(preset.label, preset == eqPreset, Modifier.weight(1f)) { vm.setEqPreset(preset) }
                }
            }
        }

        SettingsGroup("Playback & Shortcuts") {
            SettingsRow(
                title = "Auto-Radio",
                subtitle = "Queue similar tracks automatically when your queue ends",
                trailing = { Switch(checked = autoRadio, onCheckedChange = { vm.toggleAutoRadio() }) },
            )
            SettingsDivider()
            SettingsRow(
                title = "Keyboard Shortcuts",
                subtitle = "Space Play/Pause · Ctrl+K Search · ←/→ Seek 5s · Shift+←/→ Skip · L Like · Esc Close",
                trailing = {},
            )
            SettingsDivider()
            SettingsRow(
                title = "mpv Audio Backend",
                subtitle = "Unix socket IPC · live EQ filters · SimpMusic / LRCLIB / KuGou / BetterLyrics",
                trailing = {
                    Text(
                        if (vm.player.isAvailable) "Ready" else "Missing mpv",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (vm.player.isAvailable) Color(0xFF4ADE80) else Color(0xFFF87171),
                    )
                },
            )
        }

        SettingsGroup("Local Library") {
            SettingsRow("Stats", "$likedCount liked · $playlistCount playlists · $historyCount plays", trailing = {})
            SettingsDivider()
            SettingsRow("Liked Songs", "~/.config/nekodeck/liked.json", onClick = vm::clearLiked) {
                Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
            SettingsDivider()
            SettingsRow("Listening History", "~/.config/nekodeck/history.json", onClick = vm::clearHistory) {
                Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.52f), modifier = Modifier.padding(horizontal = 6.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp)),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White)
            Text(subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.48f))
        }
        trailing()
    }
}

@Composable
private fun SettingsDivider() {
    Box(Modifier.fillMaxWidth().height(0.6.dp).background(Color.White.copy(alpha = 0.06f)))
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) Color.White else Color.White.copy(alpha = 0.06f))
                .clickable(onClick = onClick)
                .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF0A0A0D) else Color.White.copy(alpha = 0.80f),
            maxLines = 1,
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
