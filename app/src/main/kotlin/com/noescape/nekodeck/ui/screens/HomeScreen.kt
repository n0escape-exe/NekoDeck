/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.CoroutineScope
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalDatabase
import com.noescape.nekodeck.LocalPlayerAwareWindowInsets
import com.noescape.nekodeck.LocalPlayerConnection
import moe.rukamori.archivetune.innertube.models.SongItem
import com.noescape.nekodeck.R
import com.noescape.nekodeck.constants.HideExplicitKey
import com.noescape.nekodeck.constants.QuickPicks
import com.noescape.nekodeck.db.entities.Album
import com.noescape.nekodeck.db.entities.Song
import com.noescape.nekodeck.home.HomeAction
import com.noescape.nekodeck.home.HomeEvent
import com.noescape.nekodeck.home.HomeScreenState
import com.noescape.nekodeck.home.HomeUiState
import com.noescape.nekodeck.home.hasVisibleContent
import moe.rukamori.archivetune.innertube.pages.HomePage
import com.noescape.nekodeck.models.MediaMetadata
import com.noescape.nekodeck.extensions.toMediaItem
import com.noescape.nekodeck.playback.PlayerConnection
import com.noescape.nekodeck.playback.queues.ListQueue
import com.noescape.nekodeck.playback.queues.YouTubeQueue
import com.noescape.nekodeck.ui.component.ExpressivePullToRefreshBox
import com.noescape.nekodeck.ui.component.LocalMenuState
import com.noescape.nekodeck.ui.component.NekoDeckWelcome
import com.noescape.nekodeck.ui.component.ReportDockScrollTop
import com.noescape.nekodeck.ui.component.MenuState
import com.noescape.nekodeck.ui.theme.SonoraMotion
import com.noescape.nekodeck.ui.utils.SnapLayoutInfoProvider
import com.noescape.nekodeck.utils.rememberPreference
import com.noescape.nekodeck.viewmodels.HomeViewModel

private val HomeFeedMaxWidth = 1_200.dp
private val HomeSectionSpacing = 16.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel,
    headerScrollConnection: NestedScrollConnection? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val animationsDisabled = LocalAnimationsDisabled.current

    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, playerConnection, navController) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.OpenPodcast -> navController.navigate("podcast/${Uri.encode(event.browseId)}")
                is HomeEvent.PlayPodcastEpisode -> {
                    playerConnection.playQueue(
                        ListQueue(
                            title = event.request.title,
                            items = event.request.items.map { metadata -> metadata.toMediaItem() },
                            startIndex = event.request.startIndex,
                        ),
                    )
                }
            }
        }
    }

    val lazyListState = rememberLazyListState()
    ReportDockScrollTop { !lazyListState.canScrollBackward }
    val forgottenFavoritesGridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry
            ?.savedStateHandle
            ?.getStateFlow("scrollToTop", false)
            ?.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            if (animationsDisabled) lazyListState.scrollToItem(0) else lazyListState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    val successState = screenState as? HomeScreenState.Success
    val uiState = successState?.uiState
    val selectedChip = uiState?.selectedChip

    LaunchedEffect(uiState?.homePage?.continuation) {
        val continuation = uiState?.homePage?.continuation ?: return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = lazyListState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index
            lastVisibleIndex != null && lastVisibleIndex >= layoutInfo.totalItemsCount - 3
        }.collect { shouldLoadMore ->
            if (shouldLoadMore) {
                viewModel.onAction(HomeAction.LoadMore(continuation))
            }
        }
    }

    LaunchedEffect(uiState?.forgottenFavorites) {
        if (uiState != null) {
            forgottenFavoritesGridState.scrollToItem(0)
        }
    }

    if (selectedChip != null) {
        BackHandler {
            viewModel.onAction(HomeAction.SelectChip(selectedChip))
        }
    }

    LaunchedEffect(uiState?.showCategoryChips, selectedChip) {
        if (uiState?.showCategoryChips == false && selectedChip != null) {
            viewModel.onAction(HomeAction.SelectChip(selectedChip))
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (headerScrollConnection != null) {
                        Modifier.nestedScroll(headerScrollConnection)
                    } else {
                        Modifier
                    },
                ),
    ) {
        when (val state = screenState) {
            HomeScreenState.Loading -> {
                HomeLoadingFeed(navController, lazyListState, Modifier.align(Alignment.TopCenter))
            }

            HomeScreenState.Empty -> {
                HomeStatePane(
                    iconResId = R.drawable.music_note,
                    messageResId = R.string.no_results_found,
                    actionResId = R.string.retry,
                    onAction = { viewModel.onAction(HomeAction.Refresh) },
                )
            }

            is HomeScreenState.Error -> {
                HomeStatePane(
                    iconResId = R.drawable.info,
                    messageResId = state.messageResId,
                    actionResId = R.string.retry,
                    onAction = { viewModel.onAction(HomeAction.Refresh) },
                )
            }

            is HomeScreenState.Success -> {
                HomeContent(
                    uiState = state.uiState,
                    mediaMetadata = mediaMetadata,
                    isPlaying = isPlaying,
                    navController = navController,
                    playerConnection = playerConnection,
                    menuState = menuState,
                    haptic = haptic,
                    scope = scope,
                    lazyListState = lazyListState,
                    forgottenFavoritesGridState = forgottenFavoritesGridState,
                    onAction = viewModel::onAction,
                )
            }
        }
    }
}

