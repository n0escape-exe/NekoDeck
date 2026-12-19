/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.noescape.nekodeck.LocalDatabase
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.R
import com.noescape.nekodeck.constants.AppBarHeight
import com.noescape.nekodeck.constants.ChipSortTypeKey
import com.noescape.nekodeck.constants.DefaultLibraryFilterOrderPreference
import com.noescape.nekodeck.constants.LibraryChipOrderKey
import com.noescape.nekodeck.constants.LibraryFilter
import com.noescape.nekodeck.constants.PlaylistTagOrderKey
import com.noescape.nekodeck.constants.ShowSpotifyPlaylistsKey
import com.noescape.nekodeck.constants.ShowTagsInLibraryKey
import com.noescape.nekodeck.constants.toLibraryFilterOrder
import com.noescape.nekodeck.constants.toPlaylistTagOrder
import com.noescape.nekodeck.db.entities.TagEntity
import com.noescape.nekodeck.extensions.toEnum
import com.noescape.nekodeck.ui.component.LocalDockScrollState
import com.noescape.nekodeck.ui.component.TagsManagementDialog
import com.noescape.nekodeck.ui.theme.SonoraMotion
import com.noescape.nekodeck.ui.utils.resetHeightOffset
import com.noescape.nekodeck.utils.dataStore

