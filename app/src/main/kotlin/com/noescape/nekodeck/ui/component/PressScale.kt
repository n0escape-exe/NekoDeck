package com.noescape.nekodeck.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.ui.theme.SonoraMotion
import kotlinx.coroutines.withTimeoutOrNull

private const val PressDelayMillis = 70L

/**
 * Springs the content down slightly while it is held, like a native iOS touch-down.
 * Observes pointers without consuming them, and waits briefly so scroll flicks do not flash a press.
 */
@Composable
fun Modifier.pressScale(pressedScale: Float = 0.96f): Modifier {
    val animationsDisabled = LocalAnimationsDisabled.current
    if (animationsDisabled) return this
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) SonoraMotion.navigationSpring() else SonoraMotion.sharedElementSpring(),
        label = "pressScale",
    )
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val finished =
                    withTimeoutOrNull(PressDelayMillis) {
                        waitForUpOrCancellation()
                        true
                    }
                if (finished == null) {
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
