/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.noescape.nekodeck.BuildConfig
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalPlayerAwareWindowInsets
import com.noescape.nekodeck.R
import com.noescape.nekodeck.ui.component.PreferenceContentMaxWidth
import com.noescape.nekodeck.ui.utils.backToMain
import com.noescape.nekodeck.utils.Updater
import com.noescape.nekodeck.ui.component.IconButton as NavigationIconButton

private val SearchTermSeparator = Regex("\\s+")
private val SettingsPlacementSpec = spring<IntOffset>(stiffness = Spring.StiffnessMediumLow)
private val SettingsBannerFadeOut = tween<Float>(durationMillis = 120)
private val SearchPillEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun SettingsScreen(navController: NavController, latestVersionName: String) {
    val context = LocalContext.current
    val storagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.POST_NOTIFICATIONS
    } else {
        null
    }

    var isStorageGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, storagePermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var isNotificationGranted by remember {
        mutableStateOf(
            notificationPermission == null ||
                ContextCompat.checkSelfPermission(context, notificationPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        isStorageGranted = result[storagePermission] == true || isStorageGranted
        if (notificationPermission != null) {
            isNotificationGranted = result[notificationPermission] == true || isNotificationGranted
        }
    }

    val hasUpdate = BuildConfig.UPDATER_AVAILABLE &&
        Updater.isUpdateAvailable(latestVersionName, BuildConfig.VERSION_NAME)
    val groups = buildSettingsGroups(navController, Build.VERSION.SDK_INT >= Build.VERSION_CODES.S, hasUpdate, context)
    SettingsPage(
        groups = groups,
        updateVersion = latestVersionName.takeIf { hasUpdate },
        showPermissionHint = !isStorageGranted || !isNotificationGranted,
        onBack = navController::navigateUp,
        onBackToMain = navController::backToMain,
        onOpenAbout = { navController.navigate("settings/about") },
        onOpenUpdate = { navController.navigate("settings/update") },
        onRequestPermission = {
            val toRequest = buildList {
                if (!isStorageGranted) add(storagePermission)
                if (!isNotificationGranted && notificationPermission != null) add(notificationPermission)
            }
            if (toRequest.isNotEmpty()) permissionLauncher.launch(toRequest.toTypedArray())
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(
    groups: List<SettingsGroup>,
    updateVersion: String?,
    showPermissionHint: Boolean,
    onBack: () -> Unit,
    onBackToMain: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdate: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    var searchCollapsed by remember { mutableStateOf(false) }
    val searchScrollConnection =
        remember(listState) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val scrolledPastTop = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 100
                    if (available.y < -8f && scrolledPastTop) {
                        searchCollapsed = true
                    } else if (available.y > 8f) {
                        searchCollapsed = false
                    }
                    return Offset.Zero
                }
            }
        }
    val heroSummary =
        stringResource(R.string.nekodeck_settings_hero_summary, BuildConfig.VERSION_NAME)
    var dismissedVersion by rememberSaveable { mutableStateOf<String?>(null) }
    val isSearching = query.isNotBlank()
    val visibleGroups = remember(groups, query) {
        if (isSearching) groups.matching(query.trim().split(SearchTermSeparator)) else groups
    }
    val animatePlacement = !LocalAnimationsDisabled.current && !isSearching
    val colors = MaterialTheme.colorScheme

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Box(
                modifier = Modifier.fillMaxWidth().background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                TopAppBar(
                    modifier = Modifier.widthIn(
                        max = PreferenceContentMaxWidth + SettingsDimensions.ScreenHorizontalPadding * 2,
                    ).fillMaxWidth(),
                    title = {
                        Text(
                            text = stringResource(R.string.settings),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() },
                        )
                    },
                    navigationIcon = {
                        Box(
                            modifier =
                                Modifier
                                    .padding(start = 12.dp)
                                    .background(colors.surfaceContainerHigh, CircleShape),
                        ) {
                            NavigationIconButton(onClick = onBack, onLongClick = onBackToMain) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_back),
                                    contentDescription = stringResource(R.string.back_button_desc),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ).nestedScroll(searchScrollConnection),
        ) {
            LazyColumn(
                state = listState,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = SettingsDimensions.ScreenBottomPadding +
                        SettingsDimensions.SearchPillHeight + SettingsDimensions.SearchPillMargin * 2,
                ),
            ) {
                if (!isSearching) {
                    item(key = "settings_hero", contentType = "settings_hero") {
                        SettingsHeroCard(
                            summary = heroSummary,
                            onClick = onOpenAbout,
                            modifier = settingsContentModifier(animatePlacement),
                        )
                    }
                    groups.forEach { group ->
                        if (group.quickAccessItems.isNotEmpty()) {
                            item(key = "quick_${group.key}", contentType = "settings_quick_access") {
                                SettingsQuickAccess(
                                    items = group.quickAccessItems,
                                    modifier = Modifier.settingsWidth().padding(top = SettingsDimensions.SectionSpacing),
                                )
                            }
                        }
                    }
                    if (updateVersion != null && updateVersion != dismissedVersion) {
                        item(key = "settings_update", contentType = "settings_banner") {
                            SettingsUpdateBanner(
                                latestVersion = updateVersion,
                                onClick = onOpenUpdate,
                                onDismiss = { dismissedVersion = updateVersion },
                                modifier = bannerModifier(animatePlacement),
                            )
                        }
                    }
                    if (showPermissionHint) {
                        item(key = "settings_permission", contentType = "settings_banner") {
                            SettingsPermissionBanner(
                                onRequestPermission = onRequestPermission,
                                modifier = bannerModifier(animatePlacement),
                            )
                        }
                    }
                }

                if (visibleGroups.isEmpty()) {
                    item(key = "empty_settings_search", contentType = "settings_empty") {
                        Text(
                            text = stringResource(R.string.nekodeck_no_settings_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.settingsWidth()
                                .padding(
                                    top = SettingsDimensions.SectionSpacing,
                                    start = SettingsDimensions.RowHorizontalPadding,
                                    end = SettingsDimensions.RowHorizontalPadding,
                                )
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
                visibleGroups.forEach { group ->
                    item(key = "section_${group.key}", contentType = "settings_section") {
                        SettingsSectionLabel(
                            text = group.title,
                            modifier = settingsContentModifier(animatePlacement),
                        )
                    }
                    itemsIndexed(
                        items = group.items,
                        key = { _, item -> item.key },
                        contentType = { _, _ -> "settings_row" },
                    ) { index, item ->
                        SettingsSegmentedItem(
                            item = item,
                            index = index,
                            count = group.items.size,
                            modifier = settingsContentModifier(animatePlacement),
                        )
                    }
                }
            }

            SettingsSearchPill(
                query = query,
                onQueryChange = {
                    query = it
                    searchCollapsed = false
                },
                collapsed = { searchCollapsed && !isSearching },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .padding(SettingsDimensions.SearchPillMargin)
                    .settingsWidth(),
            )
        }
    }
}

@Composable
private fun SettingsSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    collapsed: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val spec = if (animationsDisabled) snap() else tween<Float>(durationMillis = 300, easing = SearchPillEasing)
    val isCollapsed = collapsed()
    val scale by animateFloatAsState(if (isCollapsed) 0.94f else 1f, spec, label = "searchPillScale")
    val alpha by animateFloatAsState(if (isCollapsed) 0.7f else 1f, spec, label = "searchPillAlpha")

    Surface(
        modifier = modifier
            .height(SettingsDimensions.SearchPillHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            },
        shape = CircleShape,
        color = colors.surfaceContainerHigh.copy(alpha = 0.94f),
        shadowElevation = SettingsDimensions.SearchPillElevation,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Box(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.nekodeck_search_settings),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.nekodeck_clear_search),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun Modifier.settingsWidth(): Modifier = widthIn(max = PreferenceContentMaxWidth).fillMaxWidth()

private fun LazyItemScope.bannerModifier(animate: Boolean): Modifier =
    settingsContentModifier(animate, fadeOut = true).padding(top = SettingsDimensions.QuickAccessGap)

private fun LazyItemScope.settingsContentModifier(animate: Boolean, fadeOut: Boolean = false): Modifier {
    val width = Modifier.settingsWidth()
    return if (animate) width.animateItem(
        fadeInSpec = null,
        placementSpec = SettingsPlacementSpec,
        fadeOutSpec = if (fadeOut) SettingsBannerFadeOut else null,
    ) else width
}

private fun List<SettingsGroup>.matching(terms: List<String>): List<SettingsGroup> = mapNotNull { group ->
    fun SettingsItem.matches(): Boolean = terms.all { term ->
        group.title.contains(term, ignoreCase = true) ||
            title.contains(term, ignoreCase = true) ||
            subtitle.contains(term, ignoreCase = true)
    }
    val matches = buildList {
        group.quickAccessItems.filterTo(this) { it.matches() }
        group.items.filterTo(this) { it.matches() }
    }
    if (matches.isEmpty()) null else group.copy(items = matches, quickAccessItems = emptyList())
}
