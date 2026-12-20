/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.R
import com.noescape.nekodeck.ui.component.pressScale

/** Material 3 Expressive connected group corner shape based on item position. */
private fun segmentedGroupShape(index: Int, count: Int): Shape {
    val outer = SettingsDimensions.GroupOuterCornerRadius
    val inner = SettingsDimensions.GroupInnerCornerRadius
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
internal fun SettingsQuickAccess(
    items: List<SettingsItem>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            SettingsSegmentedItem(item, index = index, count = items.size, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun SettingsPermissionBanner(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
        shape = RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius),
        color = colors.secondaryContainer,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BannerIconBadge(R.drawable.security, container = colors.onSecondaryContainer.copy(alpha = 0.12f), tint = colors.onSecondaryContainer)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.permissions_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.permissions_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.82f),
                )
            }
            FilledTonalButton(
                onClick = onRequestPermission,
                shape = CircleShape,
            ) {
                Text(stringResource(R.string.allow), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun SettingsUpdateBanner(
    latestVersion: String,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier =
            modifier
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding)
                .pressScale(0.985f),
        shape = RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius),
        color = colors.primaryContainer,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius))
                        .clickable(role = Role.Button, onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BannerIconBadge(R.drawable.update, container = colors.primary.copy(alpha = 0.16f), tint = colors.primary)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.new_version_available),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                    )
                    Text(
                        text = "v$latestVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.80f),
                    )
                }
                Chevron(colors.onPrimaryContainer.copy(alpha = 0.72f))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(R.string.dismiss),
                    tint = colors.onPrimaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(SettingsDimensions.ChevronSize),
                )
            }
        }
    }
}

@Composable
private fun BannerIconBadge(icon: Int, container: Color, tint: Color) {
    Box(
        modifier =
            Modifier
                .size(SettingsDimensions.BannerIconSize)
                .clip(RoundedCornerShape(SettingsDimensions.RowIconCornerRadius))
                .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(SettingsDimensions.BannerIconInnerSize),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsHeroCard(
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(SettingsDimensions.HeroCornerRadius)
    val gradient =
        remember(colors.surfaceContainerHighest, colors.surfaceContainer) {
            Brush.linearGradient(listOf(colors.surfaceContainerHighest, colors.surfaceContainer))
        }
    Box(
        modifier =
            modifier
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding)
                .padding(top = 4.dp)
                .pressScale(0.985f),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(gradient)
                    .clickable(role = Role.Button, onClick = onClick)
                    .heightIn(min = SettingsDimensions.HeroMinHeight)
                    .padding(SettingsDimensions.HeroPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(SettingsDimensions.HeroBadgeSize)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(colors.onSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.small_icon),
                    contentDescription = null,
                    tint = colors.surface,
                    modifier = Modifier.size(SettingsDimensions.HeroLogoSize),
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(shape = CircleShape, color = colors.onSurface.copy(alpha = 0.08f)) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Box(
                modifier =
                    Modifier
                        .padding(start = 8.dp)
                        .size(SettingsDimensions.HeroChevronSize)
                        .background(colors.onSurface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.navigate_next),
                    contentDescription = null,
                    tint = colors.surface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun SettingsSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.onSurface,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = SettingsDimensions.ScreenHorizontalPadding + 10.dp,
                    end = SettingsDimensions.ScreenHorizontalPadding + 4.dp,
                    top = SettingsDimensions.SectionSpacing,
                    bottom = 10.dp,
                ).semantics { heading() },
    )
}

@Composable
internal fun SettingsSegmentedItem(
    item: SettingsItem,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val shape = segmentedGroupShape(index, count)

    Box(
        modifier =
            modifier
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding)
                .pressScale(0.988f),
    ) {
        Surface(
            shape = shape,
            color = if (isDark) colors.surfaceContainer else colors.surfaceContainerLowest,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(role = Role.Button, onClick = item.onClick)
                            .heightIn(min = SettingsDimensions.RowMinHeight)
                            .padding(
                                horizontal = 18.dp,
                                vertical = 14.dp,
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (item.showUpdateIndicator) {
                            BadgedBox(badge = { Badge(containerColor = colors.error) }) {
                                SettingsRowIcon(item)
                            }
                        } else {
                            SettingsRowIcon(item)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.subtitle.isNotBlank()) {
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    item.badge?.let { badge ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHighest,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Chevron(colors.onSurfaceVariant.copy(alpha = 0.52f))
                }
                if (index < count - 1) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.45f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRowIcon(item: SettingsItem) {
    Icon(
        painter = item.icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        modifier = Modifier.size(21.dp),
    )
}

@Composable
private fun Chevron(tint: Color) {
    Icon(
        painter = painterResource(R.drawable.navigate_next),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(SettingsDimensions.ChevronSize),
    )
}
