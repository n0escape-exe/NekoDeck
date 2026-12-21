/*
 * NekoDeck Liquid Glass Backdrop Renderer.
 * The selected quality controls whether the surface needs a live backdrop capture.
 */
package com.noescape.nekodeck.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ChromaticAberrationMode
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.RefractionProfile
import dev.chrisbanes.haze.glass.hazeGlass
import com.noescape.nekodeck.ui.theme.DevicePerformanceTier
import com.noescape.nekodeck.ui.theme.LocalDevicePerformanceTier
import com.noescape.nekodeck.ui.theme.LocalVisualEffects
import com.noescape.nekodeck.ui.theme.VisualEffects

@OptIn(ExperimentalHazeApi::class)
@Composable
fun FloatingBarGlassBackground(
    hazeState: HazeState,
    shape: Shape,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    artworkGlass: Boolean = false,
) {
    val effects = LocalVisualEffects.current
    val colorScheme = MaterialTheme.colorScheme
    val surfaceColor =
        when {
            artworkGlass || pureBlack -> colorScheme.scrim
            else -> colorScheme.surfaceContainerHigh
        }
    val isDarkSurface = surfaceColor.luminance() < colorScheme.onSurface.luminance() || artworkGlass || pureBlack
    val edgeColor = colorScheme.outlineVariant
    val scrim = colorScheme.scrim

    if (effects == VisualEffects.Tonal) {
        Box(
            modifier = modifier.nekodeckOpticalGlass(
                shape = shape,
                isDark = isDarkSurface,
                baseFill = surfaceColor,
                outlineColor = edgeColor,
                alpha = 0.90f,
                rimIntensity = 0.52f,
            ),
        )
        return
    }

    if (effects == VisualEffects.Frosted) {
        Box(modifier = modifier.clip(shape).border(1.dp, edgeColor, shape)) {
            FloatingBarBlurBackground(
                hazeState = hazeState,
                isAcrylic = true,
                pureBlack = pureBlack,
                modifier = Modifier.matchParentSize(),
                tint = surfaceColor,
                blurRadius = 10.dp,
                tintAlpha = if (isDarkSurface) 0.42f else 0.46f,
            )
        }
        return
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val glassShape =
        remember(shape) {
            when (shape) {
                is RoundedCornerShape -> shape
                is CornerBasedShape ->
                    RoundedCornerShape(
                        topStart = shape.topStart,
                        topEnd = shape.topEnd,
                        bottomEnd = shape.bottomEnd,
                        bottomStart = shape.bottomStart,
                    )
                else -> RoundedCornerShape(16.dp)
            }
        }
    val performanceTier = LocalDevicePerformanceTier.current
    val dispersionMode =
        if (performanceTier == DevicePerformanceTier.HIGH) {
            ChromaticAberrationMode.Full
        } else {
            ChromaticAberrationMode.Simple
        }
    val glassTintBase = if (isDarkSurface) Color(0xFF121212) else Color(0xFFFAFAFA)
    val tintAlpha =
        when {
            artworkGlass -> 0.23f
            else -> 0.30f
        }
    val glassStyle =
        remember(glassShape, glassTintBase, isDarkSurface, artworkGlass, scrim, tintAlpha, dispersionMode) {
            GlassStyle.clear.then {
                shape(glassShape)
                backgroundColor(glassTintBase.copy(alpha = 0.06f))
                tint(glassTintBase.copy(alpha = tintAlpha))
                optics(
                    refractionStrength = 0.95f,
                    refractionDisplacement = 22.dp,
                    blurRadius = 5.dp,
                    refractionProfile = RefractionProfile.Edge(20.dp),
                )
                chromaticAberrationMode(dispersionMode)
                chromaticAberrationStrength(if (artworkGlass) 0.50f else 0.40f)
                chromaMultiplier(1.28f)
                contrast(0.05f)
                specularIntensity(if (artworkGlass) 0.72f else 0.62f)
                edgeShadow(scrim.copy(alpha = if (isDarkSurface) 0.16f else 0.08f))
                ambientResponse(0.34f)
            }
        }

    Box(
        modifier =
            modifier
                .hazeGlass(
                    input = hazeInput,
                    style = glassStyle,
                    performanceMode = HazePerformanceMode.Performance,
                    expandLayerBounds = false,
                ).border(1.dp, edgeColor, shape),
    )
}

@Composable
internal fun floatingGlassTextShadow(enabled: Boolean): Shadow? {
    if (!enabled) return null
    val density = LocalDensity.current
    return remember(density) {
        with(density) {
            Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                offset = Offset(0f, 1.dp.toPx()),
                blurRadius = 2.dp.toPx(),
            )
        }
    }
}

@Composable
internal fun FloatingGlassIcon(
    painter: Painter,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    shadowEnabled: Boolean,
) {
    Box(modifier = modifier) {
        if (shadowEnabled) {
            Icon(
                painter = painter,
                contentDescription = null,
                tint = Color.Black.copy(alpha = tint.alpha * 0.35f),
                modifier = Modifier.matchParentSize().offset(y = 1.dp),
            )
        }
        Icon(painter = painter, contentDescription = contentDescription, tint = tint)
    }
}
