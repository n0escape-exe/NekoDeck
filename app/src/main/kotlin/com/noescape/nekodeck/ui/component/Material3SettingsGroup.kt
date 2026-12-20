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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.ui.theme.NekoMotion

private val GroupOuterRadius = 24.dp
private val IconBadgeCornerRadius = 8.dp

@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val groupShape = remember { RoundedCornerShape(GroupOuterRadius) }

    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(NekoMotion.smoothSpring()),
    ) {
        title?.let {
            Text(
                text = it.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp, top = 12.dp),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = groupShape,
            color = if (isDark) colors.surfaceContainer else colors.surfaceContainerLowest,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    Material3SettingsItemRow(
                        item = item,
                        showDivider = index < items.size - 1,
                        dividerAlpha = if (isDark) 0.42f else 0.55f,
                    )
                }
            }
        }
    }
}

@Composable
private fun Material3SettingsItemRow(
    item: Material3SettingsItem,
    showDivider: Boolean,
    dividerAlpha: Float,
) {
    val colors = MaterialTheme.colorScheme
    val iconShape = remember { RoundedCornerShape(IconBadgeCornerRadius) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (item.onClick != null) Modifier.pressScale(0.988f).focusable() else Modifier)
                    .clickable(
                        enabled = item.onClick != null,
                        onClick = { item.onClick?.invoke() },
                    ).heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.icon?.let { icon ->
                Box(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .clip(iconShape)
                            .background(colors.primaryContainer.copy(alpha = if (item.isHighlighted) 0.90f else 0.68f)),
                    contentAlignment = Alignment.Center,
                ) {
                    val iconTint = colors.primary
                    if (item.showBadge) {
                        BadgedBox(badge = { Badge(containerColor = colors.error) }) {
                            Icon(
                                painter = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    } else {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(17.dp),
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
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = if (item.icon != null) 60.dp else 16.dp),
                thickness = 0.5.dp,
                color = colors.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

data class Material3SettingsItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val onClick: (() -> Unit)? = null,
)