internal val LibraryHeaderContentPadding = 64.dp
internal val LibraryPullToRefreshIndicatorOffset = 0.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val reducedMotion = LocalAnimationsDisabled.current
    val context = LocalContext.current
    val preferences by context.dataStore.data.collectAsStateWithLifecycle(initialValue = null)
    val prefs = preferences ?: return
    val defaultFilter = prefs[ChipSortTypeKey].toEnum(LibraryFilter.LIBRARY)
    val showTagsInLibrary = prefs[ShowTagsInLibraryKey] ?: true
    val showSpotifyPlaylists = prefs[ShowSpotifyPlaylistsKey] ?: false
    val libraryChipOrderPreference = prefs[LibraryChipOrderKey] ?: DefaultLibraryFilterOrderPreference
    val playlistTagOrderPreference = prefs[PlaylistTagOrderKey].orEmpty()
    val database = LocalDatabase.current
    val (selectedTagIds, onSelectedTagIdsChange) = rememberPlaylistTagFilterState(database)
    val allTags by remember(database) { database.allTags() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var showTagsManagementDialog by rememberSaveable { mutableStateOf(false) }
    val activeSelectedTagIds = if (showTagsInLibrary) selectedTagIds else emptySet()
    val playlistTagMatches =
        if (activeSelectedTagIds.isEmpty()) {
            null
        } else {
            key(activeSelectedTagIds) {
                val matches = remember(database, activeSelectedTagIds) {
                    database.playlistIdsByTags(activeSelectedTagIds.toList()).map { it.toSet() }
                }
                matches.collectAsStateWithLifecycle(initialValue = null).value
            }
        }
    val orderedTags =
        remember(allTags, playlistTagOrderPreference) {
            val tagsById = allTags.associateBy(TagEntity::id)
            playlistTagOrderPreference
                .toPlaylistTagOrder(allTags.map(TagEntity::id))
                .mapNotNull { tagId -> tagsById[tagId] }
        }
    val libraryFilters =
        remember(showSpotifyPlaylists, libraryChipOrderPreference) {
            libraryChipOrderPreference
                .toLibraryFilterOrder()
                .filter { filter -> showSpotifyPlaylists || filter != LibraryFilter.SPOTIFY }
        }

    if (showTagsManagementDialog) {
        TagsManagementDialog(
            onDismiss = { showTagsManagementDialog = false },
        )
    }

    var selectedFilter by rememberSaveable { mutableStateOf(defaultFilter) }
    var lastDefaultFilter by rememberSaveable { mutableStateOf(defaultFilter) }
    val fallbackPage = libraryFilters.indexOf(LibraryFilter.LIBRARY).coerceAtLeast(0)
    val pagerState =
        rememberPagerState(
            initialPage = libraryFilters.indexOf(selectedFilter).takeIf { it >= 0 } ?: fallbackPage,
        ) { libraryFilters.size }
    val pageStates = rememberSaveableStateHolder()
    val tabListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val dockScrollState = LocalDockScrollState.current
    val activePage = pagerState.currentPage.coerceIn(libraryFilters.indices)
    val selectedPage = pagerState.targetPage.coerceIn(libraryFilters.indices)
    val onTabSelected: (LibraryFilter) -> Unit = { filter ->
        val page = libraryFilters.indexOf(filter)
        if (page >= 0) {
            coroutineScope.launch {
                if (reducedMotion) {
                    pagerState.scrollToPage(page)
                } else {
                    pagerState.animateScrollToPage(page, animationSpec = SonoraMotion.navigationSpring())
                }
            }
        }
    }

    LaunchedEffect(defaultFilter, libraryFilters) {
        if (lastDefaultFilter != defaultFilter) {
            lastDefaultFilter = defaultFilter
            selectedFilter = defaultFilter
        }
        val page = libraryFilters.indexOf(selectedFilter).takeIf { it >= 0 } ?: fallbackPage
        if (pagerState.currentPage != page) pagerState.scrollToPage(page)
        snapshotFlow { pagerState.settledPage }.collect { settledPage ->
            libraryFilters.getOrNull(settledPage)?.let { selectedFilter = it }
        }
    }

    LaunchedEffect(activePage) { scrollBehavior.state.resetHeightOffset() }

    LaunchedEffect(selectedPage, libraryFilters, reducedMotion) {
        if (tabListState.layoutInfo.visibleItemsInfo.none { it.index == selectedPage }) {
            if (reducedMotion) tabListState.scrollToItem(selectedPage) else tabListState.animateScrollToItem(selectedPage)
        }
        val layout = tabListState.layoutInfo
        val tab = layout.visibleItemsInfo.firstOrNull { it.index == selectedPage } ?: return@LaunchedEffect
        val delta = (tab.offset + tab.size / 2f) - (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
        if (reducedMotion) {
            tabListState.scrollBy(delta)
        } else if (delta != 0f) {
            tabListState.animateScrollBy(delta, SonoraMotion.settleSpring())
        }
    }

    val filterContent: (@Composable () -> Unit)? =
        if (showTagsInLibrary) {
            {
                PlaylistTagFilterRow(
                    tags = orderedTags,
                    selectedTagIds = selectedTagIds,
                    onSelectedTagIdsChange = onSelectedTagIdsChange,
                    onManageTagsClick = { showTagsManagementDialog = true },
                )
            }
        } else {
            null
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val offset = scrollBehavior.state.heightOffset.roundToInt().coerceAtMost(0)
                        val placeable = measurable.measure(
                            constraints.copy(
                                minHeight = (constraints.minHeight - offset).coerceAtLeast(0),
                                maxHeight = (constraints.maxHeight - offset).coerceAtLeast(0),
                            ),
                        )
                        layout(placeable.width, constraints.maxHeight) {
                            placeable.placeRelative(0, offset)
                        }
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = AppBarHeight),
        ) {
            LibraryCategoryBar(libraryFilters, libraryFilters[selectedPage], tabListState, onTabSelected)
            HorizontalPager(
                state = pagerState,
                key = { libraryFilters[it].name },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                val filter = libraryFilters[page]
                pageStates.SaveableStateProvider(filter.name) {
                    CompositionLocalProvider(LocalDockScrollState provides if (page == activePage) dockScrollState else null) {
                        when (filter) {
                            LibraryFilter.LIBRARY -> LibraryMixScreen(
                                navController = navController,
                                filterContent = filterContent,
                                playlistTagMatches = playlistTagMatches,
                                hasSelectedTags = activeSelectedTagIds.isNotEmpty(),
                                onTabSelected = onTabSelected,
                            )
                            LibraryFilter.PLAYLISTS -> LibraryPlaylistsScreen(
                                navController = navController,
                                filterContent = filterContent,
                                playlistTagMatches = playlistTagMatches,
                                hasSelectedTags = activeSelectedTagIds.isNotEmpty(),
                                onClearTags = { onSelectedTagIdsChange(emptySet()) },
                            )
                            LibraryFilter.SPOTIFY -> LibrarySpotifyPlaylistsScreen(navController = navController)
                            LibraryFilter.PODCASTS -> LibraryPodcastsScreen(navController = navController)
                            LibraryFilter.SONGS -> LibrarySongsScreen(navController)
                            LibraryFilter.ARTISTS -> LibraryArtistsScreen(navController)
                            LibraryFilter.ALBUMS -> LibraryAlbumsScreen(navController)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCategoryBar(
    libraryFilters: List<LibraryFilter>,
    selectedFilter: LibraryFilter,
    state: LazyListState,
    onTabSelected: (LibraryFilter) -> Unit,
) {
    LazyRow(
        state = state,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(LibraryHeaderContentPadding)
                .selectableGroup(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = libraryFilters,
            key = { filter -> filter.name },
            contentType = { "library_filter_chip" },
        ) { filter ->
            val label =
                when (filter) {
                    LibraryFilter.LIBRARY -> stringResource(R.string.filter_library)
                    LibraryFilter.PLAYLISTS -> stringResource(R.string.playlists)
                    LibraryFilter.PODCASTS -> stringResource(R.string.podcast)
                    LibraryFilter.SPOTIFY -> stringResource(R.string.spotify_playlists)
                    LibraryFilter.SONGS -> stringResource(R.string.songs)
                    LibraryFilter.ARTISTS -> stringResource(R.string.artists)
                    LibraryFilter.ALBUMS -> stringResource(R.string.albums)
                }
            val iconRes =
                when (filter) {
                    LibraryFilter.LIBRARY -> R.drawable.graphic_eq
                    LibraryFilter.PLAYLISTS -> R.drawable.queue_music
                    LibraryFilter.PODCASTS -> R.drawable.mic
                    LibraryFilter.SPOTIFY -> R.drawable.spotify
                    LibraryFilter.SONGS -> R.drawable.music_note
                    LibraryFilter.ARTISTS -> R.drawable.person
                    LibraryFilter.ALBUMS -> R.drawable.album
                }
            LibraryCategoryTab(
                label = label,
                iconRes = iconRes,
                selected = selectedFilter == filter,
                onClick = { onTabSelected(filter) },
            )
        }
    }
}

@Composable
private fun PlaylistTagFilterRow(
    tags: List<TagEntity>,
    selectedTagIds: Set<String>,
    onSelectedTagIdsChange: (Set<String>) -> Unit,
    onManageTagsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "all_playlist_tags", contentType = "playlist_tag_filter_action") {
            PlaylistTagFilterChip(
                label = stringResource(R.string.filter_all),
                selected = selectedTagIds.isEmpty(),
                iconRes = R.drawable.filter_alt,
                onClick = { onSelectedTagIdsChange(emptySet()) },
            )
        }

        items(
            items = tags,
            key = TagEntity::id,
            contentType = { "playlist_tag_filter" },
        ) { tag ->
            PlaylistTagFilterChip(
                label = tag.name,
                selected = tag.id in selectedTagIds,
                accentColor =
                    remember(tag.color) {
                        runCatching { Color(tag.color.toColorInt()) }.getOrDefault(Color.Unspecified)
                    },
                onClick = {
                    val nextSelection =
                        if (tag.id in selectedTagIds) {
                            selectedTagIds - tag.id
                        } else {
                            selectedTagIds + tag.id
                        }
                    onSelectedTagIdsChange(nextSelection)
                },
            )
        }

        item(key = "manage_playlist_tags", contentType = "playlist_tag_filter_action") {
            PlaylistTagFilterChip(
                label = stringResource(R.string.manage_tags),
                selected = false,
                iconRes = R.drawable.add,
                onClick = onManageTagsClick,
            )
        }
    }
}

@Composable
private fun PlaylistTagFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val resolvedAccentColor =
        if (accentColor == Color.Unspecified) {
            MaterialTheme.colorScheme.primary
        } else {
            accentColor
        }
    val reducedMotion = LocalAnimationsDisabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.buttonSpring(),
        label = "PlaylistTagFilterChipScale",
    )
    val containerColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
        animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
        label = "PlaylistTagFilterChipContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
        label = "PlaylistTagFilterChipContentColor",
    )

    Row(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(containerColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (selected) contentColor else resolvedAccentColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}

@Composable
private fun LibraryCategoryTab(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalAnimationsDisabled.current
    val scale = animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.buttonSpring(),
        label = "libraryFilterPress",
    )
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else Color.Transparent,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
        label = "libraryCategoryContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
        label = "libraryCategoryContent",
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(CircleShape)
            .background(containerColor)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = if (reducedMotion) null else androidx.compose.foundation.LocalIndication.current,
                role = androidx.compose.ui.semantics.Role.Tab,
                onClick = onClick,
            )
            .height(48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}
