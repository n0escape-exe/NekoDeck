/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noescape.nekodeck.R

@Composable
internal fun SettingsQuickAccess(
    items: List<SettingsItem>,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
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
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.padding(
                horizontal = SettingsDimensions.RowHorizontalPadding,
                vertical = 8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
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
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f)
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(
                        horizontal = SettingsDimensions.RowHorizontalPadding - 4.dp,
                        vertical = 12.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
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
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(SettingsDimensions.RowIconInnerSize + 4.dp),
    )
}

@Composable
internal fun SettingsSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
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
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = item.onClick)
                .heightIn(min = SettingsDimensions.RowMinHeight)
                .padding(
                    horizontal = SettingsDimensions.RowHorizontalPadding,
                    vertical = SettingsDimensions.RowVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(SettingsDimensions.RowIconSize),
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
                )
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                item.badge?.let { badge ->
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Chevron(colors.onSurfaceVariant)
        }
        if (index < count - 1) {
            HorizontalDivider(
                modifier = Modifier.padding(
                    start = SettingsDimensions.RowHorizontalPadding + SettingsDimensions.RowIconSize + 16.dp,
                ),
                thickness = 0.5.dp,
                color = colors.outlineVariant,
            )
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