@Composable
private fun HomeLoadingFeed(
    navController: NavController,
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val loadingLabel = stringResource(R.string.loading)

    LazyColumn(
        state = lazyListState,
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
        modifier = modifier.widthIn(max = HomeFeedMaxWidth).fillMaxSize(),
    ) {
        item {
            NekoDeckWelcome(
                onExplore = { navController.navigate(Screens.Search.route) { launchSingleTop = true } },
                onLibrary = { navController.navigate(Screens.Library.route) { launchSingleTop = true } },
            )
        }
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .semantics {
                            contentDescription = loadingLabel
                            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                        },
            ) {
                Box(Modifier.fillMaxWidth(0.42f).height(20.dp).background(colors.surfaceContainerHigh, shapes.small))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(colors.surfaceContainer, shapes.medium))
                            Box(Modifier.fillMaxWidth(0.75f).height(10.dp).background(colors.surfaceContainerHigh, shapes.extraSmall))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeStatePane(
    @DrawableRes iconResId: Int,
    @StringRes messageResId: Int,
    @StringRes actionResId: Int,
    onAction: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Icon(
                painter = painterResource(iconResId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(messageResId),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FilledTonalButton(onClick = onAction, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(actionResId))
            }
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
private fun HomeContent(
    uiState: HomeUiState,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    lazyListState: LazyListState,
    forgottenFavoritesGridState: LazyGridState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsDisabled = LocalAnimationsDisabled.current
    val database = LocalDatabase.current
    val recentSongFlow = remember(database) { database.recentSongs(limit = 24) }
    val allRecentSongs by recentSongFlow.collectAsStateWithLifecycle(initialValue = emptyList<Song>())
    val hideExplicit by rememberPreference(HideExplicitKey, false)
    val recentSongs =
        remember(allRecentSongs, hideExplicit) {
            allRecentSongs.filter { song ->
                !song.song.isPodcast &&
                    (!hideExplicit || !song.song.explicit) &&
                    song.artists.none { it.blockedAt != null }
            }
        }
    val (albums, keepListening) =
        remember(uiState.keepListening) { uiState.keepListening.partition { it is Album } }
    val homeSections =
        remember(uiState.homePage?.sections) {
            uiState.homePage?.sections.orEmpty().filter(HomePage.Section::hasVisibleContent)
        }
    val remoteQuickPicks =
        uiState
            .takeIf { it.quickPicksMode == QuickPicks.QUICK_PICKS }
            ?.remoteQuickPicks
    LaunchedEffect(uiState.quickPicks.isNotEmpty()) {
        if (uiState.quickPicks.isNotEmpty()) {
            playerConnection.prefetchHomeQuickPicks(uiState.quickPicks.take(3).map { it.id })
        }
    }
    val tonalStart = MaterialTheme.colorScheme.surfaceContainerLow
    val tonalEnd = MaterialTheme.colorScheme.surface
    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.showTonalBackdrop) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .align(Alignment.TopCenter)
                        .drawWithCache {
                            val brush =
                                Brush.verticalGradient(0f to tonalStart, 1f to tonalEnd)
                            onDrawBehind { drawRect(brush) }
                        },
            )
        }

        ExpressivePullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { onAction(HomeAction.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val forgottenItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
                val forgottenItemWidth = maxWidth.coerceAtMost(HomeFeedMaxWidth) * forgottenItemWidthFactor
                val forgottenSnapLayoutInfoProvider =
                    remember(forgottenFavoritesGridState, forgottenItemWidthFactor) {
                        SnapLayoutInfoProvider(
                            lazyGridState = forgottenFavoritesGridState,
                            positionInLayout = { layoutSize, itemSize ->
                                layoutSize * forgottenItemWidthFactor / 2f - itemSize / 2f
                            },
                        )
                    }

                LazyColumn(
                    state = lazyListState,
                    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                    modifier =
                        Modifier
                            .widthIn(max = HomeFeedMaxWidth)
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                ) {
                    item(key = "nekodeck_welcome", contentType = "welcome") {
                        NekoDeckWelcome(
                            onExplore = { navController.navigate(Screens.Search.route) { launchSingleTop = true } },
                            onLibrary = { navController.navigate(Screens.Library.route) { launchSingleTop = true } },
                        )
                    }
                    if (uiState.showCategoryChips && !uiState.homePage?.chips.isNullOrEmpty()) {
                        item(
                            key = "home_category_chips",
                            contentType = "category_chips",
                        ) {
                            HomeCategoryChips(
                                chips = uiState.homePage?.chips.orEmpty(),
                                selectedChip = uiState.selectedChip,
                                onChipSelected = { onAction(HomeAction.SelectChip(it)) },
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (recentSongs.isNotEmpty()) {
                        item(key = "home_recent_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = stringResource(R.string.recently_played),
                                onClick = { navController.navigate("history") { launchSingleTop = true } },
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(key = "home_recent_songs", contentType = "media_shelf") {
                            KeepListeningSection(
                                keepListening = recentSongs,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (remoteQuickPicks?.items?.isNotEmpty() == true) {
                        item(
                            key = "home_remote_quick_picks_header",
                            contentType = "section_header",
                        ) {
                            val mix = remember(remoteQuickPicks.items) { remoteQuickPicks.items.filterIsInstance<SongItem>() }
                            val title = remoteQuickPicks.title.takeIf(String::isNotBlank) ?: stringResource(R.string.quick_picks)
                            HomeSectionHeader(
                                title = title,
                                modifier = homeItemMotion(animationsDisabled),
                                actionContent = if (mix.isEmpty()) null else {
                                    {
                                        FilledTonalButton(onClick = {
                                            playerConnection.playQueue(ListQueue(title = title, items = mix.map(SongItem::toMediaItem)))
                                        }) {
                                            Text(stringResource(R.string.nekodeck_play_mix))
                                        }
                                    }
                                },
                            )
                        }
                        item(
                            key = "home_remote_quick_picks",
                            contentType = "quick_picks",
                        ) {
                            RemoteQuickPicksSection(
                                section = remoteQuickPicks,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                displayMode = uiState.quickPicksDisplayMode,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    } else if (
                        uiState.quickPicksMode == QuickPicks.LAST_LISTEN &&
                            uiState.quickPicks.isNotEmpty()
                    ) {
                        item(
                            key = "home_quick_picks_header",
                            contentType = "section_header",
                        ) {
                            HomeSectionHeader(
                                title = stringResource(R.string.quick_picks),
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_quick_picks",
                            contentType = "quick_picks",
                        ) {
                            QuickPicksSection(
                                quickPicks = uiState.quickPicks,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                displayMode = uiState.quickPicksDisplayMode,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    uiState.communitySection?.takeIf { section -> section.featuredCards.isNotEmpty() }?.let { section ->
                        sectionSpacer("community")
                        item(
                            key = "home_community_header",
                            contentType = "section_header",
                        ) {
                            val playAll =
                                remember(section.playEndpoint, playerConnection) {
                                    section.playEndpoint?.let { endpoint ->
                                        { playerConnection.playQueue(YouTubeQueue.playlist(endpoint)) }
                                    }
                                }
                            HomePageSectionTitle(
                                section = section,
                                navController = navController,
                                onPlayAll = playAll,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_community",
                            contentType = "featured_playlist_shelf",
                        ) {
                            HomePageSectionContent(
                                section = section,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                onOpenRemoteItem = { itemId -> onAction(HomeAction.OpenRemoteItem(itemId)) },
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (uiState.speedDialItems.isNotEmpty()) {
                        sectionSpacer("speed_dial")
                        item(
                            key = "home_speed_dial_header",
                            contentType = "section_header",
                        ) {
                            HomeSectionHeader(
                                title = stringResource(R.string.speed_dial),
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_speed_dial",
                            contentType = "speed_dial",
                        ) {
                            SpeedDialSection(
                                speedDialItems = uiState.speedDialItems,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (keepListening.isNotEmpty()) {
                        sectionSpacer("keep_listening")
                        item(
                            key = "home_keep_listening_header",
                            contentType = "section_header",
                        ) {
                            HomeSectionHeader(
                                title = stringResource(R.string.keep_listening),
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_keep_listening",
                            contentType = "media_shelf",
                        ) {
                            KeepListeningSection(
                                keepListening = keepListening,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (albums.isNotEmpty()) {
                        sectionSpacer("albums")
                        item(key = "home_album_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = stringResource(R.string.albums),
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(key = "home_albums", contentType = "media_shelf") {
                            KeepListeningSection(
                                keepListening = albums,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (uiState.accountPlaylists.isNotEmpty()) {
                        sectionSpacer("account_playlists")
                        item(
                            key = "home_account_playlists",
                            contentType = "media_shelf",
                        ) {
                            Column(modifier = homeItemMotion(animationsDisabled)) {
                                AccountPlaylistsTitle(
                                    accountName = uiState.accountName,
                                    accountImageUrl = uiState.accountImageUrl,
                                    onClick = { navController.navigate("account") },
                                )
                                AccountPlaylistsSection(
                                    accountPlaylists = uiState.accountPlaylists,
                                    mediaMetadata = mediaMetadata,
                                    isPlaying = isPlaying,
                                    navController = navController,
                                    playerConnection = playerConnection,
                                    menuState = menuState,
                                    haptic = haptic,
                                    scope = scope,
                                )
                            }
                        }
                    }

                    if (uiState.forgottenFavorites.isNotEmpty()) {
                        sectionSpacer("forgotten_favorites")
                        item(
                            key = "home_forgotten_favorites_header",
                            contentType = "section_header",
                        ) {
                            HomeSectionHeader(
                                title = stringResource(R.string.forgotten_favorites),
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_forgotten_favorites",
                            contentType = "song_shelf",
                        ) {
                            ForgottenFavoritesSection(
                                forgottenFavorites = uiState.forgottenFavorites,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                horizontalLazyGridItemWidth = forgottenItemWidth,
                                lazyGridState = forgottenFavoritesGridState,
                                snapLayoutInfoProvider = forgottenSnapLayoutInfoProvider,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    sectionSpacer("taste")
                    item(key = "neko_taste_card", contentType = "taste_card") {
                        com.noescape.nekodeck.ui.component.NekoTasteHomeCard(
                            onOpenTasteScreen = {
                                navController.navigate("neko_taste") { launchSingleTop = true }
                            },
                            onPlayRecommendation = { rec, allRecs ->
                                val idx = allRecs.indexOf(rec).coerceAtLeast(0)
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = "Neko Taste Mix",
                                        items = allRecs.map { it.song.toMediaItem() },
                                        startIndex = idx,
                                    ),
                                )
                            },
                        )
                    }

                    if (uiState.similarRecommendations.isNotEmpty()) {
                        sectionSpacer("similar_recommendations")
                        item(
                            key = "home_similar_recommendations",
                            contentType = "discovery_decks",
                        ) {
                            SimilarRecommendationsSection(
                                recommendations = uiState.similarRecommendations,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    homeSections.forEachIndexed { index, section ->
                        val sectionKey = "${section.endpoint?.browseId ?: section.title}_$index"
                        sectionSpacer("remote_$sectionKey")
                        item(
                            key = "home_remote_header_$sectionKey",
                            contentType = "section_header",
                        ) {
                            val playAll =
                                remember(section.playEndpoint, playerConnection) {
                                    section.playEndpoint?.let { endpoint ->
                                        { playerConnection.playQueue(YouTubeQueue.playlist(endpoint)) }
                                    }
                                }
                            HomePageSectionTitle(
                                section = section,
                                navController = navController,
                                onPlayAll = playAll,
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                        item(
                            key = "home_remote_$sectionKey",
                            contentType = "media_shelf",
                        ) {
                            HomePageSectionContent(
                                section = section,
                                mediaMetadata = mediaMetadata,
                                isPlaying = isPlaying,
                                navController = navController,
                                playerConnection = playerConnection,
                                menuState = menuState,
                                haptic = haptic,
                                scope = scope,
                                onOpenRemoteItem = { itemId -> onAction(HomeAction.OpenRemoteItem(itemId)) },
                                modifier = homeItemMotion(animationsDisabled),
                            )
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item(
                            key = "home_loading_more",
                            contentType = "loading",
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier =
                                    homeItemMotion(animationsDisabled)
                                        .fillMaxWidth()
                                        .padding(24.dp),
                            ) {
                                if (animationsDisabled) {
                                    val loadingLabel = stringResource(R.string.loading)
                                    Box(
                                        Modifier
                                            .fillMaxWidth(0.4f)
                                            .height(4.dp)
                                            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                                            .semantics {
                                                contentDescription = loadingLabel
                                                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                                            },
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.4f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyItemScope.homeItemMotion(animationsDisabled: Boolean): Modifier =
    if (animationsDisabled) {
        Modifier
    } else {
        Modifier.animateItem(
            fadeInSpec = tween(durationMillis = 160),
            placementSpec = SonoraMotion.navigationSpring(),
            fadeOutSpec = null,
        )
    }

private fun androidx.compose.foundation.lazy.LazyListScope.sectionSpacer(key: String) {
    item(
        key = "home_section_spacer_$key",
        contentType = "section_spacer",
    ) {
        Spacer(Modifier.height(HomeSectionSpacing))
    }
}
