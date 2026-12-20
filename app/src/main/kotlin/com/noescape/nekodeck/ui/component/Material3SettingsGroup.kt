/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.ui.theme.NekoMotion

private val GroupOuterRadius = 24.dp
private val GroupInnerRadius = 6.dp
private val GroupItemGap = 2.5.dp
private val IconBadgeCornerRadius = 13.dp

private fun expressiveGroupItemShape(index: Int, count: Int): Shape =
    when {
        count <= 1 -> RoundedCornerShape(GroupOuterRadius)
        index == 0 ->
            RoundedCornerShape(
                topStart = GroupOuterRadius,
                topEnd = GroupOuterRadius,
                bottomStart = GroupInnerRadius,
                bottomEnd = GroupInnerRadius,
            )
        index == count - 1 ->
            RoundedCornerShape(
                topStart = GroupInnerRadius,
                topEnd = GroupInnerRadius,
                bottomStart = GroupOuterRadius,
                bottomEnd = GroupOuterRadius,
            )
        else -> RoundedCornerShape(GroupInnerRadius)
    }

@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f

    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(NekoMotion.smoothSpring()),
    ) {
        title?.let {
            Text(
                text = it.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp, top = 12.dp),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GroupItemGap),
        ) {
            items.forEachIndexed { index, item ->
                val shape = remember(index, items.size) { expressiveGroupItemShape(index, items.size) }
                Material3SettingsItemRow(
                    item = item,
                    shape = shape,
                    containerColor = if (isDark) colors.surfaceContainer else colors.surfaceContainerLow,
                )
            }
        }
    }
}

@Composable
private fun Material3SettingsItemRow(
    item: Material3SettingsItem,
    shape: Shape,
    containerColor: androidx.compose.ui.graphics.Color,
) {
    val colors = MaterialTheme.colorScheme
    val iconShape = remember { RoundedCornerShape(IconBadgeCornerRadius) }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (item.onClick != null) Modifier.pressScale(0.985f) else Modifier),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .then(if (item.onClick != null) Modifier.focusable() else Modifier)
                    .clickable(
                        enabled = item.onClick != null,
                        onClick = { item.onClick?.invoke() },
                    ).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.icon?.let { icon ->
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(iconShape)
                            .background(
                                colors.primaryContainer.copy(
                                    alpha = if (item.isHighlighted) 0.85f else 0.56f,
                                ),
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    val iconTint =
                        if (item.isHighlighted) colors.primary else colors.primary.copy(alpha = 0.92f)
                    if (item.showBadge) {
                        BadgedBox(
                            badge = { Badge(containerColor = colors.error) },
                        ) {
                            Icon(
                                painter = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                item.title()
                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(2.dp))
                    desc()
                }
            }

            item.trailingContent?.let { trailing ->
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/**
 * Data class for Material 3 settings item
 */
data class Material3SettingsItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val onClick: (() -> Unit)? = null,
)
