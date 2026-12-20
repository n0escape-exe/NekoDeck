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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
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
    onOpenUpdate: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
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
                                    .background(colors.surfaceContainerHigh, androidx.compose.foundation.shape.CircleShape),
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
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = SettingsDimensions.ScreenBottomPadding,
            ),
        ) {
            item(key = "settings_search", contentType = "settings_search") {
                SettingsSearch(
                    query,
                    onQueryChange = { query = it },
                    modifier = Modifier.settingsWidth().padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
                )
            }

            if (!isSearching) {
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
            visibleGroups.forEachIndexed { groupIndex, group ->
                item(key = "section_${group.key}", contentType = "settings_section") {
                    SettingsSectionLabel(
                        text = group.title,
                        modifier = settingsContentModifier(animatePlacement),
                        badge = if (groupIndex == 0 && !isSearching) "NekoDeck ${BuildConfig.VERSION_NAME}" else null,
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
    }
}

@Composable
private fun SettingsSearch(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val clearAction: (@Composable () -> Unit)? = if (query.isEmpty()) null else {
        {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(painterResource(R.drawable.close), stringResource(R.string.nekodeck_clear_search))
            }
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.nekodeck_search_settings)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = RoundedCornerShape(SettingsDimensions.SearchCornerRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedContainerColor = colors.surfaceContainer,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = colors.primary.copy(alpha = 0.45f),
        ),
        leadingIcon = {
            Icon(
                painterResource(R.drawable.search),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
            )
        },
        trailingIcon = clearAction,
    )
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
