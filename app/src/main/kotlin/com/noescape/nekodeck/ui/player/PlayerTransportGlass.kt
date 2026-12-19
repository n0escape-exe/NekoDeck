/*
 * Player controls sit on a single surface, with artwork glass for artwork backgrounds.
 */
package com.noescape.nekodeck.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import com.noescape.nekodeck.ui.component.FloatingBarGlassBackground

@Composable
internal fun PlayerTransportGlass(
    hazeState: HazeState?,
    artworkGlass: Boolean,
    fillHeight: Boolean,
    content: @Composable () -> Unit,
) {
    if (hazeState == null) {
        content()
        return
    }
    val shape = MaterialTheme.shapes.large
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 10.dp, vertical = if (fillHeight) 2.dp else 6.dp)
                .clip(shape)
                .then(
                    if (artworkGlass) Modifier else
                        Modifier.background(colors.surfaceContainer).border(1.dp, colors.outlineVariant, shape),
                ),
    ) {
        if (artworkGlass) {
            FloatingBarGlassBackground(
                hazeState = hazeState,
                shape = shape,
                pureBlack = false,
                artworkGlass = true,
                modifier = Modifier.matchParentSize(),
            )
        }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (fillHeight) 5.dp else 12.dp),
        ) {
            content()
        }
    }
}
