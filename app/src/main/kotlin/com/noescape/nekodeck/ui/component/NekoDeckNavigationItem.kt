package com.noescape.nekodeck.ui.component

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.ui.screens.Screens
import com.noescape.nekodeck.ui.theme.SonoraMotion

/**
 * iOS-style tab: a glyph above a small label that tints to the accent when selected, springs when
 * pressed, and pops once when it becomes the active tab. The sliding selection capsule is drawn by
 * the dock behind all tabs; Search is a standalone circle and draws its own capsule here.
 */
@Composable
internal fun NekoDeckNavigationItem(
    screen: Screens,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val reducedMotion = LocalAnimationsDisabled.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val containerColor =
        if (screen == Screens.Search) {
            animateColorAsState(
                targetValue = if (selected) colors.onSurface.copy(alpha = 0.10f) else Color.Transparent,
                animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
                label = "dockSearchColor",
            ).value
        } else {
            Color.Transparent
        }
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.settleSpring(),
        label = "dockItemTint",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.88f else 1f,
        animationSpec = if (reducedMotion) snap() else SonoraMotion.sharedElementSpring(),
        label = "dockItemPress",
    )

    // Pop the glyph once when this tab becomes selected (skipped for the initial selection).
    val pop = remember { Animatable(1f) }
    var firstSelection = remember { true }
    LaunchedEffect(selected, reducedMotion) {
        if (selected && !firstSelection && !reducedMotion) {
            pop.snapTo(0.78f)
            pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
        }
        firstSelection = false
    }

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(containerColor)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Tab,
                    onClick = {
                        if (!selected) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onClick()
                    },
                ).graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = null,
            tint = contentColor,
            modifier =
                Modifier.size(24.dp).graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
        )
        Text(
            text = stringResource(screen.titleId),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
