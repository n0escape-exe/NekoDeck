package com.noescape.nekodeck.ui.component

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import com.noescape.nekodeck.LocalAnimationsDisabled

/** Springy iOS-style pop whenever [liked] changes: a hard squash, then an overshooting settle. */
@Composable
fun Modifier.heartPop(liked: Boolean): Modifier {
    val reducedMotion = LocalAnimationsDisabled.current
    val view = LocalView.current
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(liked) {
        if (!first[0] && !reducedMotion) {
            if (liked) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            scale.snapTo(if (liked) 0.55f else 0.85f)
            scale.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMediumLow))
        }
        first[0] = false
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
