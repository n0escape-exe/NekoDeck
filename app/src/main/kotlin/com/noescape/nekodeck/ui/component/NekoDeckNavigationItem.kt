package com.noescape.nekodeck.ui.component

import android.view.HapticFeedbackConstants
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.ui.screens.Screens
import com.noescape.nekodeck.ui.theme.NekoMotion

@Composable
internal fun NekoDeckNavigationItem(
    screen: Screens,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val baseGlassContent = if (isLight) Color.Black else Color.White
    val reducedMotion = LocalAnimationsDisabled.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val title = stringResource(screen.titleId)

    val contentColor by animateColorAsState(
        targetValue = if (selected) baseGlassContent else baseGlassContent.copy(alpha = 0.65f),
        animationSpec = if (reducedMotion) snap() else NekoMotion.settleSpring(),
        label = "dockNavTint",
    )
    val pressScale = animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.90f else 1f,
        animationSpec = if (reducedMotion) snap() else NekoMotion.pressSpring(),
        label = "dockNavPress",
    )

    val iconPop = remember { Animatable(1f) }
    var isFirstSelection by remember { mutableStateOf(true) }
    LaunchedEffect(selected, reducedMotion) {
        if (selected && !isFirstSelection && !reducedMotion) {
            iconPop.snapTo(0.80f)
            iconPop.animateTo(1f, NekoMotion.iconPopSpring())
        }
        isFirstSelection = false
    }

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = {
                        if (!selected) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onClick()
                    },
                ).graphicsLayer {
                    val s = pressScale.value
                    scaleX = s
                    scaleY = s
                }.semantics { contentDescription = title }
                .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp, Alignment.CenterVertically),
    ) {
        Crossfade(
            targetState = selected,
            animationSpec = if (reducedMotion) snap() else tween(140),
            label = "dockNavIcon",
        ) { active ->
            Icon(
                painter = painterResource(if (active) screen.iconIdActive else screen.iconIdInactive),
                contentDescription = null,
                tint = contentColor,
                modifier =
                    Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconPop.value
                            scaleY = iconPop.value
                        },
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
