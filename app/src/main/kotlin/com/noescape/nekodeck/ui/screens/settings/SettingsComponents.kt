/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noescape.nekodeck.R
import com.noescape.nekodeck.ui.component.PreferenceIconShape
import com.noescape.nekodeck.ui.component.preferenceRowShape

@Composable
internal fun SettingsQuickAccess(
    items: List<SettingsItem>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val fontScale = LocalDensity.current.fontScale
        if (maxWidth >= 300.dp * fontScale) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(SettingsDimensions.QuickAccessGap),
            ) {
                items.forEachIndexed { index, item ->
                    SettingsQuickTile(item, emphasized = index == 0, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(SettingsDimensions.QuickAccessGap)) {
                items.forEachIndexed { index, item ->
                    SettingsQuickTile(item, emphasized = index == 0, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun SettingsQuickTile(
    item: SettingsItem,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val foreground = if (emphasized) colors.onPrimaryContainer else colors.onSurface
    val supportingColor = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant
    Surface(
        onClick = item.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius),
        color = if (emphasized) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = foreground,
        border = if (emphasized) null else BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(SettingsDimensions.RowHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(SettingsDimensions.RowIconSize)
                        .background(
                            if (emphasized) colors.primary else colors.secondaryContainer,
                            PreferenceIconShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = item.icon,
                        contentDescription = null,
                        tint = if (emphasized) colors.onPrimary else colors.onSecondaryContainer,
                        modifier = Modifier.size(SettingsDimensions.RowIconInnerSize),
                    )
                }
                Chevron(supportingColor)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = supportingColor)
            }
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
        modifier = modifier,
        shape = RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius),
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NoticeIcon(R.drawable.security)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.permissions_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.permissions_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                TextButton(onClick = onRequestPermission, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.allow))
                }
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
        modifier = modifier,
        shape = RoundedCornerShape(SettingsDimensions.BannerCardCornerRadius),
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f)
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NoticeIcon(R.drawable.update)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.new_version_available),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "v$latestVersion",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Chevron(colors.onSurfaceVariant)
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(R.string.dismiss),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(SettingsDimensions.ChevronSize),
                )
            }
        }
    }
}

@Composable
private fun NoticeIcon(icon: Int) {
    Box(
        modifier = Modifier
            .size(SettingsDimensions.BannerIconSize)
            .background(MaterialTheme.colorScheme.secondaryContainer, PreferenceIconShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(SettingsDimensions.BannerIconInnerSize),
        )
    }
}

@Composable
internal fun SettingsSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(
            start = SettingsDimensions.RowHorizontalPadding,
            end = SettingsDimensions.RowHorizontalPadding,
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
    Surface(
        onClick = item.onClick,
        modifier = modifier,
        shape = preferenceRowShape(index, count),
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = SettingsDimensions.RowMinHeight)
                .padding(
                    horizontal = SettingsDimensions.RowHorizontalPadding,
                    vertical = SettingsDimensions.RowVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(SettingsDimensions.RowIconSize)
                    .background(colors.surfaceContainerHighest, PreferenceIconShape),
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
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                item.badge?.let { badge ->
                    Surface(
                        modifier = Modifier.padding(top = 2.dp),
                        shape = PreferenceIconShape,
                        color = colors.surfaceContainerHighest,
                        contentColor = colors.onSurfaceVariant,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Chevron(colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsRowIcon(item: SettingsItem) {
    Icon(
        painter = item.icon,
        contentDescription = null,
        tint = item.accentColor,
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
