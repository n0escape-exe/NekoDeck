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

@Composable
internal fun SettingsSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .padding(
                    start = SettingsDimensions.SectionHeaderHorizontalPadding,
                    end = SettingsDimensions.SectionHeaderHorizontalPadding,
                    top = SettingsDimensions.SectionSpacing,
                    bottom = SettingsDimensions.SectionHeaderBottomPadding,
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
                                horizontal = SettingsDimensions.RowHorizontalPadding,
                                vertical = SettingsDimensions.RowVerticalPadding,
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(SettingsDimensions.RowIconSize)
                                .clip(RoundedCornerShape(SettingsDimensions.RowIconCornerRadius))
                                .background(item.accentColor),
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
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        item.badge?.let { badge ->
                            Surface(
                                shape = CircleShape,
                                color = colors.primary.copy(alpha = 0.14f),
                                modifier = Modifier.padding(top = 3.dp),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Chevron(colors.onSurfaceVariant.copy(alpha = 0.48f))
                }
                if (index < count - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = SettingsDimensions.RowDividerLeadingInset),
                        thickness = 0.5.dp,
                        color = colors.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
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
        tint = Color.White,
        modifier = Modifier.size(SettingsDimensions.RowIconInnerSize),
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
