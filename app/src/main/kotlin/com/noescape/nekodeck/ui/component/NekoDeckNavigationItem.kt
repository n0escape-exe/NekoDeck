package com.noescape.nekodeck.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.ui.screens.Screens

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NekoDeckNavigationItem(
    screen: Screens,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // The main dock draws a single sliding selection behind its grouped destinations.
    val containerColor =
        if (screen == Screens.Search) {
            animateColorAsState(
                targetValue = if (selected) colors.primaryContainer else Color.Transparent,
                animationSpec = if (LocalAnimationsDisabled.current) snap() else MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "dockSearchColor",
            ).value
        } else {
            Color.Transparent
        }
    val contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(containerColor)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(screen.titleId),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
